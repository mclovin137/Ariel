# ADR 008: contrato de back-end do Puck

Status: proposta em 27/12/2026. O dono pediu a adequação e escolheu a interface em todo DAO e integração externa e a rota `/api/v1`; os detalhes aguardam o aceite dele.

**Contexto.** O Puck passou a ter um contrato único de back-end, copiado em [docs/padrao-backend.md](../padrao-backend.md). O Ariel já seguia as camadas (ADR 007), mas não versionava a API, não publicava OpenAPI, usava DAO sem interface e cortava as listagens num limite fixo, sem página seguinte.

**Decisão**

- **BE-03.** Todo DAO, o emissor de CT-e e o mapa real têm interface `I`, e a classe deixa de ser pública. Substitui a regra do ADR 007 que pedia duas implementações.
- **BE-06.** Tudo o que é HTTP público fica em `/api/v1`, inclusive login, saída e o webhook das transportadoras. Os caminhos antigos não respondem. No Caddy, só `/api/v1/webhooks` dispensa o segredo do Worker. Isso atualiza o caminho citado no ADR 006, não a decisão dele.
- **BE-07.** O contrato fica em `docs/api/openapi.json`, gerado do código pelo springdoc. `OpenApiTest` falha se os dois divergirem. A página do Swagger só liga no perfil `dev`.
- **BE-08.** As listagens respondem `{itens, proximo}`: 50 itens por padrão, 200 no máximo, e `proximo` volta em `cursor`. O corte é feito no banco, pela chave da ordem, e a separação por cliente entra no `WHERE`. A linha do tempo mantém o formato, ganha `proximo` e volta no tempo.
- **BE-09.** A migração V9 cria os índices que faltavam. As exceções, com motivo, estão em `docs/arquitetura/padroes.json`.

**Eventos (BE-12).** O registro do Spring Modulith é a outbox: o evento é gravado na transação do dado. Não há tabela de inbox à parte, porque cada consumidor já grava, na transação do efeito, uma chave que recusa a repetição:

| Consumidor | O que impede o efeito em dobro |
|---|---|
| `rastreamento.embarque-criado` | `situacao.embarque_id` é chave primária; `on conflict do nothing` |
| `notificacao.embarque-mudou` | `envio` é único por `evento_id`, canal e destino; `on conflict do nothing` |
| webhook e OCOREN | `fato_unico` por CT-e, código e minuto |

A entrega de e-mail e webhook ao cliente é ao menos uma vez: se o processo cair entre enviar e marcar, o aviso sai de novo com o mesmo `X-Ariel-Envio`. Limite conhecido: se o evento for reentregue depois de o cliente cadastrar um destino novo, esse destino também recebe o aviso.

**Não se aplica.** BE-10, porque não há cache (ADR 005). BE-13 e BE-14, porque há um serviço e um banco: cada operação cabe numa transação local, e sem PostgreSQL a API para em vez de responder dado velho.

**Consequências.** (+) O contrato é conferido a cada PR. (+) Nenhuma listagem some com registro antigo. (−) Quebra para quem consome a API: Horatio, Pórcia e transportadoras. (−) Mais uma dependência no jar, desligada em produção.

**Rever quando** houver um segundo serviço, um consumidor de evento sem chave natural ou uma quebra que peça `/api/v2`.
