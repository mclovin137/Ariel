# Comandos de verificação

Pré-requisitos: JDK 21, Maven, Python 3 e PostgreSQL 16 com `psql`.

| Comando, na raiz | O que comprova | Limite |
| --- | --- | --- |
| `mvn -B verify` | Compilação sem avisos, testes, modularidade e cobertura | Não usa banco ainda |
| `scripts/teste/banco.sh` | Migrações em banco vazio, vigência, faixas e imutabilidade | Não testa concorrência; usa as variáveis `PG*` |
| `scripts/ci/architecture-review.sh` | Direção das dependências, com violação plantada | Só analisa `import` |
| `scripts/ci/sintaxe.sh` | Sintaxe de scripts e configurações | — |
| `gitleaks dir --redact .` | Segredos no diretório | Não olha o histórico |

A CI rápida roda em PR para `dev`; a completa, em PR para `main`. O `code-review.sh` da CI completa ainda exige um `checkstyle.xml`, que precisa existir antes da primeira promoção.
