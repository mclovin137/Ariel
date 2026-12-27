import { HttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Lista } from './lista';

describe('Lista', () => {
  const preparar = () => {
    TestBed.configureTestingModule({ providers: [provideHttpClientTesting()] });
    return { lista: new Lista<number>(TestBed.inject(HttpClient), '/x'), servidor: TestBed.inject(HttpTestingController) };
  };

  it('acrescenta a página seguinte ao que já veio', async () => {
    const { lista, servidor } = preparar();
    const primeira = lista.recarregar();
    servidor.expectOne('/x').flush({ itens: [1, 2], proximo: '2' });
    await primeira;
    const segunda = lista.carregarMais();
    servidor.expectOne('/x?cursor=2').flush({ itens: [3], proximo: null });
    await segunda;
    expect(lista.itens()).toEqual([1, 2, 3]);
    expect(lista.proximo()).toBeNull();
    expect(lista.ocupada()).toBe(false);
  });

  it('percorre todas as páginas quando precisa de tudo', async () => {
    const { lista, servidor } = preparar();
    const tudo = lista.carregarTudo();
    servidor.expectOne('/x?limite=200').flush({ itens: [1], proximo: '1' });
    await new Promise((r) => setTimeout(r));
    servidor.expectOne('/x?cursor=1&limite=200').flush({ itens: [2], proximo: null });
    await tudo;
    expect(lista.itens()).toEqual([1, 2]);
  });

  it('ignora a resposta atrasada e mostra o erro da atual', async () => {
    const { lista, servidor } = preparar();
    const velha = lista.recarregar();
    const nova = lista.recarregar();
    const [a, b] = servidor.match('/x');
    b.flush(null, { status: 500, statusText: '' });
    a.flush({ itens: [9], proximo: null });
    await Promise.all([velha, nova]);
    expect(lista.itens()).toEqual([]);
    expect(lista.erro()).not.toBeNull();
  });
});
