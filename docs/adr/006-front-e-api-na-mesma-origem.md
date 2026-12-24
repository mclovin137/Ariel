# ADR 006: o Worker repassa a API e prova a origem

Status: aceita em 24/12/2026.

**Contexto.** O front fica em `workers.dev` e a API em um subdomínio gratuito. O login usa cookie.

**Decisão.** O navegador fala só com o Worker, que repassa `/api`. O Caddy só aceita `/api` com o segredo compartilhado no cabeçalho `X-Ariel-Origem`; `/webhooks` é aberto e confere a assinatura de cada transportadora. O endereço real de quem acessa vai em `X-Ariel-Ip` e alimenta o limite de tentativas de login.

**Consequências.** Sem CORS e sem cookie de terceiros. Trocar o segredo exige atualizar o Caddy e o Worker juntos.
