# Changelog

Uma entrada por versão, escrita no PR de promoção `dev → main` pela skill `fechar-versao` e copiada para a mensagem da tag. Curto: o que mudou para quem usa, riscos e limites reais, migrações e recuperação, pendências. Sem lista de commits.

## Não lançado

- **Mudou:** toda a API passou para `/api/v1`, inclusive login, saída e o webhook das transportadoras (`/api/v1/webhooks/ocorrencias/{id}`). Os caminhos antigos não respondem mais.
- **Mudou:** clientes, transportadoras, tabelas, embarques, busca, avisos e ocorrências em revisão respondem `{itens, proximo}` em vez de uma lista, com 50 itens por padrão e 200 no máximo. A linha do tempo ganhou `proximo`. O contrato está em `docs/api/openapi.json`.
- **Riscos e limites:** transportadora que continuar no endereço antigo recebe 404 e a ocorrência se perde. Horatio e Pórcia precisam trocar o caminho junto com esta versão. O Caddy, a API e o front sobem juntos.
- **Migrações e recuperação:** a V9 só cria índices, mas trava a escrita em `envio` e `ocorrencia` enquanto os monta. Voltar a versão não exige desfazê-la.

<!-- Modelo de entrada (copiar acima de "Não lançado" ao fechar a versão):

## vMAJOR.MINOR.PATCH — AAAA-MM-DD · `<nome curto da versão>`

- **Mudou:** `<resultado observável para o usuário>`
- **Riscos e limites:** `<o que não foi coberto; superfícies de risco>`
- **Migrações e recuperação:** `<passos, rollback ou recuperação para frente; "nenhuma">`
- **Pendências:** `<itens que seguem no roadmap>`
-->
