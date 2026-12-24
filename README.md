# Ariel

Mini TMS em monólito modular: cota frete, escolhe a transportadora, gera o embarque e acompanha a entrega. É um projeto de estudo e todos os dados são sintéticos.

**Situação:** o fluxo inteiro funciona, da tabela de frete ao aviso de entrega, e roda na CI em Arm com o compose de produção. Falta publicar: isso depende de contas na Oracle e na Cloudflare. Veja o [roadmap](docs/roadmap.md).

## Rodar

```bash
docker compose up -d --wait          # PostgreSQL, RabbitMQ e Mailpit
export ARIEL_OPERADOR_EMAIL=voce@exemplo.com ARIEL_OPERADOR_SENHA='uma senha com 12 ou mais'
mvn spring-boot:run
cd frontend && npm ci && npm start   # em outro terminal
```

- Aplicação: http://localhost:4200
- E-mails enviados: http://localhost:8025

O primeiro operador é criado na primeira subida, com o e-mail e a senha acima.

## Módulos (`br.ariel`)

| Módulo | Responsabilidade |
|---|---|
| `tarifacao` | Tabelas de frete, vigência e cálculo |
| `contratacao` | Cotação, ranking, embarque e CT-e simulado |
| `rastreamento` | Ocorrências por webhook e OCOREN, estado do embarque |
| `notificacao` | Avisos ao cliente |
| `roteirizacao` | Rotas e comparação de algoritmos |
| `acesso` | Login, papéis e separação por cliente |

[Decisões](docs/adr) · [Regras do projeto](docs/rules.md) · [Verificação](docs/verificacao.md) · [Operação](docs/operacao.md) · [PRDs](docs/prd/README.md)
