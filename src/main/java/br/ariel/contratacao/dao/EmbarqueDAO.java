package br.ariel.contratacao.dao;

import br.ariel.contratacao.dominio.Cotacao;
import br.ariel.contratacao.dominio.CteAutorizado;
import br.ariel.contratacao.dominio.Embarque;
import br.ariel.contratacao.dominio.NotaFiscal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class EmbarqueDAO {

    private static final String EMBARQUE = """
            select id, cotacao_id, cliente_id, transportadora_id, total total_centavos, previsao, justificativa,
                   chave_cte, protocolo_cte, criado_em
              from contratacao.embarque
            """;
    /** Abaixo disso, a proporção diz pouco e a transportadora conta como sem histórico. */
    private static final int MINIMO_ENTREGAS = 5;

    private final JdbcClient jdbc;

    EmbarqueDAO(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Entregas no prazo por transportadora, em pontos-base. */
    public Map<Long, Integer> desempenho() {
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

    public long proximoNumeroCte() {
        return jdbc.sql("select nextval('contratacao.numero_cte')").query(Long.class).single();
    }

    public long criar(Cotacao c, Cotacao.Opcao opcao, LocalDate previsao, String justificativa,
                       CteAutorizado cte) {
        try {
            return jdbc.sql("""
                    insert into contratacao.embarque (cotacao_id, cliente_id, transportadora_id, total, previsao,
                        justificativa, chave_cte, protocolo_cte, xml_cte)
                    values (?, ?, ?, ?, ?, ?, ?, ?, ?) returning id""")
                    .params(c.id(), c.clienteId(), opcao.transportadoraId(), opcao.totalCentavos(), previsao, justificativa,
                            cte.chave().valor(), cte.protocolo(), cte.xml()).query(Long.class).single();
        } catch (DuplicateKeyException e) {
            throw new IllegalStateException("esta cotação já foi contratada", e);
        }
    }

    public void vincularNota(long embarqueId, NotaFiscal n) {
        try {
            jdbc.sql("insert into contratacao.embarque_nota (embarque_id, cnpj_emissor, serie, numero) values (?, ?, ?, ?)")
                    .params(embarqueId, n.cnpjEmissor(), n.serie(), n.numero()).update();
        } catch (DuplicateKeyException e) {
            throw new IllegalStateException("uma das notas fiscais já está em outro embarque", e);
        }
    }

    public Optional<Embarque> buscar(long id) {
        return jdbc.sql(EMBARQUE + " where id = ?").param(id).query(Embarque.class).optional();
    }

    public Optional<Embarque> porChave(String chaveCte) {
        return jdbc.sql(EMBARQUE + " where chave_cte = ?").param(chaveCte).query(Embarque.class).optional();
    }

    public Optional<Embarque> porNota(NotaFiscal n) {
        return jdbc.sql(EMBARQUE + """
                 where id = (select embarque_id from contratacao.embarque_nota
                              where cnpj_emissor = ? and serie = ? and numero = ?)""")
                .params(n.cnpjEmissor(), n.serie(), n.numero()).query(Embarque.class).optional();
    }

    /** Número da nota em qualquer série e emissor; {@code clienteId} nulo procura em todos. */
    public List<Embarque> porNumeroDaNota(long numero, Long clienteId, int limite) {
        return jdbc.sql(EMBARQUE + """
                 where id in (select embarque_id from contratacao.embarque_nota where numero = :n)
                   and (cast(:c as bigint) is null or cliente_id = :c) order by id desc limit :l""")
                .param("n", numero).param("c", clienteId).param("l", limite).query(Embarque.class).list();
    }

    /** {@code clienteId} nulo lista todos. */
    public List<Embarque> listar(Long clienteId, int limite) {
        return jdbc.sql(EMBARQUE + " where cast(:c as bigint) is null or cliente_id = :c order by id desc limit :l")
                .param("c", clienteId).param("l", limite).query(Embarque.class).list();
    }

    public String xml(long embarqueId) {
        return jdbc.sql("select xml_cte from contratacao.embarque where id = ?").param(embarqueId)
                .query(String.class).single();
    }

    public void registrarDesfecho(long embarqueId, boolean noPrazo) {
        jdbc.sql("update contratacao.embarque set no_prazo = ? where id = ?").params(noPrazo, embarqueId).update();
    }
}
