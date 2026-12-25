package br.ariel.tarifacao;

import br.ariel.tarifacao.dominio.Carga;
import java.util.ArrayList;
import java.util.List;

/** Cálculo puro: a mesma carga na mesma tabela dá sempre o mesmo valor. */
public final class CalculadoraFrete {

    /** Mude ao alterar qualquer regra abaixo e preserve a anterior: cotações antigas precisam ser refeitas. */
    public static final int VERSAO_REGRA = 1;

    private static final long PONTOS_BASE = 10_000;
    private static final long FRACAO_PEDAGIO_KG = 100;

    public Frete calcular(Carga carga, TabelaFrete tabela) {
        long pesoTaxado = carga.pesoTaxadoKg();
        var itens = new ArrayList<ItemFrete>(List.of(
                new ItemFrete("frete peso", tabela.faixas().valorCentavos(pesoTaxado)),
                new ItemFrete("ad valorem", percentual(carga.valorNotaCentavos(), tabela.adValoremBp())),
                new ItemFrete("GRIS", percentual(carga.valorNotaCentavos(), tabela.grisBp())),
                new ItemFrete("pedágio", pedagio(carga.pesoRealKg(), tabela.pedagio100kgCentavos()))));
        if (tabela.tdeCentavos() > 0) {
            itens.add(new ItemFrete("TDE", tabela.tdeCentavos()));
        }
        long soma = itens.stream().mapToLong(ItemFrete::centavos).reduce(0, Math::addExact);
        long total = Math.max(soma, tabela.freteMinimoCentavos());
        if (total > soma) {
            itens.add(new ItemFrete("complemento do mínimo", total - soma));
        }
        return new Frete(tabela.id(), tabela.versao(), VERSAO_REGRA, pesoTaxado, itens, total,
                tabela.prazoDiasUteis());
    }

    /** Arredonda para baixo no centavo. */
    private static long percentual(long centavos, int pontosBase) {
        return Math.multiplyExact(centavos, (long) pontosBase) / PONTOS_BASE;
    }

    /** Fração de 100 kg do peso real arredonda para cima. */
    private static long pedagio(long pesoRealKg, long centavosPorFracao) {
        return Math.multiplyExact(Math.ceilDiv(pesoRealKg, FRACAO_PEDAGIO_KG), centavosPorFracao);
    }
}
