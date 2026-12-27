import { HttpClient } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormField, form, maxLength, min, required } from '@angular/forms/signals';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { API } from '../api';
import { EscolhaCliente } from '../escolha-cliente';
import { Cotacao, Embarque, Opcao, UFS } from '../modelos';
import { Reais, centavos } from '../reais';
import { mensagemDeErro } from '../sessao';

@Component({
  imports: [FormField, Reais, EscolhaCliente],
  template: `
    <h1>Cotar frete</h1>
    <form class="cartao" (submit)="cotar($event)">
      <div class="campos">
        <ar-escolha-cliente [(clienteId)]="clienteId" />
        <div class="campo">
          <label class="campo__rotulo" for="origem">Origem</label>
          <select id="origem" class="campo__entrada" [formField]="carga.ufOrigem">
            @for (uf of ufs; track uf) { <option [value]="uf">{{ uf }}</option> }
          </select>
        </div>
        <div class="campo">
          <label class="campo__rotulo" for="destino">Destino</label>
          <select id="destino" class="campo__entrada" [formField]="carga.ufDestino">
            @for (uf of ufs; track uf) { <option [value]="uf">{{ uf }}</option> }
          </select>
        </div>
        <div class="campo">
          <label class="campo__rotulo" for="peso">Peso (kg)</label>
          <input id="peso" class="campo__entrada" type="number" step="1" [formField]="carga.pesoKg" />
        </div>
        <div class="campo">
          <label class="campo__rotulo" for="cubagem">Cubagem (m³)</label>
          <input id="cubagem" class="campo__entrada" type="number" step="0.001" [formField]="carga.cubagemM3" />
        </div>
        <div class="campo">
          <label class="campo__rotulo" for="valor">Valor da nota (R$)</label>
          <input id="valor" class="campo__entrada" type="number" step="0.01" [formField]="carga.valorNota" />
        </div>
      </div>
      <div class="btn-grupo">
        <button class="btn" type="submit" [disabled]="carga().invalid() || ocupado()">Cotar</button>
      </div>
      @if (erro()) { <p class="aviso-erro" role="alert">{{ erro() }}</p> }
    </form>

    @if (cotacao(); as c) {
      @if (c.semResposta.length) {
        <p class="status status--aviso">Sem resposta a tempo: {{ c.semResposta.join(', ') }}</p>
      }
      @if (c.opcoes.length) {
        <div class="tabela-wrap">
          <table class="tabela">
            <caption>Transportadoras</caption>
            <thead><tr><th>Transportadora</th><th class="numero">Total</th><th class="numero">Prazo</th><th class="numero">No prazo</th><th class="numero">Nota</th><th></th></tr></thead>
            <tbody>
              @for (o of c.opcoes; track o.transportadoraId; let primeira = $first) {
                <tr>
                  <td>{{ o.transportadora }} @if (primeira) { <span class="cartao__selo">Recomendada</span> }
                    <details><summary>Ver a conta</summary>
                      @for (i of o.itens; track i.nome) { <div>{{ i.nome }}: {{ i.centavos | reais }}</div> }
                    </details>
                  </td>
                  <td class="numero">{{ o.totalCentavos | reais }}</td>
                  <td class="numero">{{ o.prazoDiasUteis }} dias úteis</td>
                  <td class="numero">{{ o.desempenhoBp === null ? 'sem histórico' : o.desempenhoBp / 100 + '%' }}</td>
                  <td class="numero">{{ (o.nota / 100).toFixed(1) }}</td>
                  <td><button class="btn btn--secundario btn--pequeno" type="button" (click)="escolher(o, primeira)">Escolher</button></td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      } @else {
        <p>Nenhuma transportadora atende esta rota hoje.</p>
      }
    }

    @if (escolhida(); as e) {
      <form class="cartao" (submit)="contratar($event)">
        <h2>Contratar {{ e.opcao.transportadora }}</h2>
        <div class="campos">
          <div class="campo">
            <label class="campo__rotulo" for="emissor">CNPJ do emissor da nota</label>
            <input id="emissor" class="campo__entrada" [formField]="nota.cnpjEmissor" />
          </div>
          <div class="campo">
            <label class="campo__rotulo" for="serie">Série</label>
            <input id="serie" class="campo__entrada" type="number" [formField]="nota.serie" />
          </div>
          <div class="campo">
            <label class="campo__rotulo" for="numero">Número da nota</label>
            <input id="numero" class="campo__entrada" type="number" [formField]="nota.numero" />
          </div>
        </div>
        @if (!e.recomendada) {
          <div class="campo">
            <label class="campo__rotulo" for="motivo">Por que não a recomendada?</label>
            <textarea id="motivo" class="campo__entrada" [formField]="nota.justificativa"></textarea>
          </div>
        }
        <div class="btn-grupo">
          <button class="btn" type="submit" [disabled]="nota().invalid() || ocupado()">Contratar por {{ e.opcao.totalCentavos | reais }}</button>
        </div>
        @if (erroContratacao()) { <p class="aviso-erro" role="alert">{{ erroContratacao() }}</p> }
      </form>
    }
  `,
})
export default class Cotar {
  private readonly http = inject(HttpClient);
  private readonly roteador = inject(Router);
  protected readonly ufs = UFS;
  protected readonly clienteId = signal<number | null>(null);
  protected readonly carga = form(
    signal({ ufOrigem: 'GO', ufDestino: 'SP', pesoKg: 380, cubagemM3: 0.8, valorNota: 45000 }),
    (c) => {
      required(c.pesoKg);
      min(c.pesoKg, 1);
      min(c.cubagemM3, 0);
      min(c.valorNota, 0);
    },
  );
  protected readonly nota = form(signal({ cnpjEmissor: '', serie: 1, numero: 1, justificativa: '' }), (n) => {
    required(n.cnpjEmissor);
    maxLength(n.cnpjEmissor, 14);
    maxLength(n.justificativa, 500);
    min(n.numero, 1);
  });
  protected readonly cotacao = signal<Cotacao | null>(null);
  protected readonly escolhida = signal<{ opcao: Opcao; recomendada: boolean } | null>(null);
  protected readonly erro = signal('');
  protected readonly erroContratacao = signal('');
  protected readonly ocupado = signal(false);

  protected async cotar(evento: Event): Promise<void> {
    evento.preventDefault();
    this.escolhida.set(null);
    this.cotacao.set(null);
    const c = this.carga().value();
    await this.executar(this.erro, async () => {
      this.cotacao.set(await firstValueFrom(this.http.post<Cotacao>(`${API}/cotacoes`, {
        clienteId: this.clienteId(), ufOrigem: c.ufOrigem, ufDestino: c.ufDestino, pesoKg: Math.ceil(c.pesoKg),
        cubagemDm3: Math.ceil(c.cubagemM3 * 1000 - 1e-6), valorNotaCentavos: centavos(c.valorNota),
      })));
    });
  }

  protected escolher(opcao: Opcao, recomendada: boolean): void {
    this.erroContratacao.set('');
    this.escolhida.set({ opcao, recomendada });
  }

  protected async contratar(evento: Event): Promise<void> {
    evento.preventDefault();
    const n = this.nota().value();
    await this.executar(this.erroContratacao, async () => {
      const embarque = await firstValueFrom(this.http.post<Embarque>(`${API}/embarques`, {
        cotacaoId: this.cotacao()!.id, transportadoraId: this.escolhida()!.opcao.transportadoraId,
        justificativa: n.justificativa || null,
        notas: [{ cnpjEmissor: n.cnpjEmissor.trim().toUpperCase(), serie: n.serie, numero: n.numero }],
      }));
      await this.roteador.navigate(['/embarques', embarque.id]);
    });
  }

  private async executar(destino: { set(valor: string): void }, acao: () => Promise<void>): Promise<void> {
    this.ocupado.set(true);
    destino.set('');
    try {
      await acao();
    } catch (e) {
      destino.set(mensagemDeErro(e));
    } finally {
      this.ocupado.set(false);
    }
  }
}
