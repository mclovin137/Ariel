export type Papel = 'OPERADOR' | 'CLIENTE';
export interface Usuario { email: string; papel: Papel; clienteId: number | null }
export interface Cliente { id: number; cnpj: string; nome: string }
export interface ItemFrete { nome: string; centavos: number }
export interface Opcao {
  transportadoraId: number; transportadora: string; tabelaId: number | null; versaoTabela: number | null;
  itens: ItemFrete[]; totalCentavos: number; prazoDiasUteis: number; desempenhoBp: number | null; nota: number;
}
export interface Cotacao { id: string; opcoes: Opcao[]; semResposta: string[]; criadaEm: string }
export interface Embarque {
  id: number; clienteId: number; transportadoraId: number; totalCentavos: number; previsao: string;
  justificativa: string | null; chaveCte: string; protocoloCte: string; criadoEm: string;
}
export interface LinhaDoTempo {
  situacao: { estado: string; atraso: boolean; avaria: boolean; emRevisao: boolean };
  ocorrencias: { fato: string; em: string; descricao: string; canal: string; foraDeOrdem: boolean }[];
  proximo: string | null;
}
export interface Transportadora { id: number; cnpj: string; nome: string }
export interface ResumoTabela {
  id: number; transportadora: string; ufOrigem: string; ufDestino: string; versao: number;
  inicio: string; fim: string | null; publicada: boolean;
}
export interface Cidade { sigla: string; nome: string; latitude: number; longitude: number }
export interface Trecho { cidades: Cidade[]; metros: number; segundos: number; pedagioCentavos: number; expandidas: number }
export interface ResultadoBusca {
  algoritmo: string; cidades: string[]; custo: number; expandidas: number; microssegundos: number; otimo: boolean;
}
export interface Preferencia { fato: string; canal: string; destino: string }
export interface Aviso { embarqueId: number; canal: string; destino: string; assunto: string; estado: string; tentativas: number }

export const UFS = ['AC', 'AL', 'AM', 'AP', 'BA', 'CE', 'DF', 'ES', 'GO', 'MA', 'MG', 'MS', 'MT', 'PA', 'PB', 'PE', 'PI',
  'PR', 'RJ', 'RN', 'RO', 'RR', 'RS', 'SC', 'SE', 'SP', 'TO'];

const TEXTOS: Record<string, string> = {
  CRIADO: 'Criado', CTE_AUTORIZADO: 'CT-e autorizado', COLETADO: 'Coletado', EM_TRANSITO: 'Em trânsito',
  SAIU_PARA_ENTREGA: 'Saiu para entrega', ENTREGUE: 'Entregue', DEVOLVIDO: 'Devolvido', CANCELADO: 'Cancelado',
  ATRASO: 'Atraso', AVARIA: 'Avaria', DESCONHECIDO: 'Código em revisão', EMAIL: 'E-mail', WEBHOOK: 'Webhook',
  PENDENTE: 'Esperando envio', NA_FILA: 'Na fila', ENVIADO: 'Enviado', FALHOU: 'Falhou',
  LARGURA: 'Largura (BFS)', PROFUNDIDADE: 'Profundidade (DFS)', DIJKSTRA: 'Dijkstra', A_ESTRELA: 'A*',
  GULOSA: 'Gulosa', A_ESTRELA_PONDERADO: 'A* ponderado',
};
export const texto = (codigo: string): string => TEXTOS[codigo] ?? codigo;
