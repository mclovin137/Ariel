# PRD: integração com o Horatio

**Problema.** O Horatio responde “cadê minha carga?” e “quanto custa?” e precisa de dados vivos do Ariel, sempre do cliente autenticado.

**O que já existe.** Cotar, listar embarques e ver a linha do tempo, com separação por cliente.

**Escopo**
1. Acesso com a sessão do próprio usuário.
2. Busca de embarque pela chave do CT-e e pelo número da nota: `GET /api/v1/embarques/busca`, já disponível. Responde `{itens, proximo}`.
3. Contrato OpenAPI versionado: `docs/api/openapi.json`, já disponível.

**Aceite.** Com a sessão do cliente A, nenhum pedido devolve dado do cliente B. Encerrar a sessão corta o acesso no pedido seguinte.

**Decidido em 24/12/2026.** Os chamados ficam no Horatio, que guarda o id do embarque. O Ariel continua sendo só um TMS.

**Acesso.** O Horatio entra no Ariel com o login do próprio usuário e usa a sessão dele, então a separação por cliente é a mesma da tela. Sair do Horatio encerra a sessão. Isso substitui a credencial de serviço do escopo inicial.

**Fora do escopo.** Contratar embarque pelo chat.
