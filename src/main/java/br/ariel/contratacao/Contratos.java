package br.ariel.contratacao;

import br.ariel.contratacao.dominio.Cotacao;
import br.ariel.contratacao.dominio.Embarque;
import br.ariel.contratacao.dominio.NotaFiscal;
import br.ariel.tarifacao.dominio.Carga;
import br.ariel.tarifacao.dominio.Rota;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Persistência de cotações e embarques. */
@Repository
class Contratos {

    private static final String EMBARQUE = """
            select id, cotacao_id, cliente_id, transportadora_id, total total_centavos, previsao, justificativa,
                   chave_cte, protocolo_cte, criado_em
              from contratacao.embarque
            """;
    /** Abaixo disso, a proporção diz pouco e a transportadora conta como sem histórico. */
    private static final int MINIMO_ENTREGAS = 5;

    private final JdbcClient jdbc;
    private final JsonMapper json;

    Contratos(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    void salvar(Cotacao c) {
        jdbc.sql("""
                insert into contratacao.cotacao (id, cliente_id, uf_origem, uf_destino, carga, opcoes, sem_resposta,
                    versao_regra, criada_em)
                values (?, ?, ?, ?, ?::jsonb, ?::jsonb, ?::jsonb, ?, ?)""")
                .params(c.id(), c.clienteId(), c.rota().ufOrigem(), c.rota().ufDestino(),
                        json.writeValueAsString(c.carga()), json.writeValueAsString(c.opcoes()),
                        json.writeValueAsString(c.semResposta()), c.versaoRegra(),
                        OffsetDateTime.ofInstant(c.criadaEm(), java.time.ZoneOffset.UTC)).update();
    }

    Optional<Cotacao> cotacao(UUID id) {
        return jdbc.sql("select * from contratacao.cotacao where id = ?").param(id).query(this::lerCotacao).optional();
    }

    private Cotacao lerCotacao(ResultSet rs, int linha) throws SQLException {
        return new Cotacao(rs.getObject("id", UUID.class), rs.getLong("cliente_id"),
                new Rota(rs.getString("uf_origem"), rs.getString("uf_destino")),
                json.readValue(rs.getString("carga"), Carga.class),
                json.readValue(rs.getString("opcoes"), new TypeReference<List<Cotacao.Opcao>>() { }),
                json.readValue(rs.getString("sem_resposta"), new TypeReference<List<String>>() { }),
                rs.getInt("versao_regra"), rs.getObject("criada_em", OffsetDateTime.class).toInstant());
    }

    /** Entregas no prazo por transportadora, em pontos-base. */
    Map<Long, Integer> desempenho() {
        var porTransportadora = new HashMap<Long, Integer>();
        jdbc.sql("""
                select transportadora_id, (count(*) filter (where no_prazo) * 10000 / count(*))::int bp
                  from contratacao.embarque where no_prazo is not null
                 group by 1 having count(*) >= ?""").param(MINIMO_ENTREGAS)
                .query(rs -> {
                    porTransportadora.put(rs.getLong("transportadora_id"), rs.getInt("bp"));
                });
        return porTransportadora;
    }

    long proximoNumeroCte() {
        return jdbc.sql("select nextval('contratacao.numero_cte')").query(Long.class).single();
    }

    long criarEmbarque(Cotacao c, Cotacao.Opcao opcao, LocalDate previsao, String justificativa,
                       EmissorCte.Autorizado cte) {
        return jdbc.sql("""
                insert into contratacao.embarque (cotacao_id, cliente_id, transportadora_id, total, previsao,
                    justificativa, chave_cte, protocolo_cte, xml_cte)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?) returning id""")
                .params(c.id(), c.clienteId(), opcao.transportadoraId(), opcao.totalCentavos(), previsao, justificativa,
                        cte.chave().valor(), cte.protocolo(), cte.xml()).query(Long.class).single();
    }

    void vincularNota(long embarqueId, NotaFiscal n) {
        jdbc.sql("insert into contratacao.embarque_nota (embarque_id, cnpj_emissor, serie, numero) values (?, ?, ?, ?)")
                .params(embarqueId, n.cnpjEmissor(), n.serie(), n.numero()).update();
    }

    Optional<Embarque> embarque(long id) {
        return jdbc.sql(EMBARQUE + " where id = ?").param(id).query(Embarque.class).optional();
    }

    Optional<Embarque> porChave(String chaveCte) {
        return jdbc.sql(EMBARQUE + " where chave_cte = ?").param(chaveCte).query(Embarque.class).optional();
    }

    Optional<Embarque> porNota(NotaFiscal n) {
        return jdbc.sql(EMBARQUE + """
                 where id = (select embarque_id from contratacao.embarque_nota
                              where cnpj_emissor = ? and serie = ? and numero = ?)""")
                .params(n.cnpjEmissor(), n.serie(), n.numero()).query(Embarque.class).optional();
    }

    /** Número da nota em qualquer série e emissor; {@code clienteId} nulo procura em todos. */
    List<Embarque> porNumeroDaNota(long numero, Long clienteId) {
        return jdbc.sql(EMBARQUE + """
                 where id in (select embarque_id from contratacao.embarque_nota where numero = :n)
                   and (cast(:c as bigint) is null or cliente_id = :c) order by id desc limit 20""")
                .param("n", numero).param("c", clienteId).query(Embarque.class).list();
    }

    /** {@code clienteId} nulo lista todos. */
    List<Embarque> embarques(Long clienteId) {
        return jdbc.sql(EMBARQUE + " where cast(:c as bigint) is null or cliente_id = :c order by id desc limit 200")
                .param("c", clienteId).query(Embarque.class).list();
    }

    String xml(long embarqueId) {
        return jdbc.sql("select xml_cte from contratacao.embarque where id = ?").param(embarqueId)
                .query(String.class).single();
    }

    void registrarDesfecho(long embarqueId, boolean noPrazo) {
        jdbc.sql("update contratacao.embarque set no_prazo = ? where id = ?").params(noPrazo, embarqueId).update();
    }
}
