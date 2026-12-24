# PRD: integração com o Horatio

**Problema.** O Horatio responde “cadê minha carga?” e “quanto custa?” e precisa de dados vivos do Ariel, sempre do cliente autenticado.

**O que já existe.** Cotar, listar embarques e ver a linha do tempo, com separação por cliente.

**Escopo**
1. Credencial de serviço por cliente, revogável e só para leitura e cotação.
2. Busca de embarque pela chave do CT-e e pela nota fiscal.
3. Contrato OpenAPI versionado.

**Aceite.** Com a credencial do cliente A, nenhum pedido devolve dado do cliente B. Revogar a credencial corta o acesso no pedido seguinte.

**Decisão em aberto.** O Horatio espera abrir chamados, e o Ariel não tem chamados.
- **No Horatio:** o Ariel continua sendo só um TMS. O chamado guarda o id do embarque. É a opção mais simples.
- **No Ariel:** faz sentido se o operador precisar tratar chamados na mesma tela dos embarques. Exige um módulo novo.

**Fora do escopo.** Contratar embarque pelo chat.
