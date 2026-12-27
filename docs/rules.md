# Regras do projeto Ariel

Contrato do projeto, apontado por `AGENTS.md`/`CLAUDE.md`. A política global está em `~/.agents/rules.md` (níveis leve, normal e crítica; revisão e QA proporcionais ao risco). Regras abaixo só acrescentam ou restringem; não duplicam a política global.

## Ordem de prioridades

Segurança > desempenho > qualidade de código > tempo de desenvolvimento. Em conflito, a prioridade maior vence e a escolha fica registrada na PR.

## Regras específicas

- Superfícies críticas deste projeto (ex.: autenticação, dados, pagamentos, infraestrutura): cálculo do frete, publicação de tabelas, autorização por cliente, webhook e segredos, migrações.
- Branch e merge: PR para `dev` com CI rápida verde; `main` só recebe versões, com autorização do dono.
- Idioma, estilo e convenções: português no código e nos textos; dinheiro em centavos, percentual em pontos-base, CNPJ e chave de CT-e como texto; decisões em `docs/adr/`.
- Entre módulos circula só o id. Módulo não lê tabela de outro nem cria chave estrangeira para ele.
- Dentro do módulo, camadas do playbook de backend do Puck: `REST ou rotina → Actor → {Service, Builder, DAO, integração}`, com um pacote por função e DTO na borda (ADR 007). Só `actor` e `dominio` são vistos por outro módulo; no `acesso`, também `integracao`.
- O contrato de back-end é [docs/padrao-backend.md](padrao-backend.md), com ids BE-01 a BE-16. O CI confere a parte mecânica com `scripts/ci/verificar-padroes.py`; exceção só em `docs/arquitetura/padroes.json`, com motivo. As escolhas deste projeto estão no ADR 008.
- Mudou a API: grave `docs/api/openapi.json` de novo (`docs/verificacao.md`) e atualize front, `tests/contrato/casos.json` e quem mais consome.
- Só dados sintéticos e layouts públicos. Tabelas, regras e volumes de empresas reais ficam fora do repositório.
- Segredos nunca entram no repositório; credenciais ficam fora do Git.

## Arquivos padrão

Inventário de bibliotecas em `docs/lib.md` e comandos de verificação em `docs/verificacao.md`. Nenhum resultado de teste, custo ou economia é presumido por existir documentação.
