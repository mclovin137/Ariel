# Comandos de verificação

Pré-requisitos: JDK 21, Maven, Node 22, Python 3, PostgreSQL 16 com `psql` e RabbitMQ em `localhost:5672`. Os testes usam as variáveis `PG*` e criam bancos descartáveis. Não deixe outra cópia do Ariel ligada ao mesmo RabbitMQ.

| Comando, na raiz | O que comprova | Limite |
| --- | --- | --- |
| `mvn -B verify` | Compilação sem avisos, testes com PostgreSQL e RabbitMQ reais, modularidade e cobertura | Não cobre o front-end |
| `scripts/teste/banco.sh` | Migrações em banco vazio, vigência, faixas e imutabilidade | Não testa concorrência; usa as variáveis `PG*` |
| `cd frontend && npm test && npm run build` | Testes de unidade e compilação do front | Não abre o navegador |
| `scripts/teste/subir.sh <pasta>` e `cd frontend && npm run e2e` | Fluxo do MVP no navegador, com jar, Caddy e Worker locais | Não usa TLS nem a Cloudflare real |
| `k6 run carga/cotacao.js` | Meta de 500 cotações por segundo | Depende da máquina |
| `scripts/ci/architecture-review.sh` | Direção das dependências, com violação plantada | Só analisa `import` |
| `scripts/ci/sintaxe.sh` | Sintaxe de scripts e configurações | — |
| `gitleaks dir --redact .` | Segredos no diretório | Não olha o histórico |

A CI rápida roda em PR para `dev`; a completa, em PR para `main`. As duas chamam `sistema.yml`, que monta a imagem Arm, sobe o compose de produção e percorre o fluxo no navegador.
