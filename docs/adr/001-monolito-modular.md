# ADR 001: monólito modular com um esquema por módulo

Status: aceita em 24/12/2026.

**Contexto.** Uma pessoa mantém o projeto, há um só domínio e as transações são locais.

**Decisão.** Um processo Spring Boot com seis módulos (`tarifacao`, `contratacao`, `rastreamento`, `notificacao`, `roteirizacao`, `acesso`) e um esquema no PostgreSQL para cada um. Entre módulos circula só o id, sem chave estrangeira. Rastreamento e notificação reagem a eventos.

**Regras verificadas pelo CI** (`docs/arquitetura/restricoes.json`):

- RA-001: tarifação e roteirização não dependem de quem as usa.
- RA-002: a contratação não chama rastreamento nem notificação; ela publica eventos.
- RA-003: o rastreamento só conhece a contratação.

O `ModularidadeTest` do Spring Modulith cobre ciclos e classes internas.

**Consequências.** O banco não garante referências entre módulos; cada módulo valida os ids que recebe.

**Rever quando** um módulo precisar escalar sozinho.
