-- Chaves estrangeiras que ainda não tinham índice. A de tarifacao.faixa_peso (tabela_id) já é atendida pelo índice
-- da restrição faixas_sem_sobreposicao, que começa por ela.
create index usuario_cliente on acesso.usuario (cliente_id);
create index ocorrencia_recebimento on rastreamento.ocorrencia (recebimento_id);

-- Ordem das listagens paginadas por cursor.
create index cliente_nome on acesso.cliente (nome, id);
create index transportadora_nome on tarifacao.transportadora (nome, id);
create index envio_recentes on notificacao.envio (atualizado_em desc, id desc);

-- A métrica de avisos que falharam é lida a cada coleta e percorria a tabela inteira.
create index envio_falhos on notificacao.envio (id) where estado = 'FALHOU';
