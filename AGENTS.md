# AGENTS.md

Regras deste projeto: [docs/rules.md](docs/rules.md). Instruções globais: `~/.agents/AGENTS.md` (Puck).

- **Prioridades: segurança > desempenho > qualidade de código > tempo de desenvolvimento.**
- Output em pt-BR; esforço máximo medium (Neo em high).
- Níveis leve/normal/crítica conforme `~/.agents/rules.md`; validação mecânica pela CI (`.github/workflows/ci.yml`).
- Back-end: siga [docs/padrao-backend.md](docs/padrao-backend.md) antes de criar rota, DAO, listagem, evento ou migração.
- Preservar alterações existentes; não declarar teste, revisão, CI ou merge sem evidência; merge e release só com autorização.
