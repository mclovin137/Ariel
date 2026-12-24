# Roadmap

Fonte do escopo: documento “Ariel: arquitetura e roadmap”. Cada etapa é uma versão. Task só fica `concluída` após o merge em `dev` com a CI rápida verde; `em PR` significa testada e aguardando merge.

## v0.1.0 — Etapa 0: fundação e deploy · em andamento

Aceite: um commit chega sozinho à URL pública, e uma violação de módulo proposital quebra o CI.

| # | Task | Conclusão | Status |
|---|---|---|---|
| 0.1 | Repositório, template do Puck, README, licença e ADRs | PR integrado em `dev` | concluída |
| 0.2 | Seis módulos e teste de modularidade | `mvn verify` verde | concluída |
| 0.3 | Um esquema por módulo no PostgreSQL | `scripts/teste/banco.sh` | concluída |
| 0.4 | CI com build, testes e imagem Arm | Execução verde no GitHub | parcial: falta a imagem Arm |
| 0.5 | VM, com a memória usada registrada | Número neste arquivo | pendente: conta Oracle |
| 0.6 | Angular na Cloudflare chamando a API | URL pública responde | pendente: conta Cloudflare |
| 0.7 | Deploy e backup automáticos | Restauração testada | pendente |

**Pendências da revisão de segurança:** exigir `gate-rapida` e `auditoria` em `dev` e `gate` em `main` (configuração do GitHub, só o dono); fixar `postgres:16` por digest; a aplicação deve usar um papel que não seja dono do esquema (entra com a task 1.4).

## v0.2.0 — Etapa 1: tarifação · em andamento

Aceite: as propriedades do frete passam; buraco e sobreposição são recusados.

| # | Task | Conclusão | Status |
|---|---|---|---|
| 1.1 | Cálculo com peso de corte | `CalculadoraFreteTest` | concluída |
| 1.2 | Validação das faixas e CSV | `FaixasPesoTest` | concluída |
| 1.3 | Tabelas imutáveis e troca de vigência no banco | `scripts/teste/banco.sh` | concluída |
| 1.4 | Serviço e API de cadastro e publicação | Teste com PostgreSQL real | pendente |

## Etapas seguintes

Antes de ligar o webhook e a importação (v0.5.0): segredo por transportadora com ao menos 32 bytes, conferido contra o dono do embarque; deduplicação; limite de bytes na entrada.

| Versão | Etapa | Pronto quando | Já existe |
|---|---|---|---|
| v0.3.0 | 2. Cotação | Cotação antiga refeita com o mesmo valor | Ranking |
| v0.4.0 | 3. Embarque e acesso | XML passa no XSD, inclusive com CNPJ alfanumérico | Chave do CT-e |
| v0.5.0 | 4. Rastreamento | O mesmo fato pelos dois canais aparece uma vez | Estados, leitor de OCOREN e assinatura do webhook |
| v1.0.0 | 5. Notificação (**fecha o MVP**) | Derrubar o broker não perde aviso; fluxo inteiro na URL pública | — |
| v1.1.0 | 6. Rotas | A* com o custo do Dijkstra em 1.000 pares | Os seis algoritmos |
| v1.2.0 | 7. Carga | 500 cotações/s com p95 abaixo de 300 ms no notebook | — |
| v1.3.0 | 8. Extensões | Um PRD por extensão | — |
