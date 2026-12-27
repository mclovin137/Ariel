import { HttpClient, httpResource } from '@angular/common/http';
import { Component, ElementRef, OnDestroy, effect, inject, signal, viewChild } from '@angular/core';
import { FormField, form } from '@angular/forms/signals';
import * as L from 'leaflet';
import { catchError, firstValueFrom, of } from 'rxjs';
import { API } from '../api';
import { Cidade, ResultadoBusca, Trecho, texto } from '../modelos';
import { Reais } from '../reais';

@Component({
  imports: [FormField, Reais],
  template: `
    <h1>Rotas</h1>
    <section class="cartao">
      <div class="campos">
        <div class="campo"><label class="campo__rotulo" for="de">Origem</label>
          <select id="de" class="campo__entrada" [formField]="busca.de">@for (c of cidades.value(); track c.sigla) { <option [value]="c.sigla">{{ c.nome }}</option> }</select></div>
        <div class="campo"><label class="campo__rotulo" for="para">Destino</label>
          <select id="para" class="campo__entrada" [formField]="busca.para">@for (c of cidades.value(); track c.sigla) { <option [value]="c.sigla">{{ c.nome }}</option> }</select></div>
        <div class="campo"><label class="campo__rotulo" for="criterio">Menor</label>
          <select id="criterio" class="campo__entrada" [formField]="busca.criterio">
            <option value="DISTANCIA">distância</option><option value="TEMPO">tempo</option><option value="PEDAGIO">pedágio</option>
          </select></div>
      </div>
      @if (rota.hasValue()) {
        @let r = rota.value();
        <p><strong>{{ nomes(r) }}</strong><br />
          {{ (r.metros / 1000).toFixed(0) }} km · {{ (r.segundos / 3600).toFixed(1).replace('.', ',') }} h ao volante · {{ r.pedagioCentavos | reais }} de pedágio por eixo</p>
      }
      <div #mapa class="mapa" role="img" aria-label="Mapa com a rota escolhida"></div>
      <p class="campo__ajuda">{{ real() ? 'Traçado pelas estradas do OpenStreetMap.' : 'Malha didática: distâncias aproximadas e pedágios ilustrativos.' }}</p>
    </section>
    <div class="tabela-wrap">
      <table class="tabela">
        <caption>Seis algoritmos no mesmo trajeto</caption>
        <thead><tr><th>Algoritmo</th><th>Caminho</th><th class="numero">Cidades visitadas</th><th class="numero">Tempo médio</th><th>Menor custo?</th></tr></thead>
        <tbody>
          @for (a of comparacao.value(); track a.algoritmo) {
            <tr><td>{{ texto(a.algoritmo) }}</td><td>{{ a.cidades.join(' → ') }}</td><td class="numero">{{ a.expandidas }}</td>
              <td class="numero">{{ a.microssegundos }} µs</td>
              <td><span class="status" [class.status--sucesso]="a.otimo" [class.status--aviso]="!a.otimo">{{ a.otimo ? 'Sim' : 'Não' }}</span></td></tr>
          }
        </tbody>
      </table>
    </div>
  `,
})
export default class Rotas implements OnDestroy {
  private readonly http = inject(HttpClient);
  private readonly elemento = viewChild.required<ElementRef<HTMLElement>>('mapa');
  private mapa?: L.Map;
  private camada?: L.LayerGroup;
  protected readonly texto = texto;
  protected readonly real = signal(false);
  protected readonly cidades = httpResource<Cidade[]>(() => `${API}/rotas/cidades`, { defaultValue: [] });
  protected readonly busca = form(signal({ de: 'GYN', para: 'SAO', criterio: 'DISTANCIA' }));
  protected readonly rota = httpResource<Trecho>(() => ({ url: `${API}/rotas`, params: this.busca().value() }));
  protected readonly comparacao = httpResource<ResultadoBusca[]>(
    () => ({ url: `${API}/rotas/comparacao`, params: this.busca().value() }), { defaultValue: [] });

  constructor() {
    effect(() => {
      const rota = this.rota.hasValue() ? this.rota.value() : undefined;
      if (rota) void this.desenhar(rota, this.busca().value());
    });
  }

  ngOnDestroy(): void {
    this.mapa?.remove();
  }

  protected nomes(rota: Trecho): string {
    return rota.cidades.map((c) => c.nome).join(' → ');
  }

  private async desenhar(rota: Trecho, busca: { de: string; para: string }): Promise<void> {
    if (!this.mapa) {
      this.mapa = L.map(this.elemento().nativeElement);
      L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', { attribution: '© OpenStreetMap', maxZoom: 18 }).addTo(this.mapa);
    }
    const real = await firstValueFrom(this.http
      .get<{ pontos: [number, number][] }>(`${API}/rotas/mapa`, { params: { de: busca.de, para: busca.para } })
      .pipe(catchError(() => of(null))));
    if (!this.mapa) return;
    this.real.set(real !== null);
    const linha = L.polyline(real?.pontos ?? rota.cidades.map((c): [number, number] => [c.latitude, c.longitude]), { weight: 5 });
    const pontos = rota.cidades.map((c) => L.circleMarker([c.latitude, c.longitude], { radius: 6 }).bindTooltip(c.nome));
    this.camada?.remove();
    this.camada = L.layerGroup([linha, ...pontos]).addTo(this.mapa);
    this.mapa.fitBounds(linha.getBounds().pad(0.2));
  }
}
