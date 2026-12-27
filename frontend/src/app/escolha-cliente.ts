import { httpResource } from '@angular/common/http';
import { Component, inject, model } from '@angular/core';
import { API } from './api';
import { Cliente } from './modelos';
import { Sessao } from './sessao';

/** Só aparece para o operador; o cliente sempre age em nome próprio. */
@Component({
  selector: 'ar-escolha-cliente',
  template: `
    @if (operador) {
      <div class="campo">
        <label class="campo__rotulo" for="cliente">Cliente</label>
        <select id="cliente" class="campo__entrada" (change)="escolher($event)">
          <option value="">Escolha</option>
          @for (c of clientes.value(); track c.id) {
            <option [value]="c.id" [selected]="c.id === clienteId()">{{ c.nome }}</option>
          }
        </select>
      </div>
    }
  `,
})
export class EscolhaCliente {
  readonly clienteId = model<number | null>(null);
  protected readonly operador = inject(Sessao).usuario()?.papel === 'OPERADOR';
  protected readonly clientes = httpResource<Cliente[]>(() => (this.operador ? `${API}/clientes` : undefined), {
    defaultValue: [],
  });

  protected escolher(evento: Event): void {
    const valor = (evento.target as HTMLSelectElement).value;
    this.clienteId.set(valor ? Number(valor) : null);
  }
}
