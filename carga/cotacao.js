// 500 cotações por segundo com 10 transportadoras. Uso: k6 run carga/cotacao.js
// Variáveis: URL (padrão http://127.0.0.1:8080), TAXA, DURACAO, OPERADOR_EMAIL, OPERADOR_SENHA
import http from 'k6/http';
import { check, fail } from 'k6';

const URL = __ENV.URL || 'http://127.0.0.1:8080';
const TRANSPORTADORAS = 10;

export const options = {
  setupTimeout: '2m',
  scenarios: {
    cotar: {
      executor: 'constant-arrival-rate', rate: Number(__ENV.TAXA || 500), timeUnit: '1s',
      duration: __ENV.DURACAO || '1m', preAllocatedVUs: 200, maxVUs: 800,
    },
  },
  thresholds: { 'http_req_duration{cenario:cotar}': ['p(95)<300'], 'http_req_failed{cenario:cotar}': ['rate<0.001'], dropped_iterations: ['count==0'] },
};

function cabecalhos(sessao, tipo) {
  return { headers: { 'Content-Type': tipo || 'application/json', Cookie: sessao.cookie, 'X-XSRF-TOKEN': sessao.token } };
}

function cookies(resposta) {
  return Object.fromEntries(Object.entries(resposta.cookies).map(([nome, v]) => [nome, v[v.length - 1].value]));
}

export function setup() {
  let c = cookies(http.get(`${URL}/api/csrf`));
  const login = http.post(`${URL}/api/login`, { username: __ENV.OPERADOR_EMAIL, password: __ENV.OPERADOR_SENHA },
    { headers: { Cookie: `XSRF-TOKEN=${c['XSRF-TOKEN']}`, 'X-XSRF-TOKEN': c['XSRF-TOKEN'] } });
  if (login.status !== 204) fail(`login respondeu ${login.status}`);
  const sessaoId = cookies(login).JSESSIONID;
  c = cookies(http.get(`${URL}/api/csrf`, { headers: { Cookie: `JSESSIONID=${sessaoId}` } }));
  const sessao = { token: c['XSRF-TOKEN'], cookie: `JSESSIONID=${sessaoId}; XSRF-TOKEN=${c['XSRF-TOKEN']}` };

  const marca = String(Date.now()).slice(-8);
  const criar = (caminho, corpo) => {
    const r = http.post(`${URL}${caminho}`, corpo === null ? null : JSON.stringify(corpo), cabecalhos(sessao));
    if (r.status >= 300) fail(`${caminho} respondeu ${r.status}: ${r.body}`);
    return r.body ? r.json('id') : null;
  };
  const cliente = criar('/api/clientes', { cnpj: `CL${marca}0099`, nome: 'Carga' });
  for (let i = 0; i < TRANSPORTADORAS; i++) {
    const transportadoraId = criar('/api/transportadoras', { cnpj: `K6${marca}0${i}99`, nome: `Carga ${i}` });
    criar(`/api/tabelas/${criar('/api/tabelas', {
      transportadoraId, ufOrigem: 'GO', ufDestino: 'MG', inicio: new Date(Date.now() - 86400000).toISOString().slice(0, 10),
      condicoes: { freteMinimoCentavos: 9000, adValoremBp: 30, grisBp: 15, pedagio100kgCentavos: 450, tdeCentavos: 0, prazoDiasUteis: 2 + (i % 5) },
      faixasCsv: `de_kg;ate_kg;valor_kg_centavos\n0;100;${95 + i}\n100;500;78\n500;2000;62\n2000;;51`,
    })}/publicacao`, null);
  }
  return { sessao, cliente };
}

export default function ({ sessao, cliente }) {
  const r = http.post(`${URL}/api/cotacoes`, JSON.stringify({
    clienteId: cliente, ufOrigem: 'GO', ufDestino: 'MG', pesoKg: 1 + Math.floor(Math.random() * 3000), cubagemDm3: 1500,
    valorNotaCentavos: 1000000 + Math.floor(Math.random() * 90000000),
  }), Object.assign(cabecalhos(sessao), { tags: { cenario: 'cotar' } }));
  check(r, { 'dez transportadoras': (x) => x.status === 201 && x.json('opcoes').length >= TRANSPORTADORAS });
}
