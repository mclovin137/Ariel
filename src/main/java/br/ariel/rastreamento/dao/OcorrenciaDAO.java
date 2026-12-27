package br.ariel.rastreamento.dao;

import br.ariel.comum.dominio.Limite;
import br.ariel.comum.dominio.Pagina;
import br.ariel.rastreamento.dominio.CodigoOcorrencia;
import br.ariel.rastreamento.dominio.FatoRegistrado;
import br.ariel.rastreamento.dominio.Ocorrencia;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class OcorrenciaDAO implements IOcorrenciaDAO {

    private final JdbcClient jdbc;

    OcorrenciaDAO(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean gravar(long embarqueId, String chaveCte, Ocorrencia o, long recebimentoId) {
        return jdbc.sql("""
                insert into rastreamento.ocorrencia (embarque_id, chave_cte, codigo, em, descricao, recebimento_id,
                    fora_de_ordem)
                select :e, :k, :c, :em, :d, :r,
                       exists (select from rastreamento.ocorrencia where embarque_id = :e and em > :em)
                on conflict on constraint fato_unico do nothing""")
                .param("e", embarqueId).param("k", chaveCte).param("c", o.codigo()).param("em", o.em())
                .param("d", o.descricao()).param("r", recebimentoId).update() == 1;
    }

    @Override
    public Pagina<FatoRegistrado> listar(long embarqueId, Long antesDe, Limite limite) {
        String corte = antesDe == null ? "" : """
                 and (o.em, o.id) < (select em, id from rastreamento.ocorrencia where id = :antes and embarque_id = :embarque)
                """;
        return Pagina.de(jdbc.sql("""
                select o.id, o.codigo, o.em, o.descricao, r.canal, o.fora_de_ordem
                  from rastreamento.ocorrencia o join rastreamento.recebimento r on r.id = o.recebimento_id
                 where o.embarque_id = :embarque
                """ + corte + " order by o.em desc, o.id desc limit :limite").param("embarque", embarqueId)
                .param("antes", antesDe).param("limite", limite.comSobra())
                .query((rs, i) -> fato(rs)).list(), limite, FatoRegistrado::id);
    }

    private static FatoRegistrado fato(ResultSet rs) throws SQLException {
        int codigo = rs.getInt("codigo");
        return new FatoRegistrado(rs.getLong("id"), codigo,
                CodigoOcorrencia.de(codigo).map(Enum::name).orElse("DESCONHECIDO"), rs.getObject("em", LocalDateTime.class),
                rs.getString("descricao"), rs.getString("canal"), rs.getBoolean("fora_de_ordem"));
    }
}
