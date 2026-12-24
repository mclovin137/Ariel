import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Sessao } from './sessao';

@Component({
  selector: 'ar-raiz',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    @if (sessao.usuario(); as usuario) {
      <header class="barra">
        <strong>Ariel</strong>
        <nav aria-label="Principal">
          <a routerLink="/" routerLinkActive="ativo" [routerLinkActiveOptions]="{ exact: true }">Cotar</a>
          <a routerLink="/embarques" routerLinkActive="ativo">Embarques</a>
          <a routerLink="/avisos" routerLinkActive="ativo">Avisos</a>
          <a routerLink="/rotas" routerLinkActive="ativo">Rotas</a>
          @if (usuario.papel === 'OPERADOR') {
            <a routerLink="/tabelas" routerLinkActive="ativo">Tabelas</a>
          }
        </nav>
        <button class="btn btn--fantasma btn--pequeno" type="button" (click)="sair()">Sair</button>
      </header>
    }
    <main><router-outlet /></main>
  `,
})
export class Raiz {
  protected readonly sessao = inject(Sessao);
  private readonly roteador = inject(Router);

  protected async sair(): Promise<void> {
    await this.sessao.sair();
    await this.roteador.navigateByUrl('/entrar');
  }
}
