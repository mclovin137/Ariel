import { DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { API } from '../api';
import { Lista } from '../lista';
import { Embarque } from '../modelos';
import { Reais } from '../reais';
import { mensagemDeErro } from '../sessao';

@Component({
  imports: [RouterLink, DatePipe, Reais],
  template: `
    <h1>Embarques</h1>
    @if (embarques.erro(); as erro) {
      <p class="aviso-erro" role="alert">{{ mensagem(erro) }}</p>
    }
    @if (embarques.itens().length) {
      <div class="tabela-wrap">
        <table class="tabela">
          <thead><tr><th>Embarque</th><th>Contratado em</th><th>Previsão</th><th class="numero">Total</th></tr></thead>
          <tbody>
            @for (e of embarques.itens(); track e.id) {
              <tr>
                <td><a [routerLink]="['/embarques', e.id]">Embarque {{ e.id }}</a></td>
                <td>{{ e.criadoEm | date: 'dd/MM/yyyy HH:mm' }}</td>
                <td>{{ e.previsao | date: 'dd/MM/yyyy' }}</td>
                <td class="numero">{{ e.totalCentavos | reais }}</td>
              </tr>
            }
          </tbody>
        </table>
      </div>
      @if (embarques.proximo()) {
        <button class="btn btn--secundario" type="button" [disabled]="embarques.ocupada()" (click)="embarques.carregarMais()">Carregar mais</button>
      }
    } @else if (!embarques.ocupada() && !embarques.erro()) {
      <p>Nenhum embarque ainda. <a routerLink="/">Cote um frete</a> para começar.</p>
    }
  `,
})
export default class Embarques {
  protected readonly embarques = new Lista<Embarque>(inject(HttpClient), `${API}/embarques`);
  protected readonly mensagem = mensagemDeErro;

  constructor() {
    void this.embarques.recarregar();
  }
}
