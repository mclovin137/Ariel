package br.ariel.contratacao.dao;

import br.ariel.comum.dominio.Limite;
import br.ariel.comum.dominio.Pagina;
import br.ariel.contratacao.dominio.Cotacao;
import br.ariel.contratacao.dominio.CteAutorizado;
import br.ariel.contratacao.dominio.Embarque;
import br.ariel.contratacao.dominio.NotaFiscal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class EmbarqueDAO implements IEmbarqueDAO {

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

    @Override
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

    @Override
    public long proximoNumeroCte() {
        return jdbc.sql("select nextval('contratacao.numero_cte')").query(Long.class).single();
    }

    @Override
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

    @Override
    public void vincularNota(long embarqueId, NotaFiscal n) {
        try {
            jdbc.sql("insert into contratacao.embarque_nota (embarque_id, cnpj_emissor, serie, numero) values (?, ?, ?, ?)")
                    .params(embarqueId, n.cnpjEmissor(), n.serie(), n.numero()).update();
        } catch (DuplicateKeyException e) {
            throw new IllegalStateException("uma das notas fiscais já está em outro embarque", e);
        }
    }

    @Override
    public Optional<Embarque> buscar(long id) {
        return jdbc.sql(EMBARQUE + " where id = ?").param(id).query(Embarque.class).optional();
    }

    @Override
    public Optional<Embarque> porChave(String chaveCte) {
        return jdbc.sql(EMBARQUE + " where chave_cte = ?").param(chaveCte).query(Embarque.class).optional();
    }

    @Override
    public Optional<Embarque> porNota(NotaFiscal n) {
        return jdbc.sql(EMBARQUE + """
                 where id = (select embarque_id from contratacao.embarque_nota
                              where cnpj_emissor = ? and serie = ? and numero = ?)""")
                .params(n.cnpjEmissor(), n.serie(), n.numero()).query(Embarque.class).optional();
    }

    @Override
    public Pagina<Embarque> porNumeroDaNota(long numero, Long clienteId, Long depoisDe, Limite limite) {
        return paginar(" where id in (select embarque_id from contratacao.embarque_nota where numero = :numero)",
                Map.of("numero", numero), clienteId, depoisDe, limite);
    }

    @Override
    public Pagina<Embarque> listar(Long clienteId, Long depoisDe, Limite limite) {
        return paginar(" where true", Map.of(), clienteId, depoisDe, limite);
    }

    /** Cada filtro só entra no texto quando existe: com "ou nulo", o banco deixaria de usar o índice do cliente. */
    private Pagina<Embarque> paginar(String filtro, Map<String, ?> valores, Long clienteId, Long depoisDe, Limite limite) {
        String sql = EMBARQUE + filtro + (clienteId == null ? "" : " and cliente_id = :cliente")
                + (depoisDe == null ? "" : " and id < :depois") + " order by id desc limit :limite";
        return Pagina.de(jdbc.sql(sql).params(valores).param("cliente", clienteId).param("depois", depoisDe)
                .param("limite", limite.comSobra()).query(Embarque.class).list(), limite, Embarque::id);
    }

    @Override
    public String xml(long embarqueId) {
        return jdbc.sql("select xml_cte from contratacao.embarque where id = ?").param(embarqueId)
                .query(String.class).single();
    }

    @Override
    public void registrarDesfecho(long embarqueId, boolean noPrazo) {
        jdbc.sql("update contratacao.embarque set no_prazo = ? where id = ?").params(noPrazo, embarqueId).update();
    }
}
