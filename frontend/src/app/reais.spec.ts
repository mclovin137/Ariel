import { Reais, centavos } from './reais';

describe('valores em reais', () => {
  it('mostra centavos no formato brasileiro', () => {
    expect(new Reais().transform(9405).replace(/\s/g, ' ')).toBe('R$ 94,05');
  });

  it('converte sem erro de ponto flutuante', () => {
    expect([centavos(0.29), centavos(1.15), centavos(45000.1)]).toEqual([29, 115, 4500010]);
  });
});
