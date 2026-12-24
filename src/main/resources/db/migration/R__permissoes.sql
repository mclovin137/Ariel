-- Roda em toda subida (${flyway:timestamp}): dá ao papel da aplicação só leitura e escrita de linhas.
do $$
declare esquema text;
begin
  if not exists (select from pg_roles where rolname = 'ariel_app') then
    return;
  end if;
  foreach esquema in array array['tarifacao', 'contratacao', 'rastreamento', 'notificacao', 'acesso', 'eventos'] loop
    execute format('grant usage on schema %I to ariel_app', esquema);
    execute format('grant select, insert, update, delete on all tables in schema %I to ariel_app', esquema);
    execute format('grant usage on all sequences in schema %I to ariel_app', esquema);
  end loop;
end $$;
