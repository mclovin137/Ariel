# ADR 005: sem cache de tabelas

Status: aceita em 24/12/2026, com medição em ambiente de desenvolvimento. O dono deve repetir no notebook.

**Medição.** k6 (`carga/cotacao.js`), 10 transportadoras por cotação, 1 minuto por taxa. Aplicação, PostgreSQL 16 e k6 dividiram 2 núcleos de um Xeon a 2,1 GHz.

| Cotações por segundo | p95 | Falhas |
|---|---|---|
| 100 | 7 ms | 0 |
| 250 | 6 ms | 0 |
| 500 | 20 ms | 0 em 30 mil |

A aplicação usou 376 MB de memória no fim.

**Decisão.** Não usar cache. O p95 está longe do limite de 300 ms, e um cache traria o risco de cotar com tabela vencida.

**Rever quando** o p95 passar de 300 ms na taxa de 500 por segundo.
