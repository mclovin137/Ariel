# Ariel

Mini TMS em monólito modular: cota frete, escolhe a transportadora, gera o embarque e acompanha a entrega. É um projeto de estudo e todos os dados são sintéticos.

**Situação:** as regras de negócio e o banco da tarifação existem e têm testes. Ainda não há API, tela nem deploy. Veja o [roadmap](docs/roadmap.md).

## Rodar

```bash
docker compose up -d --wait
export PGHOST=localhost PGUSER=ariel PGPASSWORD=ariel
scripts/teste/banco.sh   # migrações e regras do banco
mvn verify               # compilação e testes
```

## Módulos (`br.ariel`)

| Módulo | Responsabilidade |
|---|---|
| `tarifacao` | Tabelas de frete, vigência e cálculo |
| `contratacao` | Cotação, ranking, embarque e CT-e simulado |
| `rastreamento` | Ocorrências por webhook e OCOREN, estado do embarque |
| `notificacao` | Avisos ao cliente |
| `roteirizacao` | Rotas e comparação de algoritmos |
| `acesso` | Login, papéis e separação por cliente |

[Decisões](docs/adr) · [Regras do projeto](docs/rules.md) · [Verificação](docs/verificacao.md)
