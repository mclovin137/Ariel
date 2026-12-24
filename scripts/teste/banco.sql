-- Testes das regras garantidas pelo banco. Roda dentro de uma transação e desfaz tudo no fim.
\set ON_ERROR_STOP on
begin;

create function pg_temp.recusa(comando text, trecho text) returns void language plpgsql as $$
begin
  begin
    execute comando;
  exception when others then
    if position(trecho in sqlerrm) = 0 then
      raise exception 'erro inesperado: "%" (esperado "%")', sqlerrm, trecho;
    end if;
    raise notice 'ok: %', trecho;
    return;
  end;
  raise exception 'deveria recusar: %', comando;
end $$;

create function pg_temp.tabela(v int, inicio date) returns bigint language sql as $$
  insert into tarifacao.tabela_frete (transportadora_id, uf_origem, uf_destino, versao, vigencia, frete_minimo,
      ad_valorem_bp, gris_bp, pedagio_100kg, prazo_dias_uteis)
  select id, 'GO', 'SP', v, daterange(inicio, null), 9000, 30, 15, 450, 3 from tarifacao.transportadora
  returning id $$;

insert into tarifacao.transportadora (cnpj, nome) values ('12ABC34501DE35', 'Ventania Express');
select pg_temp.tabela(1, current_date - 100) as t1 \gset
select pg_temp.tabela(2, current_date + 10) as t2 \gset

insert into tarifacao.faixa_peso values (:t1, '[0,100)', 95), (:t1, '[200,500)', 78);
select pg_temp.recusa(format('update tarifacao.tabela_frete set publicada = true where id = %s', :t1),
                      'não cobrem de 0 ao infinito');
select pg_temp.recusa(format('update tarifacao.tabela_frete set publicada = true where id = %s', :t2),
                      'não cobrem de 0 ao infinito');
select pg_temp.recusa(format('insert into tarifacao.faixa_peso values (%s, ''[50,60)'', 1)', :t1),
                      'faixas_sem_sobreposicao');

insert into tarifacao.faixa_peso values (:t1, '[100,200)', 80), (:t1, '[500,)', 60), (:t2, '[0,)', 70);
update tarifacao.tabela_frete set publicada = true where id = :t1;

select pg_temp.recusa(format('update tarifacao.tabela_frete set frete_minimo = 1 where id = %s', :t1), 'imutável');
select pg_temp.recusa(format('update tarifacao.tabela_frete set publicada = false where id = %s', :t1), 'imutável');
select pg_temp.recusa(format('delete from tarifacao.tabela_frete where id = %s', :t1), 'não pode ser apagada');
select pg_temp.recusa(format('update tarifacao.faixa_peso set valor_kg = 1 where tabela_id = %s', :t1), 'imutável');
select pg_temp.recusa(format('update tarifacao.faixa_peso set tabela_id = %s where tabela_id = %s', :t1, :t2),
                      'imutável');
select pg_temp.recusa(format('update tarifacao.tabela_frete set publicada = true where id = %s', :t2),
                      'vigencia_sem_conflito');

select pg_temp.recusa(format('update tarifacao.tabela_frete set vigencia = daterange(lower(vigencia), (now() at time zone ''America/Sao_Paulo'')::date) where id = %s',
                             :t1), 'imutável');
select pg_temp.recusa('truncate tarifacao.faixa_peso', 'truncate não é permitido');
select pg_temp.recusa('truncate tarifacao.tabela_frete cascade', 'truncate não é permitido');

-- Publicar a versão 2: encerra a vigência anterior e publica a nova, na mesma transação.
update tarifacao.tabela_frete set vigencia = daterange(lower(vigencia), current_date + 10) where id = :t1;
update tarifacao.tabela_frete set publicada = true where id = :t2;
select pg_temp.recusa(format('update tarifacao.tabela_frete set vigencia = daterange(lower(vigencia), null) where id = %s',
                             :t1), 'imutável');

do $$ begin
  if (select array_agg(versao order by versao) from tarifacao.tabela_frete
       where publicada and vigencia @> current_date + 9) <> array[1]
     or (select array_agg(versao order by versao) from tarifacao.tabela_frete
       where publicada and vigencia @> current_date + 10) <> array[2] then
    raise exception 'vigência errada na troca de versão';
  end if;
  if exists (select 1 from pg_constraint c join pg_class o on o.oid = c.conrelid join pg_class d on d.oid = c.confrelid
             where c.contype = 'f' and o.relnamespace <> d.relnamespace) then
    raise exception 'há chave estrangeira entre módulos';
  end if;
end $$;

rollback;
\echo 'banco: todas as regras conferidas'
