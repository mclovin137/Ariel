package br.ariel.contratacao.dao;

import br.ariel.contratacao.dominio.Cotacao;
import br.ariel.tarifacao.dominio.Carga;
import br.ariel.tarifacao.dominio.Rota;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Repository
class CotacaoDAO implements ICotacaoDAO {

    private final JdbcClient jdbc;
    private final JsonMapper json;

    CotacaoDAO(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    public void salvar(Cotacao c) {
        jdbc.sql("""
                insert into contratacao.cotacao (id, cliente_id, uf_origem, uf_destino, carga, opcoes, sem_resposta,
                    versao_regra, criada_em)
                values (?, ?, ?, ?, ?::jsonb, ?::jsonb, ?::jsonb, ?, ?)""")
                .params(c.id(), c.clienteId(), c.rota().ufOrigem(), c.rota().ufDestino(),
                        json.writeValueAsString(c.carga()), json.writeValueAsString(c.opcoes()),
                        json.writeValueAsString(c.semResposta()), c.versaoRegra(),
                        OffsetDateTime.ofInstant(c.criadaEm(), ZoneOffset.UTC)).update();
    }

    @Override
    public Optional<Cotacao> buscar(UUID id) {
        return jdbc.sql("select * from contratacao.cotacao where id = ?").param(id).query(this::ler).optional();
    }

    private Cotacao ler(ResultSet rs, int linha) throws SQLException {
        return new Cotacao(rs.getObject("id", UUID.class), rs.getLong("cliente_id"),
                new Rota(rs.getString("uf_origem"), rs.getString("uf_destino")),
                json.readValue(rs.getString("carga"), Carga.class),
                json.readValue(rs.getString("opcoes"), new TypeReference<List<Cotacao.Opcao>>() { }),
                json.readValue(rs.getString("sem_resposta"), new TypeReference<List<String>>() { }),
                rs.getInt("versao_regra"), rs.getObject("criada_em", OffsetDateTime.class).toInstant());
    }
}
