# ADR 004: a tabela de envios é a fila de saída

Status: aceita em 24/12/2026.

**Contexto.** Derrubar o RabbitMQ durante o envio não pode perder aviso. A hospedagem pode não comportar o broker.

**Decisão.** O módulo grava cada aviso em `notificacao.envio` e um despachante o passa para a fila a cada segundo. O aviso só sai da tabela de pendentes depois de entregue. A fila fica atrás da interface `Fila`, com duas versões: `ariel.fila=rabbit` e `ariel.fila=banco` (plano B, sem broker).

- Tentativas: cinco, com espera de 10, 40, 90 e 160 segundos. Depois disso o aviso fica como `FALHOU` e dispara alerta.
- O que fica na fila sem resposta por 5 minutos volta a sair.
- Eventos entre módulos interrompidos são marcados pelo monitor do Spring Modulith e reenviados.

**Consequências.** Uma queda no meio da entrega pode repetir um aviso. O webhook leva `X-Ariel-Envio` para o cliente descartar a repetição. A mesma fila não pode ser compartilhada por dois ambientes.

**Prova.** `QuedaDoBrokerTest` corta a conexão com um RabbitMQ real no meio de 30 avisos e confere que todos chegam.
