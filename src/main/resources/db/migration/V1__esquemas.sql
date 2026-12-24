-- Um esquema por módulo. Entre módulos só circula o id: não crie chave estrangeira para outro esquema.
create extension if not exists btree_gist;

create schema tarifacao;
create schema contratacao;
create schema rastreamento;
create schema notificacao;
create schema roteirizacao;
create schema acesso;
