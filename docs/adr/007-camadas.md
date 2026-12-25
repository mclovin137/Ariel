# ADR 007: cada módulo em camadas

Status: proposta em 25/12/2026. Segue a correção que o dono pediu ao notar que o código não usava os playbooks do Puck; os detalhes aguardam o aceite dele.

**Contexto.** Cada módulo tinha todas as classes no mesmo pacote. Uma classe com o nome do módulo reunia todos os casos de uso, os controllers devolviam o domínio direto e `Cadastros` misturava regra e SQL. A seção A do playbook de backend proíbe isso, e nenhuma decisão explicava o desvio.

**Decisão.** O ADR 001 continua valendo: os módulos são os mesmos. Dentro de cada um, a estrutura é a do playbook:

```
br.ariel.<módulo>.<função>
REST ou rotina → Actor → { Service, Builder, DAO, integração }
```

- Cada caso de uso é um actor. A transação pertence a ele, e um actor pode chamar outro.
- `rotina` é a entrada pelo relógio, por evento, pela fila ou pelo login do Spring Security, com as mesmas restrições de `rest`. `integracao` fala com o que não é o banco: transportadoras, RabbitMQ, e-mail, mapa, certificado e a sessão do Spring Security. O playbook não cobre as duas.
- Outro módulo só enxerga os pacotes marcados com `@NamedInterface`: `actor` e `dominio` e, no `acesso`, também `integracao`, por causa de `Identidade`. O Spring Modulith recusa o resto.
- Interface recebe o prefixo `I` e só existe com duas implementações ou mais: `IFonteDeOfertas`, `IFila` e `ICarteiro`.
- `FilaBanco` fica em `rotina`, embora implemente `IFila`: sem broker, ela também é quem consome.
- Toda entrada e toda resposta da API é um DTO. O JSON não mudou.
- Toda listagem tem limite. Clientes e transportadoras passaram a ter um, de 1.000. A linha do tempo mostra os 500 fatos mais recentes. As preferências são limitadas a 20 na gravação, e as tabelas vigentes, à rota e ao dia.
- Quem escuta evento tem `id` fixo. Assim, mudar a classe de lugar não deixa evento pendente sem destino. A migração V8 corrige os registros da versão anterior.

**Regras verificadas pelo CI** (`docs/arquitetura/restricoes.json`):

| Regra | Função | Não importa |
|---|---|---|
| RA-004 | `rest` | dao, service, builder, integracao, rotina |
| RA-005 | `rotina` | dao, service, builder, rest |
| RA-006 | `actor` | rest, rotina |
| RA-007 | `service` | rest, rotina, actor, builder, dao, dto, integracao |
| RA-008 | `builder` | rest, rotina, actor, service, dao, integracao |
| RA-009 | `dao` | rest, rotina, actor, service, builder, dto, integracao |
| RA-010 | `dominio` | todas |
| RA-011 | `integracao` | rest, rotina, service, builder, dao |
| RA-012 | `dto` | todas, menos dominio (só enum) |

`integracao` pode chamar actor porque as tabelas próprias são uma fonte de preço e pertencem a outro módulo. `scripts/ci/architecture-review.sh` também confere que só `dao` fala SQL, que o domínio não conhece framework e que `service` não conhece HTTP, banco nem fila.

Ele também recusa classe fora dessas funções, nome completo no lugar de `import`, domínio em `rest` ou `dto` que não seja enum, e `rest` que chame um actor feito para outros actors, como `LocalizarEmbarqueActor`, que não filtra por cliente.

**Consequências.** (+) As regras de contratação e de publicação se leem sem banco. (+) Mudar o domínio não muda a API sem querer. (−) Mais arquivos e mais classes públicas dentro do módulo.

**Rever quando** o playbook ganhar uma regra para rotinas e integrações.
