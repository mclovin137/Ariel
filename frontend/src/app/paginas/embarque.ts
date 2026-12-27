import { DatePipe } from '@angular/common';
import { HttpClient, httpResource } from '@angular/common/http';
import { Component, inject, linkedSignal, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { API } from '../api';
import { Embarque as Dados, LinhaDoTempo, texto } from '../modelos';
import { Reais } from '../reais';
import { mensagemDeErro } from '../sessao';

@Component({
  imports: [DatePipe, Reais, RouterLink],
  template: `
    @if (embarque.error()) {
      <h1>Embarque não encontrado</h1>
      <p><a routerLink="/embarques">Ver os embarques</a></p>
    } @else if (embarque.hasValue()) {
      @let e = embarque.value();
      <h1>Embarque {{ e.id }}</h1>
      <section class="cartao">
        @if (linha.hasValue()) {
          @let s = linha.value().situacao;
          <p class="cartao__metrica">{{ texto(s.estado) }}</p>
          @if (s.atraso) { <span class="status status--aviso">Com atraso</span> }
          @if (s.avaria) { <span class="status status--erro">Com avaria</span> }
        }
        <p class="cartao__texto">{{ e.totalCentavos | reais }} · previsão {{ e.previsao | date: 'dd/MM/yyyy' }}</p>
        @if (e.justificativa) { <p class="cartao__texto">Motivo da escolha: {{ e.justificativa }}</p> }
        <p class="cartao__texto" style="overflow-wrap: anywhere">CT-e simulado, sem valor fiscal: {{ e.chaveCte }}</p>
        <div class="btn-grupo">
          <a class="btn btn--secundario btn--pequeno" [href]="api + '/embarques/' + e.id + '/cte.xml'" download>Baixar XML</a>
          <button class="btn btn--fantasma btn--pequeno" type="button" (click)="linha.reload()">Atualizar</button>
        </div>
      </section>
      <section class="cartao">
        <h2>Linha do tempo</h2>
        @if (proximo()) {
          <button class="btn btn--secundario btn--pequeno" type="button" (click)="verAnteriores()">Ver anteriores</button>
        }
        @if (erro()) { <p class="aviso-erro" role="alert">{{ erro() }}</p> }
        @if (ocorrencias().length) {
          <ol class="linha-tempo">
            @for (o of ocorrencias(); track $index) {
              <li>
                <strong>{{ texto(o.fato) }}</strong> {{ o.descricao }}<br />
                <small>{{ o.em | date: 'dd/MM/yyyy HH:mm' }} · {{ o.canal }}
                  @if (o.foraDeOrdem) { · recebido fora de ordem }</small>
              </li>
            }
          </ol>
        } @else {
          <p>A transportadora ainda não informou nada.</p>
        }
      </section>
    }
  `,
})
export default class Embarque {
  private readonly id = inject(ActivatedRoute).snapshot.paramMap.get('id');
  protected readonly embarque = httpResource<Dados>(() => `${API}/embarques/${this.id}`);
  protected readonly linha = httpResource<LinhaDoTempo>(() => `${API}/embarques/${this.id}/linha-do-tempo`);
  protected readonly ocorrencias = linkedSignal(() => (this.linha.hasValue() ? this.linha.value().ocorrencias : []));
  protected readonly proximo = linkedSignal(() => (this.linha.hasValue() ? this.linha.value().proximo : null));
  protected readonly erro = signal('');
  protected readonly api = API;
  protected readonly texto = texto;
  private readonly http = inject(HttpClient);

  protected async verAnteriores(): Promise<void> {
    const cursor = this.proximo();
    if (!cursor) return;
    this.erro.set('');
    this.proximo.set(null); // esconde o botão enquanto lê, para não pedir a mesma página duas vezes
    try {
      const pagina = await firstValueFrom(
        this.http.get<LinhaDoTempo>(`${API}/embarques/${this.id}/linha-do-tempo`, { params: { cursor } }),
      );
      this.ocorrencias.update((vistas) => [...pagina.ocorrencias, ...vistas]);
      this.proximo.set(pagina.proximo);
    } catch (e) {
      this.proximo.set(cursor);
      this.erro.set(mensagemDeErro(e));
    }
  }
}
