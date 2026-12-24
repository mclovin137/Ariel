create table acesso.cliente (
  id    bigint generated always as identity primary key,
  cnpj  text not null unique check (cnpj ~ '^[0-9A-Z]{12}[0-9]{2}$'),
  nome  text not null check (btrim(nome) <> '')
);

create table acesso.usuario (
  id          bigint generated always as identity primary key,
  email       text   not null unique check (email = lower(email)),
  senha_hash  text   not null,
  papel       text   not null check (papel in ('OPERADOR', 'CLIENTE')),
  cliente_id  bigint references acesso.cliente (id),
  check ((papel = 'CLIENTE') = (cliente_id is not null))
);

-- Registro de eventos do Spring Modulith 2.2 (schemas/v2/schema-postgresql.sql).
create schema eventos;
create table eventos.event_publication (
  id                     uuid primary key,
  listener_id            text not null,
  event_type             text not null,
  serialized_event       text not null,
  publication_date       timestamptz not null,
  completion_date        timestamptz,
  status                 text,
  completion_attempts    int,
  last_resubmission_date timestamptz
);
create index on eventos.event_publication using hash (serialized_event);
create index on eventos.event_publication (completion_date);
