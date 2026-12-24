import { Pipe, PipeTransform } from '@angular/core';

const FORMATO = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

/** Centavos inteiros para R$. */
@Pipe({ name: 'reais' })
export class Reais implements PipeTransform {
  transform(centavos: number): string {
    return FORMATO.format(centavos / 100);
  }
}

/** Reais digitados para centavos inteiros, sem erro de ponto flutuante. */
export function centavos(reais: number): number {
  return Math.round(reais * 100);
}
