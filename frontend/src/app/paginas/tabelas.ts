import { DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormField, form, maxLength, min, required } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { API } from '../api';
import { Lista } from '../lista';
import { ResumoTabela, Transportadora, UFS } from '../modelos';
import { centavos } from '../reais';
import { mensagemDeErro } from '../sessao';

@Component({
  imports: [FormField, DatePipe],
  template: `
    <h1>Tabelas de frete</h1>
    <form class="cartao" (submit)="criarTransportadora($event)">
      <h2>Nova transportadora</h2>
      <div class="campos">
        <div class="campo"><label class="campo__rotulo" for="cnpj">CNPJ, sem pontuação</label>
          <input id="cnpj" class="campo__entrada" [formField]="transportadora.cnpj" /></div>
        <div class="campo"><label class="campo__rotulo" for="nome">Nome</label>
          <input id="nome" class="campo__entrada" [formField]="transportadora.nome" /></div>
        <button class="btn btn--secundario" type="submit" [disabled]="transportadora().invalid()">Cadastrar</button>
      </div>
    </form>
    <form class="cartao" (submit)="criarTabela($event)">
      <h2>Nova tabela</h2>
      <div class="campos">
        <div class="campo"><label class="campo__rotulo" for="t">Transportadora</label>
          <select id="t" class="campo__entrada" [formField]="tabela.transportadoraId">
            <option value="">Escolha</option>
            @for (t of transportadoras.itens(); track t.id) { <option [value]="t.id">{{ t.nome }}</option> }
          </select></div>
        <div class="campo"><label class="campo__rotulo" for="o">Origem</label>
          <select id="o" class="campo__entrada" [formField]="tabela.ufOrigem">@for (uf of ufs; track uf) { <option [value]="uf">{{ uf }}</option> }</select></div>
        <div class="campo"><label class="campo__rotulo" for="d">Destino</label>
          <select id="d" class="campo__entrada" [formField]="tabela.ufDestino">@for (uf of ufs; track uf) { <option [value]="uf">{{ uf }}</option> }</select></div>
        <div class="campo"><label class="campo__rotulo" for="i">Vale a partir de</label>
          <input id="i" class="campo__entrada" type="date" [formField]="tabela.inicio" /></div>
        <div class="campo"><label class="campo__rotulo" for="m">Frete mínimo (R$)</label>
          <input id="m" class="campo__entrada" type="number" step="0.01" [formField]="tabela.minimo" /></div>
        <div class="campo"><label class="campo__rotulo" for="a">Ad valorem (%)</label>
          <input id="a" class="campo__entrada" type="number" step="0.01" [formField]="tabela.adValorem" /></div>
        <div class="campo"><label class="campo__rotulo" for="g">GRIS (%)</label>
          <input id="g" class="campo__entrada" type="number" step="0.01" [formField]="tabela.gris" /></div>
        <div class="campo"><label class="campo__rotulo" for="p">Pedágio por 100 kg (R$)</label>
          <input id="p" class="campo__entrada" type="number" step="0.01" [formField]="tabela.pedagio" /></div>
        <div class="campo"><label class="campo__rotulo" for="tde">TDE (R$)</label>
          <input id="tde" class="campo__entrada" type="number" step="0.01" [formField]="tabela.tde" /></div>
        <div class="campo"><label class="campo__rotulo" for="pr">Prazo (dias úteis)</label>
          <input id="pr" class="campo__entrada" type="number" [formField]="tabela.prazo" /></div>
      </div>
      <div class="campo"><label class="campo__rotulo" for="f">Faixas de peso em CSV</label>
        <textarea id="f" class="campo__entrada" rows="6" [formField]="tabela.faixas"></textarea>
        <p class="campo__ajuda">Valor em centavos por kg. Deixe o fim da última faixa vazio.</p></div>
      <div class="btn-grupo"><button class="btn" type="submit" [disabled]="tabela().invalid()">Salvar rascunho</button></div>
    </form>
    @if (erro()) { <p class="aviso-erro" role="alert">{{ erro() }}</p> }
    <div class="tabela-wrap">
      <table class="tabela">
        <thead><tr><th>Transportadora</th><th>Rota</th><th class="numero">Versão</th><th>Vigência</th><th></th></tr></thead>
        <tbody>
          @for (t of tabelas.itens(); track t.id) {
            <tr>
              <td>{{ t.transportadora }}</td><td>{{ t.ufOrigem }} → {{ t.ufDestino }}</td><td class="numero">{{ t.versao }}</td>
              <td>{{ t.inicio | date: 'dd/MM/yyyy' }} {{ t.fim ? 'até ' + ultimoDia(t.fim) : 'em diante' }}</td>
              <td class="btn-grupo">
                <a class="btn btn--fantasma btn--pequeno" [href]="api + '/tabelas/' + t.id + '/faixas.csv'" download="faixas.csv">CSV</a>
                @if (t.publicada) { <span class="status status--sucesso">Publicada</span> }
                @else { <button class="btn btn--secundario btn--pequeno" type="button" (click)="publicar(t.id)">Publicar</button> }
              </td>
            </tr>
          } @empty { <tr><td colspan="5">Nenhuma tabela cadastrada.</td></tr> }
        </tbody>
      </table>
    </div>
    @if (tabelas.erro(); as e) { <p class="aviso-erro" role="alert">{{ mensagem(e) }}</p> }
    @if (tabelas.proximo()) {
      <button class="btn btn--secundario" type="button" [disabled]="tabelas.ocupada()" (click)="tabelas.carregarMais()">Carregar mais</button>
    }
  `,
})
export default class Tabelas {
  private readonly http = inject(HttpClient);
  protected readonly api = API;
  protected readonly mensagem = mensagemDeErro;
  protected readonly ufs = UFS;
  protected readonly transportadoras = new Lista<Transportadora>(this.http, `${API}/transportadoras`);
  protected readonly tabelas = new Lista<ResumoTabela>(this.http, `${API}/tabelas`);
  protected readonly erro = signal('');
  protected readonly transportadora = form(signal({ cnpj: '', nome: '' }), (t) => {
    required(t.cnpj);
    maxLength(t.cnpj, 14);
    maxLength(t.nome, 60);
    required(t.nome);
  });
  protected readonly tabela = form(
    signal({
      transportadoraId: '', ufOrigem: 'GO', ufDestino: 'SP', inicio: new Date().toLocaleDateString('sv'), minimo: 90,
      adValorem: 0.3, gris: 0.15, pedagio: 4.5, tde: 0, prazo: 3,
      faixas: 'de_kg;ate_kg;valor_kg_centavos\n0;100;95\n100;500;78\n500;2000;62\n2000;;51',
    }),
    (t) => {
      required(t.transportadoraId);
      required(t.inicio);
      required(t.faixas);
      min(t.prazo, 1);
    },
  );

  constructor() {
    this.recarregar();
  }

  private recarregar(): void {
    void this.transportadoras.carregarTudo();
    void this.tabelas.recarregar();
  }

  /** A API guarda o fim exclusivo; a tela mostra o último dia que vale. */
  protected ultimoDia(fim: string): string {
    const dia = new Date(`${fim}T12:00:00`);
    dia.setDate(dia.getDate() - 1);
    return dia.toLocaleDateString('pt-BR');
  }

  protected criarTransportadora(evento: Event): Promise<void> {
    evento.preventDefault();
    const { cnpj, nome } = this.transportadora().value();
    return this.enviar(`${API}/transportadoras`, { cnpj: cnpj.trim().toUpperCase(), nome });
  }

  protected criarTabela(evento: Event): Promise<void> {
    evento.preventDefault();
    const t = this.tabela().value();
    return this.enviar(`${API}/tabelas`, {
      transportadoraId: Number(t.transportadoraId), ufOrigem: t.ufOrigem, ufDestino: t.ufDestino, inicio: t.inicio,
      condicoes: {
        freteMinimoCentavos: centavos(t.minimo), adValoremBp: centavos(t.adValorem), grisBp: centavos(t.gris),
        pedagio100kgCentavos: centavos(t.pedagio), tdeCentavos: centavos(t.tde), prazoDiasUteis: t.prazo,
      },
      faixasCsv: t.faixas,
    });
  }

  protected publicar(id: number): Promise<void> {
    return this.enviar(`${API}/tabelas/${id}/publicacao`, null);
  }

  private async enviar(url: string, corpo: unknown): Promise<void> {
    this.erro.set('');
    try {
      await firstValueFrom(this.http.post(url, corpo));
      this.recarregar();
    } catch (e) {
      this.erro.set(mensagemDeErro(e));
    }
  }
}
