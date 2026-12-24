create table notificacao.preferencia (
  id          bigint generated always as identity primary key,
  cliente_id  bigint not null,               -- acesso.cliente
  fato        text   not null,
  canal       text   not null check (canal in ('EMAIL', 'WEBHOOK')),
  destino     text   not null,
  unique (cliente_id, fato, canal, destino)
);

create table notificacao.envio (
  id             uuid        primary key,
  evento_id      uuid        not null,
  cliente_id     bigint      not null,
  embarque_id    bigint      not null,
  canal          text        not null,
  destino        text        not null,
  assunto        text        not null,
  corpo          text        not null,
  estado         text        not null default 'PENDENTE'
                 check (estado in ('PENDENTE', 'NA_FILA', 'ENVIADO', 'FALHOU')),
  tentativas     int         not null default 0,
  proxima_em     timestamptz not null default now(),
  atualizado_em  timestamptz not null default now(),
  unique (evento_id, canal, destino)
);
create index on notificacao.envio (proxima_em) where estado in ('PENDENTE', 'NA_FILA');
create index on notificacao.envio (cliente_id, atualizado_em desc);
