create table tarifacao.transportadora (
  id    bigint generated always as identity primary key,
  cnpj  text not null unique check (cnpj ~ '^[0-9A-Z]{12}[0-9]{2}$'),  -- texto: o CNPJ pode ter letras
  nome  text not null check (btrim(nome) <> '')
);

create table tarifacao.tabela_frete (
  id                bigint generated always as identity primary key,
  transportadora_id bigint    not null references tarifacao.transportadora (id),
  uf_origem         text      not null check (uf_origem ~ '^[A-Z]{2}$'),
  uf_destino        text      not null check (uf_destino ~ '^[A-Z]{2}$'),
  versao            int       not null check (versao > 0),
  vigencia          daterange not null check (not isempty(vigencia) and not lower_inf(vigencia)),
  frete_minimo      bigint    not null check (frete_minimo >= 0),       -- centavos
  ad_valorem_bp     int       not null check (ad_valorem_bp >= 0),      -- pontos-base: 30 = 0,30%
  gris_bp           int       not null check (gris_bp >= 0),
  pedagio_100kg     bigint    not null check (pedagio_100kg >= 0),      -- centavos por fração de 100 kg
  tde               bigint    not null default 0 check (tde >= 0),      -- centavos
  prazo_dias_uteis  int       not null check (prazo_dias_uteis > 0),
  publicada         boolean   not null default false,
  revisao           bigint    not null default 0,                        -- sobe a cada edição de faixa
  unique (transportadora_id, uf_origem, uf_destino, versao),
  constraint vigencia_sem_conflito exclude using gist (
    transportadora_id with =, uf_origem with =, uf_destino with =, vigencia with &&) where (publicada)
);

create index tabela_frete_rota on tarifacao.tabela_frete (uf_origem, uf_destino) where publicada;

create table tarifacao.faixa_peso (
  tabela_id bigint   not null references tarifacao.tabela_frete (id) on delete cascade,
  peso      numrange not null check (not isempty(peso) and lower_inc(peso) and not upper_inc(peso)),
  valor_kg  bigint   not null check (valor_kg > 0),                     -- centavos por kg
  constraint faixas_sem_sobreposicao exclude using gist (tabela_id with =, peso with &&)
);

-- Publicar exige faixas de 0 ao infinito. Depois de publicada, só o fim da vigência pode ser antecipado, e nunca
-- para hoje ou antes (dia de Brasília): um dia que já teve preço não pode ganhar outro. O fim é exclusivo.
create function tarifacao.proteger_tabela() returns trigger language plpgsql as $$
begin
  if tg_op = 'DELETE' then
    if old.publicada then
      raise exception 'tabela % publicada não pode ser apagada', old.id using errcode = 'restrict_violation';
    end if;
    return old;
  end if;
  if tg_op = 'INSERT' then
    if new.publicada then
      raise exception 'crie a tabela como rascunho e publique depois' using errcode = 'restrict_violation';
    end if;
    return new;
  end if;
  if old.publicada then
    if (to_jsonb(new) - 'vigencia') is distinct from (to_jsonb(old) - 'vigencia')
       or lower(new.vigencia) is distinct from lower(old.vigencia)
       or not new.vigencia <@ old.vigencia
       or (upper(new.vigencia) is distinct from upper(old.vigencia)
           and upper(new.vigencia) <= (now() at time zone 'America/Sao_Paulo')::date) then
      raise exception 'tabela % publicada é imutável; crie outra versão', old.id using errcode = 'restrict_violation';
    end if;
  elsif new.publicada and not coalesce(
      (select range_agg(peso) = '{[0,)}'::nummultirange from tarifacao.faixa_peso where tabela_id = new.id), false) then
    raise exception 'as faixas da tabela % não cobrem de 0 ao infinito', new.id using errcode = 'check_violation';
  end if;
  return new;
end $$;

create trigger proteger_tabela before insert or update or delete on tarifacao.tabela_frete
  for each row execute function tarifacao.proteger_tabela();

-- Editar faixa atualiza a tabela dona. Isso aplica a imutabilidade acima e faz edição e publicação simultâneas
-- disputarem a mesma linha, em qualquer nível de isolamento.
create function tarifacao.proteger_faixa() returns trigger language plpgsql as $$
begin
  update tarifacao.tabela_frete set revisao = revisao + 1
   where id in (case when tg_op <> 'DELETE' then new.tabela_id end, case when tg_op <> 'INSERT' then old.tabela_id end);
  return case tg_op when 'DELETE' then old else new end;
end $$;

create trigger proteger_faixa before insert or update or delete on tarifacao.faixa_peso
  for each row execute function tarifacao.proteger_faixa();

-- TRUNCATE não dispara gatilho de linha.
create function tarifacao.recusar_truncate() returns trigger language plpgsql as $$
begin
  raise exception 'truncate não é permitido em %', tg_table_name using errcode = 'restrict_violation';
end $$;

create trigger recusar_truncate before truncate on tarifacao.tabela_frete
  for each statement execute function tarifacao.recusar_truncate();
create trigger recusar_truncate before truncate on tarifacao.faixa_peso
  for each statement execute function tarifacao.recusar_truncate();
