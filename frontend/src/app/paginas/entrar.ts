import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormField, form, required } from '@angular/forms/signals';
import { Router } from '@angular/router';
import { Sessao, mensagemDeErro } from '../sessao';

@Component({
  imports: [FormField],
  template: `
    <h1>Ariel</h1>
    <form class="cartao estreito" (submit)="entrar($event)">
      <div class="campo">
        <label class="campo__rotulo" for="email">E-mail</label>
        <input id="email" class="campo__entrada" type="email" autocomplete="username" [formField]="campos.email" />
      </div>
      <div class="campo">
        <label class="campo__rotulo" for="senha">Senha</label>
        <input id="senha" class="campo__entrada" type="password" autocomplete="current-password" [formField]="campos.senha" />
      </div>
      @if (erro()) { <p class="aviso-erro" role="alert">{{ erro() }}</p> }
      <button class="btn" type="submit" [disabled]="campos().invalid() || ocupado()">Entrar</button>
    </form>
  `,
})
export default class Entrar {
  private readonly sessao = inject(Sessao);
  private readonly roteador = inject(Router);
  protected readonly campos = form(signal({ email: '', senha: '' }), (c) => {
    required(c.email);
    required(c.senha);
  });
  protected readonly erro = signal('');
  protected readonly ocupado = signal(false);

  protected async entrar(evento: Event): Promise<void> {
    evento.preventDefault();
    this.ocupado.set(true);
    this.erro.set('');
    const { email, senha } = this.campos().value();
    try {
      await this.sessao.entrar(email, senha);
      await this.roteador.navigateByUrl('/');
    } catch (e) {
      const status = e instanceof HttpErrorResponse ? e.status : 0;
      this.erro.set(
        status === 401 ? 'E-mail ou senha incorretos.'
          : status === 429 ? 'Muitas tentativas. Espere um minuto e tente de novo.' : mensagemDeErro(e),
      );
    } finally {
      this.ocupado.set(false);
    }
  }
}
