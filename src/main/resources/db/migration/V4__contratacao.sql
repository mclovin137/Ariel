create table contratacao.cotacao (
  id            uuid primary key,
  cliente_id    bigint      not null,        -- acesso.cliente
  uf_origem     text        not null,
  uf_destino    text        not null,
  carga         jsonb       not null,
  opcoes        jsonb       not null,        -- ranking com os itens de cada preço
  sem_resposta  jsonb       not null,
  versao_regra  int         not null,
  criada_em     timestamptz not null default now()
);
create index on contratacao.cotacao (cliente_id, criada_em desc);

create sequence contratacao.numero_cte maxvalue 999999999;

create table contratacao.embarque (
  id                 bigint generated always as identity primary key,
  cotacao_id         uuid        not null unique references contratacao.cotacao (id),
  cliente_id         bigint      not null,
  transportadora_id  bigint      not null,   -- tarifacao.transportadora
  total              bigint      not null,   -- centavos
  previsao           date        not null,
  justificativa      text,
  chave_cte          text        not null unique,
  protocolo_cte      text        not null,
  xml_cte            text        not null,
  criado_em          timestamptz not null default now(),
  no_prazo           boolean                  -- nulo até a entrega
);
create index on contratacao.embarque (cliente_id, id desc);
create index on contratacao.embarque (transportadora_id) include (no_prazo) where no_prazo is not null;

create table contratacao.embarque_nota (
  embarque_id   bigint not null references contratacao.embarque (id),
  cnpj_emissor  text   not null check (cnpj_emissor ~ '^[0-9A-Z]{12}[0-9]{2}$'),
  serie         int    not null check (serie between 0 and 999),
  numero        bigint not null check (numero between 1 and 999999999),
  primary key (cnpj_emissor, serie, numero)
);
create index on contratacao.embarque_nota (embarque_id);
