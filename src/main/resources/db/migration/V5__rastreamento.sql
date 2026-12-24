-- Tudo o que chega é gravado aqui antes de qualquer regra.
create table rastreamento.recebimento (
  id                 bigint generated always as identity primary key,
  canal              text        not null check (canal in ('WEBHOOK', 'OCOREN')),
  transportadora_id  bigint      not null,
  conteudo           text        not null,
  recebido_em        timestamptz not null default now(),
  resultado          text        check (resultado in ('ACEITO', 'REPETIDO', 'REVISAO')),
  motivo             text
);
create index on rastreamento.recebimento (id) where resultado is null or resultado = 'REVISAO';

create table rastreamento.situacao (
  embarque_id  bigint  primary key,          -- contratacao.embarque
  estado       text    not null,
  atraso       boolean not null,
  avaria       boolean not null,
  em_revisao   boolean not null
);

create table rastreamento.ocorrencia (
  id              bigint generated always as identity primary key,
  embarque_id     bigint      not null references rastreamento.situacao (embarque_id),
  chave_cte       text        not null,
  codigo          int         not null,
  em              timestamp   not null check (em = date_trunc('minute', em)),
  descricao       text        not null,
  recebimento_id  bigint      not null references rastreamento.recebimento (id),
  fora_de_ordem   boolean     not null,
  constraint fato_unico unique (chave_cte, codigo, em)
);
create index on rastreamento.ocorrencia (embarque_id, em);
