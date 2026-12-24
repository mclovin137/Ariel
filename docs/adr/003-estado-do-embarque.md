# ADR 003: estado do embarque por precedência

Status: proposta; o dono precisa confirmar a tabela de códigos e a ordem dos estados finais.

**Contexto.** Webhook e OCOREN chegam fora de ordem e repetidos. Qualquer ordem precisa dar o mesmo estado final.

**Decisão.** Os estados têm uma ordem fixa e prevalece o maior já informado. Entre os finais, a ordem é `CANCELADO`, `DEVOLVIDO`, `ENTREGUE`. Atraso e avaria só marcam o embarque. Código desconhecido marca o embarque para revisão. A data é truncada no minuto.

**Códigos.** Seguem a tabela do Laboratório 3 do caderno: 00 coletado, 01 em trânsito, 02 atraso, 03 avaria, 04 saiu para entrega, 05 entregue. O 06 (devolvido) foi acrescentado aqui. Um comentário do parser no caderno diz “01 entregue” e contradiz essa tabela.

**Consequências.** Dois fatos finais diferentes não geram erro: vale o de maior precedência. Não há correção manual: o operador vê o fato na lista de revisão ou na linha do tempo.
