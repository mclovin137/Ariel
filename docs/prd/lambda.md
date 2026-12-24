# PRD: notificador em Lambda local

**Problema.** Estudar o mesmo envio de avisos como função disparada por fila, sem custo.

**Escopo**
1. Uma terceira versão da interface `Fila`, que publica em SQS.
2. Função Java 21 que entrega o aviso e devolve só as mensagens que falharam.
3. Modelo SAM executado no LocalStack.

**Aceite.** Um lote de 10 mensagens com uma falha reprocessa só essa. Depois de 5 falhas, ela vai para a fila de mortas. O estado final de cada aviso aparece no Ariel.

**Decisão em aberto.** A função precisa informar o resultado ao Ariel, por fila de retorno ou por chamada à API.

**Fora do escopo.** Publicar na AWS.
