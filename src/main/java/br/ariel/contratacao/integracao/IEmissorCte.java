package br.ariel.contratacao.integracao;

import br.ariel.contratacao.dominio.CteAutorizado;
import br.ariel.contratacao.dominio.DadosDoCte;

/** Autoriza o CT-e de um embarque. Hoje só existe o emissor simulado. */
public interface IEmissorCte {

    CteAutorizado emitir(DadosDoCte d);
}
