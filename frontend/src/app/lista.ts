import { HttpClient, HttpParams } from '@angular/common/http';
import { signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export interface Pagina<T> { itens: T[]; proximo: string | null }

const MAXIMO = 200;

/** Listagem paginada: guarda o que já veio e busca o resto quando alguém pede. */
export class Lista<T> {
  readonly itens = signal<T[]>([]);
  readonly proximo = signal<string | null>(null);
  readonly ocupada = signal(false);
  readonly erro = signal<unknown>(null);
  private vez = 0;

  constructor(private readonly http: HttpClient, private readonly url: string) {}

  recarregar(): Promise<void> {
    return this.ler((parar) => this.pagina(null, parar));
  }

  carregarMais(): Promise<void> {
    return this.ler((parar) => this.pagina(this.proximo(), parar));
  }

  /** Para caixas de escolha, que precisam de todos os itens. */
  carregarTudo(): Promise<void> {
    return this.ler(async (parar) => {
      await this.pagina(null, parar, MAXIMO);
      while (!parar() && this.proximo()) await this.pagina(this.proximo(), parar, MAXIMO);
    });
  }

  /** Só o último pedido vale: a resposta atrasada de um anterior é descartada. */
  private async ler(passos: (parar: () => boolean) => Promise<void>): Promise<void> {
    const vez = ++this.vez;
    const parar = () => vez !== this.vez;
    this.ocupada.set(true);
    this.erro.set(null);
    try {
      await passos(parar);
    } catch (e) {
      if (!parar()) this.erro.set(e);
    } finally {
      if (!parar()) this.ocupada.set(false);
    }
  }

  private async pagina(cursor: string | null, parar: () => boolean, limite?: number): Promise<void> {
    let params = new HttpParams();
    if (cursor) params = params.set('cursor', cursor);
    if (limite) params = params.set('limite', limite);
    const lida = await firstValueFrom(this.http.get<Pagina<T>>(this.url, { params }));
    if (parar()) return;
    this.itens.set(cursor ? [...this.itens(), ...lida.itens] : lida.itens);
    this.proximo.set(lida.proximo);
  }
}
