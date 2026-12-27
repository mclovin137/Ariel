package br.ariel.notificacao.dao;

import br.ariel.comum.dominio.Limite;
import br.ariel.comum.dominio.Pagina;
import br.ariel.notificacao.dominio.Aviso;
import br.ariel.notificacao.dominio.Envio;
import br.ariel.notificacao.dominio.PosicaoDoEnvio;
import br.ariel.notificacao.dominio.Preferencia;
import br.ariel.rastreamento.dominio.EmbarqueMudouDeEstado;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** A tabela de envios é a fila de saída: um aviso só some dela depois de entregue. */
public interface IEnvioDAO {

    void agendar(EmbarqueMudouDeEstado e, Preferencia p, Aviso aviso);

    /** Separa um lote vencido. O que ficou na fila sem resposta por muito tempo volta a ser candidato. */
    List<Envio> separar(int limite);

    void marcarNaFila(UUID id, Duration prazoDeResposta);

    Optional<Envio> buscar(UUID id);

    void marcarEnviado(UUID id);

    /** Espera 10 s, 40 s, 90 s e 160 s entre tentativas; na quinta falha, desiste e o alerta dispara. */
    void registrarFalha(UUID id);

    /** Dos mais recentes para os mais antigos. {@code clienteId} nulo lista todos; {@code depoisDe} é o último já visto. */
    Pagina<Envio> listar(Long clienteId, PosicaoDoEnvio depoisDe, Limite limite);

    long falhos();

    /** Eventos entre módulos parados há mais de cinco minutos. */
    long eventosParados();
}
