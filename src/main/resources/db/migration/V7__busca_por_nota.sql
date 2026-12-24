-- A busca de embarque por nota fiscal filtra só pelo número.
create index on contratacao.embarque_nota (numero);
