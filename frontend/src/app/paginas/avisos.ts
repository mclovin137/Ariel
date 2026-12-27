import { HttpClient, httpResource } from '@angular/common/http';
import { Component, inject, linkedSignal, signal } from '@angular/core';
import { FormField, form, required } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { API } from '../api';
import { EscolhaCliente } from '../escolha-cliente';
import { Lista } from '../lista';
import { Aviso, Preferencia, texto } from '../modelos';
import { Sessao, mensagemDeErro } from '../sessao';

@Component({
  imports: [FormField, EscolhaCliente],
  template: `
    <h1>Avisos</h1>
    <section class="cartao">
      <h2>Quando avisar</h2>
      <div class="campos"><ar-escolha-cliente [(clienteId)]="clienteId" /></div>
      @if (pronto()) {
        @for (p of preferencias(); track $index) {
          <div class="btn-grupo">
            <span>{{ texto(p.fato) }} → {{ texto(p.canal) }}: {{ p.destino }}</span>
            <button class="btn btn--perigo btn--pequeno" type="button" (click)="remover($index)">Remover</button>
          </div>
        } @empty { <p>Nenhum aviso configurado.</p> }
        <form class="campos" (submit)="adicionar($event)">
          <div class="campo">
            <label class="campo__rotulo" for="fato">Quando</label>
            <select id="fato" class="campo__entrada" [formField]="nova.fato">
              @for (f of fatos; track f) { <option [value]="f">{{ texto(f) }}</option> }
            </select>
          </div>
          <div class="campo">
            <label class="campo__rotulo" for="canal">Canal</label>
            <select id="canal" class="campo__entrada" [formField]="nova.canal">
              <option value="EMAIL">E-mail</option><option value="WEBHOOK">Webhook</option>
            </select>
          </div>
          <div class="campo">
            <label class="campo__rotulo" for="destinoAviso">Destino</label>
            <input id="destinoAviso" class="campo__entrada" placeholder="e-mail ou https://" [formField]="nova.destino" />
          </div>
          <button class="btn btn--secundario" type="submit" [disabled]="nova().invalid()">Adicionar</button>
        </form>
      }
      @if (erro()) { <p class="aviso-erro" role="alert">{{ erro() }}</p> }
    </section>
    <div class="tabela-wrap">
      <table class="tabela">
        <caption>Últimos avisos</caption>
        <thead><tr><th>Aviso</th><th>Destino</th><th>Situação</th></tr></thead>
        <tbody>
          @for (a of avisos.itens(); track $index) {
            <tr><td>{{ a.assunto }}</td><td>{{ a.destino }}</td><td>{{ texto(a.estado) }}</td></tr>
          } @empty { <tr><td colspan="3">Nenhum aviso ainda.</td></tr> }
        </tbody>
      </table>
    </div>
    @if (avisos.erro(); as e) { <p class="aviso-erro" role="alert">{{ mensagem(e) }}</p> }
    @if (avisos.proximo()) {
      <button class="btn btn--secundario" type="button" [disabled]="avisos.ocupada()" (click)="avisos.carregarMais()">Carregar mais</button>
    }
  `,
})
export default class Avisos {
  private readonly http = inject(HttpClient);
  private readonly operador = inject(Sessao).usuario()?.papel === 'OPERADOR';
  protected readonly fatos = ['COLETADO', 'EM_TRANSITO', 'ATRASO', 'AVARIA', 'SAIU_PARA_ENTREGA', 'ENTREGUE', 'DEVOLVIDO'];
  protected readonly texto = texto;
  protected readonly clienteId = signal<number | null>(null);
  protected readonly pronto = () => !this.operador || this.clienteId() !== null;
  private readonly salvas = httpResource<Preferencia[]>(() => (this.pronto() ? this.endereco() : undefined), { defaultValue: [] });
  protected readonly preferencias = linkedSignal(() => this.salvas.value());
  protected readonly avisos = new Lista<Aviso>(this.http, `${API}/avisos`);
  protected readonly mensagem = mensagemDeErro;
  protected readonly nova = form(signal({ fato: 'ENTREGUE', canal: 'EMAIL', destino: '' }), (n) => required(n.destino));
  protected readonly erro = signal('');

  constructor() {
    void this.avisos.recarregar();
  }

  protected async adicionar(evento: Event): Promise<void> {
    evento.preventDefault();
    if (await this.salvar([...this.preferencias(), this.nova().value()])) this.nova.destino().value.set('');
  }

  protected remover(indice: number): Promise<boolean> {
    return this.salvar(this.preferencias().filter((_, i) => i !== indice));
  }

  private async salvar(novas: Preferencia[]): Promise<boolean> {
    this.erro.set('');
    try {
      await firstValueFrom(this.http.put(this.endereco(), novas));
      this.preferencias.set(novas);
      return true;
    } catch (e) {
      this.erro.set(mensagemDeErro(e));
      return false;
    }
  }

  private endereco(): string {
    return this.clienteId() === null ? `${API}/preferencias` : `${API}/preferencias?clienteId=${this.clienteId()}`;
  }
}
