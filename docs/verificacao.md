# Comandos de verificação

Pré-requisitos: JDK 21, Maven, Node 22, Python 3, PostgreSQL 16 com `psql` e RabbitMQ em `localhost:5672`. Os testes usam as variáveis `PG*` e criam bancos descartáveis. Não deixe outra cópia do Ariel ligada ao mesmo RabbitMQ.

| Comando, na raiz | O que comprova | Limite |
| --- | --- | --- |
| `mvn -B verify` | Compilação sem avisos, testes com PostgreSQL e RabbitMQ reais, modularidade e cobertura | Não cobre o front-end |
| `scripts/teste/banco.sh` | Migrações em banco vazio, vigência, faixas e imutabilidade | Não testa concorrência; usa as variáveis `PG*` |
| `cd frontend && npm test && npm run build` | Testes de unidade e compilação do front | Não abre o navegador |
| `scripts/teste/subir.sh <pasta>` e `cd frontend && npm run e2e` | Fluxo do MVP no navegador, com jar, Caddy e Worker locais | Não usa TLS nem a Cloudflare real |
| `OPERADOR_SENHA=... scripts/contrato.py http://127.0.0.1:8080`, com o sistema no ar | Status e formato do JSON que o front e a Pórcia leem, em `tests/contrato/casos.json` | Cadastra um cliente, uma transportadora e um embarque sintéticos |
| `k6 run carga/cotacao.js` | Meta de 500 cotações por segundo | Depende da máquina |
| `scripts/ci/architecture-review.sh` | Direção das dependências entre módulos e camadas, com violação plantada; SQL só em `dao` | Só analisa `import` e texto |
| `python3 -I scripts/ci/verificar-padroes.py` | Contrato de back-end: camadas, nomes, interfaces, rotas, OpenAPI, páginas e índices de chave estrangeira | Lê o texto; os esquemas do OpenAPI são conferidos por `OpenApiTest` |
| `mvn test -Dtest=OpenApiTest -Dopenapi.gravar=true` | Grava `docs/api/openapi.json` a partir do código | Revise a diferença antes do commit |
| `mvn spring-boot:run -Dspring-boot.run.profiles=dev` | Swagger em `http://localhost:8080/swagger-ui.html` | Só em desenvolvimento |
| `scripts/ci/sintaxe.sh` | Sintaxe de scripts e configurações | — |
| `gitleaks dir --redact .` | Segredos no diretório | Não olha o histórico |

A CI rápida roda em PR para `dev`; a completa, em PR para `main`. As duas chamam `sistema.yml`, que monta a imagem Arm, sobe o compose de produção, percorre o fluxo no navegador e confere o contrato da API.
