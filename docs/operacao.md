# Operação

## Colocar no ar pela primeira vez

1. **VM:** crie a instância Arm gratuita da Oracle (2 OCPUs, 12 GB) com Docker e abra só as portas 22, 80 e 443.
2. **Endereço:** crie o subdomínio no DuckDNS e aponte para o IP da VM.
3. **Segredos da VM:** copie `infra/.env.example` para `~/ariel/infra/.env` e preencha. Cada segredo sai de `openssl rand -hex 32`.
4. **Cloudflare:** crie um token com permissão de editar Workers. Rode `cd frontend && npx wrangler secret put ARIEL_SEGREDO_FRONT` com o mesmo valor do `.env`.
5. **GitHub, em Settings > Secrets and variables > Actions:**
   - segredos: `VM_USUARIO_E_HOST`, `VM_CHAVE_SSH`, `VM_HOST_CONHECIDO` (saída de `ssh-keyscan`), `CLOUDFLARE_API_TOKEN`, `CLOUDFLARE_ACCOUNT_ID`;
   - variáveis: `API_ORIGEM`, `URL_FRONT` e, por último, `ARIEL_DEPLOY=ligado`.
6. **Publicar:** cada merge na `main` passa pela CI completa e sai sozinho. Se a versão nova não ficar saudável, a anterior volta.

   Em Settings > Environments, crie `producao` e restrinja à branch `main`.
7. **Rede da VM:** bloqueie a saída dos contêineres para redes internas e para `169.254.169.254`. O Ariel já recusa esses destinos nos webhooks, e o bloqueio cobre a troca de DNS entre a conferência e o envio.

## Transportadoras

Cada transportadora assina o corpo do webhook com HMAC-SHA256 e envia o resultado em hexadecimal no cabeçalho `X-Assinatura`. O segredo dela, com ao menos 32 bytes, fica em `infra/webhooks.env` como `ARIEL_WEBHOOK_SEGREDOS_<id>`.

```http
POST /api/v1/webhooks/ocorrencias/{id}
{"chaveCte": "44 posições", "codigo": 5, "dataHora": "2026-12-24T14:30:00", "descricao": "texto livre"}
```

Até a versão com `/api/v1`, o endereço era `/webhooks/ocorrencias/{id}`, que deixou de responder. Avise cada transportadora do endereço novo antes de publicar: quem não trocar recebe 404, e a ocorrência não fica guardada.

| Resposta | Significado |
|---|---|
| 202 | Recebida; se não puder ser aplicada, fica em `/api/v1/ocorrencias/revisao` |
| 200 | Repetida, sem efeito |
| 400 | Fora do formato, mas guardada para revisão |
| 401 | Assinatura errada; nada é guardado |

Códigos: 0 coletado, 1 em trânsito, 2 atraso, 3 avaria, 4 saiu para entrega, 5 entregue, 6 devolvido. Preços por API externa são ligados com `ARIEL_APISEXTERNAS_<id>=<url>`.

## Backup e alertas

- `infra/backup.sh <pasta>` guarda os 14 mais novos e copia para fora da VM com `rclone`, no destino de `ARIEL_BACKUP_DESTINO`. Agende uma vez por dia.
- `infra/restaurar.sh <arquivo> <banco novo>` restaura sem tocar no banco em uso.
- `infra/alertas.sh <pasta>` termina com erro se houver evento parado há mais de 5 minutos, aviso que falhou em todas as tentativas ou backup com mais de 24 horas. Agende a cada 5 minutos com um aviso em caso de falha.

## Mapa real

As rotas usam a malha didática até existir um extrato do OpenStreetMap. `scripts/baixar-osm.sh` baixa o arquivo e `ARIEL_MAPA_ARQUIVO` aponta para ele. A primeira subida prepara o grafo e consome bem mais memória; meça na VM antes de ligar.

## Voltar para antes da V8

A migração V8 troca os nomes gravados nos eventos entre módulos e roda uma vez só. Pare a versão antiga antes de subir a nova. Se precisar voltar, feche a entrada e espere esta consulta dar zero (a métrica `ariel.eventos.parados` só vê o que passou de cinco minutos):

```sql
select count(*) from eventos.event_publication where completion_date is null;
```

A versão antiga não entrega evento com nome novo, nem a nova entrega o que a antiga deixar pendente. Nada se perde do banco; ao subir de novo, rode à mão os dois `update` da V8. A volta automática de `infra/trocar-versao.sh` não espera nem faz isso: depois dela, confira a consulta.
