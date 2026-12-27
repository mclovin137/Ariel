import { HttpErrorResponse } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { API } from './api';
import { Sessao, mensagemDeErro } from './sessao';

describe('Sessao', () => {
  it('sem login não tem usuário nem erro', async () => {
    TestBed.configureTestingModule({ providers: [provideHttpClientTesting()] });
    const espera = TestBed.inject(Sessao).carregar();
    TestBed.inject(HttpTestingController).expectOne(`${API}/eu`).flush(null, { status: 401, statusText: '' });
    expect(await espera).toBeNull();
  });

  it('mostra a mensagem do servidor quando existe', () => {
    expect(mensagemDeErro(new HttpErrorResponse({ status: 400, error: { detail: 'falta uma faixa' } }))).toBe('falta uma faixa');
    expect(mensagemDeErro(new HttpErrorResponse({ status: 0 }))).toContain('Sem conexão');
    expect(mensagemDeErro(new Error('x'))).toContain('Tente de novo');
  });
});
