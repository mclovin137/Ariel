package br.ariel.roteirizacao.integracao;

import br.ariel.roteirizacao.dominio.Cidade;
import br.ariel.roteirizacao.dominio.Trajeto;
import com.graphhopper.GHRequest;
import com.graphhopper.GraphHopper;
import com.graphhopper.config.CHProfile;
import com.graphhopper.config.Profile;
import com.graphhopper.util.GHUtility;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Rotas em estrada real com GraphHopper embutido e um extrato do OpenStreetMap. Só existe quando
 * {@code ariel.mapa.arquivo} aponta para o extrato; a primeira subida prepara o grafo e demora.
 */
@Component
@ConditionalOnProperty("ariel.mapa.arquivo")
public class MapaReal implements AutoCloseable {

    private static final String PERFIL = "car";

    private final GraphHopper graphHopper = new GraphHopper();

    MapaReal(@Value("${ariel.mapa.arquivo}") Path extrato, @Value("${ariel.mapa.pasta:dados/graphhopper}") Path pasta,
             @Value("${ariel.mapa.rede-minima:200}") int redeMinima) {
        graphHopper.setOSMFile(extrato.toString());
        graphHopper.setGraphHopperLocation(pasta.toString());
        graphHopper.setEncodedValuesString("car_access, car_average_speed, road_access");
        graphHopper.setProfiles(new Profile(PERFIL).setCustomModel(GHUtility.loadCustomModelFromJar("car.json")));
        graphHopper.getCHPreparationHandler().setCHProfiles(new CHProfile(PERFIL));
        graphHopper.setMinNetworkSize(redeMinima);
        graphHopper.importOrLoad();
    }

    /** Vazio quando o mapa não cobre os pontos ou não há caminho. */
    public Optional<Trajeto> entre(Cidade origem, Cidade destino) {
        var resposta = graphHopper.route(new GHRequest(origem.latitude(), origem.longitude(), destino.latitude(),
                destino.longitude()).setProfile(PERFIL));
        if (resposta.hasErrors()) {
            return Optional.empty();
        }
        var melhor = resposta.getBest();
        var pontos = new ArrayList<double[]>();
        melhor.getPoints().forEach(p -> pontos.add(new double[] {p.lat, p.lon}));
        return Optional.of(new Trajeto(Math.round(melhor.getDistance()), melhor.getTime() / 1_000, pontos));
    }

    @Override
    public void close() {
        graphHopper.close();
    }
}
