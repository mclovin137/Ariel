# PRD: relatório semanal pela Íris

**Problema.** O operador quer um resumo da semana em texto: custo por rota, transportadoras com atraso e ocorrências em revisão.

**Escopo**
1. Consulta que calcula os números da semana no banco.
2. Texto gerado pela Íris a partir desses números.
3. Conferência automática: todo número do texto precisa existir na consulta; se não existir, o relatório sai só com a tabela.

**Aceite.** Em 20 semanas sintéticas, nenhum relatório traz número ausente da consulta. Com a Íris fora do ar, a tabela sai do mesmo jeito.

**Dados.** Só totais, sem CNPJ nem nome de cliente.

**Dependência.** A Íris publicada, com contrato e limite de uso conhecidos.
