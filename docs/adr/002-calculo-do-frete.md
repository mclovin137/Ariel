# ADR 002: cálculo do frete em inteiros, com peso de corte

Status: aceita em 24/12/2026.

**Contexto.** Na tabela de exemplo, 99 kg custavam R$ 94,05 e 100 kg custavam R$ 78,00. Cotações antigas precisam ser refeitas centavo a centavo.

**Decisão.**

- Dinheiro em centavos e percentual em pontos-base. Estouro gera erro, nunca valor errado.
- O frete peso é o menor entre o valor na faixa da carga e o valor no início de cada faixa seguinte (peso de corte).
- Arredondamento: ad valorem e GRIS para baixo no centavo; peso cubado para cima no quilo; pedágio por fração de 100 kg do peso real, para cima.
- O que falta para o frete mínimo vira um item próprio, então a soma dos itens é sempre o total.
- O resultado leva a versão da tabela e a versão da regra.

- Uma cotação pode ser contratada por 7 dias. O prazo foi escolhido aqui e o dono pode mudar.

**Consequências.** Mudar qualquer regra exige uma nova `VERSAO_REGRA` e manter a anterior.
