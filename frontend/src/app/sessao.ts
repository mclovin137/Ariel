import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Service, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { API } from './api';
import { Usuario } from './modelos';

@Service()
export class Sessao {
  private readonly http = inject(HttpClient);
  readonly usuario = signal<Usuario | null>(null);

  async carregar(): Promise<Usuario | null> {
    if (!this.usuario()) {
      try {
        this.usuario.set(await firstValueFrom(this.http.get<Usuario>(`${API}/eu`)));
      } catch (erro) {
        if (!(erro instanceof HttpErrorResponse && erro.status === 401)) throw erro;
      }
    }
    return this.usuario();
  }

  async entrar(email: string, senha: string): Promise<void> {
    await this.renovarCsrf();
    await firstValueFrom(this.http.post(`${API}/login`, new HttpParams({ fromObject: { username: email, password: senha } })));
    await this.renovarCsrf(); // o servidor troca o token ao autenticar
    await this.carregar();
  }

  async sair(): Promise<void> {
    await firstValueFrom(this.http.post(`${API}/logout`, null));
    this.usuario.set(null);
  }

  private renovarCsrf(): Promise<unknown> {
    return firstValueFrom(this.http.get(`${API}/csrf`));
  }
}

/** Mensagem do servidor quando existe; senão, um texto que diz o que fazer. */
export function mensagemDeErro(erro: unknown): string {
  if (erro instanceof HttpErrorResponse) {
    if (erro.status === 0) return 'Sem conexão com o servidor. Confira a internet e tente de novo.';
    if (erro.error?.detail) return erro.error.detail;
    if (erro.status === 401) return 'Sua sessão terminou. Entre de novo.';
  }
  return 'Não foi possível concluir. Tente de novo em instantes.';
}
