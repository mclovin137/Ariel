import { DatePipe } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { API } from '../api';
import { Embarque } from '../modelos';
import { Reais } from '../reais';
import { mensagemDeErro } from '../sessao';

@Component({
  imports: [RouterLink, DatePipe, Reais],
  template: `
    <h1>Embarques</h1>
    @if (embarques.error(); as erro) {
      <p class="aviso-erro" role="alert">{{ mensagem(erro) }}</p>
    } @else if (embarques.value().length) {
      <div class="tabela-wrap">
        <table class="tabela">
          <thead><tr><th>Embarque</th><th>Contratado em</th><th>Previsão</th><th class="numero">Total</th></tr></thead>
          <tbody>
            @for (e of embarques.value(); track e.id) {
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
    } @else if (!embarques.isLoading()) {
      <p>Nenhum embarque ainda. <a routerLink="/">Cote um frete</a> para começar.</p>
    }
  `,
})
export default class Embarques {
  protected readonly embarques = httpResource<Embarque[]>(() => `${API}/embarques`, { defaultValue: [] });
  protected readonly mensagem = mensagemDeErro;
}
