# Roadmap

Fonte do escopo: documento “Ariel: arquitetura e roadmap”. Cada etapa é uma versão. Task só fica `concluída` após o merge em `dev` com a CI rápida verde; `bloqueada` depende de algo fora do repositório.

## v0.1.0 — Etapa 0: fundação e deploy · em andamento

Aceite: um commit chega sozinho à URL pública, e uma violação de módulo proposital quebra o CI.

| # | Task | Conclusão | Status |
|---|---|---|---|
| 0.1 | Repositório, template do Puck, README, licença e ADRs | PR integrado em `dev` | concluída |
| 0.2 | Seis módulos e teste de modularidade | `mvn verify` verde | concluída |
| 0.3 | Um esquema por módulo no PostgreSQL | `scripts/teste/banco.sh` | concluída |
| 0.4 | CI com build, testes e imagem Arm | Job `fluxo-em-arm` verde | concluída |
| 0.5 | VM, com a memória usada registrada | Número neste arquivo | bloqueada: conta Oracle |
| 0.6 | Angular na Cloudflare chamando a API | URL pública responde | bloqueada: conta Cloudflare |
| 0.7 | Deploy e backup automáticos | Restauração testada | escrita; restauração testada fora da VM; deploy bloqueado por 0.5 e 0.6 |

**Pendências da revisão de segurança:** exigir `gate-rapida` e `auditoria` em `dev` e `gate` em `main` (configuração do GitHub, só o dono); fixar as imagens Docker por digest; limitar envios simultâneos por cliente, porque muitos webhooks lentos de um ainda atrasam os outros em alguns segundos.

**Memória em Arm, medida na CI:** aplicação 320 MB, RabbitMQ 161 MB, PostgreSQL 62 MB, Caddy 12 MB e Mailpit 8 MB, logo depois do fluxo completo e sem o mapa real. A estimativa era de 3 GB.

## Etapas 1 a 7

| Versão | Etapa | Pronto quando | Prova | Status |
|---|---|---|---|---|
| v0.2.0 | 1. Tarifação | Propriedades passam; buraco e sobreposição recusados | `CalculadoraFreteTest`, `TarifacaoTest`, `banco.sh` | concluída |
| v0.3.0 | 2. Cotação | Cotação antiga refeita com o mesmo valor | `ContratacaoTest`, `ConsultaParalelaTest` | concluída |
| v0.4.0 | 3. Embarque e acesso | XML passa no XSD, inclusive com CNPJ alfanumérico | `EmissorCteTest`, `AcessoTest` | concluída |
| v0.5.0 | 4. Rastreamento | O mesmo fato pelos dois canais aparece uma vez | `RastreamentoTest` | concluída |
| v1.0.0 | 5. Notificação (**fecha o MVP**) | Derrubar o broker não perde aviso; fluxo inteiro na URL pública | `QuedaDoBrokerTest`, `frontend/e2e/fluxo.mjs` | concluída fora da URL pública, que depende da etapa 0 |
| v1.1.0 | 6. Rotas | A* com o custo do Dijkstra em 1.000 pares | `RoteirizadorTest`, `MapaRealTest` | concluída; o mapa real depende de baixar o extrato do OpenStreetMap |
| v1.2.0 | 7. Carga | 500 cotações/s com p95 abaixo de 300 ms no notebook | [ADR 005](adr/005-sem-cache.md) | medida em ambiente de desenvolvimento; falta repetir no notebook |

Fechar cada versão (promoção para `main`, revisão humana e tag) depende do dono.

## v1.3.0 — Etapa 8: extensões · em proposta

Cada uma com o próprio PRD, em [docs/prd](prd/README.md).
