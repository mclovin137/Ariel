-- As classes dos eventos e de quem os escuta mudaram de pacote. Um evento que ficou pendente na versão anterior
-- só é entregue se o registro apontar para os nomes novos.
update eventos.event_publication
   set event_type = 'br.ariel.contratacao.dominio.EmbarqueCriado', listener_id = 'rastreamento.embarque-criado'
 where listener_id = 'br.ariel.rastreamento.Rastreamento.aoContratar(br.ariel.contratacao.EmbarqueCriado)';

update eventos.event_publication
   set event_type = 'br.ariel.rastreamento.dominio.EmbarqueMudouDeEstado', listener_id = 'notificacao.embarque-mudou'
 where listener_id = 'br.ariel.notificacao.Notificacao.aoMudar(br.ariel.rastreamento.EmbarqueMudouDeEstado)';
