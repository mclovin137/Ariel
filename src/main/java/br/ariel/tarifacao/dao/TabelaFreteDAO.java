package br.ariel.tarifacao.dao;

import br.ariel.comum.dominio.Limite;
import br.ariel.comum.dominio.Pagina;
import br.ariel.tarifacao.dominio.FaixaPeso;
import br.ariel.tarifacao.dominio.FaixasPeso;
import br.ariel.tarifacao.dominio.Rascunho;
import br.ariel.tarifacao.dominio.ResumoDaTabela;
import br.ariel.tarifacao.dominio.Rota;
import br.ariel.tarifacao.dominio.TabelaFrete;
import br.ariel.tarifacao.dominio.TabelaVigente;
import br.ariel.tarifacao.dominio.Transportadora;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class TabelaFreteDAO implements ITabelaFreteDAO {

    private record Linha(Transportadora transportadora, long id, int versao, long minimo, int adValorem, int gris,
                         long pedagio, long tde, int prazo, FaixaPeso faixa) {
    }

    private static final String TABELAS_COM_FAIXAS = """
            select r.id transportadora_id, r.cnpj, r.nome, t.id, t.versao, t.frete_minimo, t.ad_valorem_bp, t.gris_bp,
                   t.pedagio_100kg, t.tde, t.prazo_dias_uteis, lower(f.peso) de, upper(f.peso) ate, f.valor_kg
              from tarifacao.tabela_frete t
              join tarifacao.transportadora r on r.id = t.transportadora_id
              join tarifacao.faixa_peso f on f.tabela_id = t.id
            """;

    /** A primeira comparação é redundante: serve para o banco começar pelo índice de nome da transportadora. */
    private static final String DEPOIS_DA_TABELA = """
             where (r.nome, r.id) >= (
                       select u.nome, u.id from tarifacao.tabela_frete v
                         join tarifacao.transportadora u on u.id = v.transportadora_id where v.id = :depois)
               and (r.nome, r.id, t.uf_origem, t.uf_destino, -t.versao) > (
                       select u.nome, u.id, v.uf_origem, v.uf_destino, -v.versao from tarifacao.tabela_frete v
                         join tarifacao.transportadora u on u.id = v.transportadora_id where v.id = :depois)
            """;

    private final JdbcClient jdbc;

    TabelaFreteDAO(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Pagina<ResumoDaTabela> resumos(Long depoisDe, Limite limite) {
        return Pagina.de(jdbc.sql("""
                select t.id, r.nome transportadora, t.uf_origem, t.uf_destino, t.versao, lower(t.vigencia) inicio,
                       upper(t.vigencia) fim, t.publicada
                  from tarifacao.tabela_frete t join tarifacao.transportadora r on r.id = t.transportadora_id
                """ + (depoisDe == null ? "" : DEPOIS_DA_TABELA) + """
                 order by r.nome, r.id, t.uf_origem, t.uf_destino, t.versao desc limit :limite""")
                .param("depois", depoisDe).param("limite", limite.comSobra()).query(ResumoDaTabela.class).list(),
                limite, ResumoDaTabela::id);
    }

    @Override
    public Optional<TabelaFrete> porId(long id) {
        return montar(jdbc.sql(TABELAS_COM_FAIXAS + " where t.id = ? order by t.id, f.peso").param(id)
                .query(TabelaFreteDAO::linha).list()).stream().map(TabelaVigente::tabela).findFirst();
    }

    @Override
    public List<TabelaVigente> vigentes(Rota rota, LocalDate dia) {
        return montar(jdbc.sql(TABELAS_COM_FAIXAS + """
                 where t.publicada and t.uf_origem = ? and t.uf_destino = ? and t.vigencia @> ?::date
                 order by t.id, f.peso""")
                .params(rota.ufOrigem(), rota.ufDestino(), dia).query(TabelaFreteDAO::linha).list());
    }

    @Override
    public long criar(long transportadoraId, Rota rota, LocalDate inicio, TabelaFrete c) {
        long id = jdbc.sql("""
                insert into tarifacao.tabela_frete (transportadora_id, uf_origem, uf_destino, versao, vigencia,
                    frete_minimo, ad_valorem_bp, gris_bp, pedagio_100kg, tde, prazo_dias_uteis)
                select :t, :o, :d, coalesce(max(versao), 0) + 1, daterange(:inicio, null), :minimo, :adv, :gris,
                       :pedagio, :tde, :prazo
                  from tarifacao.tabela_frete where transportadora_id = :t and uf_origem = :o and uf_destino = :d
                returning id""")
                .param("t", transportadoraId).param("o", rota.ufOrigem()).param("d", rota.ufDestino())
                .param("inicio", inicio).param("minimo", c.freteMinimoCentavos()).param("adv", c.adValoremBp())
                .param("gris", c.grisBp()).param("pedagio", c.pedagio100kgCentavos()).param("tde", c.tdeCentavos())
                .param("prazo", c.prazoDiasUteis()).query(Long.class).single();
        for (var f : c.faixas().itens()) {
            jdbc.sql("insert into tarifacao.faixa_peso (tabela_id, peso, valor_kg) values (?, numrange(?, ?), ?)")
                    .params(id, BigDecimal.valueOf(f.deKg()), f.ateKg() == null ? null : BigDecimal.valueOf(f.ateKg()),
                            f.valorKgCentavos()).update();
        }
        return id;
    }

    @Override
    public Optional<Rascunho> travarRascunho(long id) {
        return jdbc.sql("""
                select id, transportadora_id, uf_origem, uf_destino, versao, lower(vigencia) inicio
                  from tarifacao.tabela_frete where id = ? and not publicada for update""").param(id)
                .query((rs, i) -> new Rascunho(rs.getLong("id"), rs.getLong("transportadora_id"),
                        new Rota(rs.getString("uf_origem"), rs.getString("uf_destino")), rs.getInt("versao"),
                        rs.getObject("inicio", LocalDate.class))).optional();
    }

    @Override
    public List<LocalDate> publicadasAPartirDe(Rascunho r) {
        return jdbc.sql("""
                select lower(vigencia) from tarifacao.tabela_frete
                 where publicada and transportadora_id = ? and uf_origem = ? and uf_destino = ?
                   and vigencia && daterange(?, null) order by 1""")
                .params(r.transportadoraId(), r.rota().ufOrigem(), r.rota().ufDestino(), r.inicio())
                .query(LocalDate.class).list();
    }

    @Override
    public void encerrarAnterior(Rascunho r) {
        jdbc.sql("""
                update tarifacao.tabela_frete set vigencia = daterange(lower(vigencia), ?)
                 where publicada and transportadora_id = ? and uf_origem = ? and uf_destino = ? and vigencia @> ?::date""")
                .params(r.inicio(), r.transportadoraId(), r.rota().ufOrigem(), r.rota().ufDestino(), r.inicio())
                .update();
    }

    @Override
    public void marcarPublicada(long id) {
        jdbc.sql("update tarifacao.tabela_frete set publicada = true where id = ?").param(id).update();
    }

    private static Linha linha(ResultSet rs, int numero) throws SQLException {
        var ate = rs.getBigDecimal("ate");
        return new Linha(new Transportadora(rs.getLong("transportadora_id"), rs.getString("cnpj"), rs.getString("nome")),
                rs.getLong("id"), rs.getInt("versao"), rs.getLong("frete_minimo"), rs.getInt("ad_valorem_bp"),
                rs.getInt("gris_bp"), rs.getLong("pedagio_100kg"), rs.getLong("tde"), rs.getInt("prazo_dias_uteis"),
                new FaixaPeso(rs.getBigDecimal("de").longValueExact(), ate == null ? null : ate.longValueExact(),
                        rs.getLong("valor_kg")));
    }

    private static List<TabelaVigente> montar(List<Linha> linhas) {
        var porTabela = new LinkedHashMap<Long, List<Linha>>();
        linhas.forEach(l -> porTabela.computeIfAbsent(l.id(), id -> new ArrayList<>()).add(l));
        return porTabela.values().stream().map(grupo -> {
            var l = grupo.getFirst();
            var faixas = new FaixasPeso(grupo.stream().map(Linha::faixa).toList());
            return new TabelaVigente(l.transportadora(), new TabelaFrete(l.id(), l.versao(), faixas,
                    l.minimo(), l.adValorem(), l.gris(), l.pedagio(), l.tde(), l.prazo()));
        }).toList();
    }
}
