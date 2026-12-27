// Fluxo do MVP no navegador: tabela → cotação → embarque → ocorrência assinada → linha do tempo → aviso.
// Uso: node e2e/fluxo.mjs ; variáveis: URL_FRONT, URL_WEBHOOK, CHROME, PASTA_IMAGENS, OPERADOR_SENHA e URL_MAILPIT
// (com URL_MAILPIT, confere o e-mail lá; sem ela, abre um SMTP próprio em ARIEL_SMTP_PORTA)
import assert from 'node:assert/strict';
import { createHmac } from 'node:crypto';
import { createServer } from 'node:net';
import { chromium } from 'playwright-core';

const FRONT = process.env.URL_FRONT ?? 'http://localhost:8787';
const WEBHOOK = process.env.URL_WEBHOOK ?? 'http://127.0.0.1:9080';
const IMAGENS = process.env.PASTA_IMAGENS;
const SEGREDO = 'segredo-do-webhook-com-32-bytes-ou-mais';

const MAILPIT = process.env.URL_MAILPIT;
const SENHA = process.env.OPERADOR_SENHA ?? 'senha-local-do-e2e';

const emails = [];
const smtp = createServer((c) => {
  c.on('error', () => {});
  let dados = null;
  let resto = '';
  c.write('220 e2e\r\n');
  c.on('data', (b) => {
    const linhas = (resto + b).split('\r\n');
    resto = linhas.pop();
    for (const l of linhas) {
      if (dados !== null) {
        if (l === '.') { emails.push(dados); dados = null; c.write('250 ok\r\n'); } else dados += l + '\n';
      } else if (l.startsWith('DATA')) { dados = ''; c.write('354 ok\r\n'); }
      else c.write(l.startsWith('QUIT') ? '221 tchau\r\n' : '250 ok\r\n');
    }
  });
});
if (!MAILPIT) smtp.listen(Number(process.env.ARIEL_SMTP_PORTA ?? 1025), '127.0.0.1');

async function emailsRecebidos() {
  if (!MAILPIT) return emails;
  const lista = await (await fetch(`${MAILPIT}/api/v1/messages`)).json();
  return lista.messages.map((m) => m.To.map((d) => d.Address).join());
}

const navegador = await chromium.launch({ executablePath: process.env.CHROME, args: ['--no-sandbox'] });
const contexto = await navegador.newContext({ viewport: { width: 390, height: 844 }, locale: 'pt-BR' });
const p = await contexto.newPage();
p.setDefaultTimeout(15_000);
const errosDePagina = [];
p.on('pageerror', (e) => errosDePagina.push(e.message));
const foto = (nome) => IMAGENS && p.screenshot({ path: `${IMAGENS}/${nome}.png`, fullPage: true });
const entrar = async (email, senha) => {
  await p.getByLabel('E-mail').fill(email);
  await p.getByLabel('Senha').fill(senha);
  await p.getByRole('button', { name: 'Entrar' }).click();
};
const api = (metodo, caminho, corpo) => p.evaluate(async ([m, c, d]) => {
  const token = document.cookie.match(/XSRF-TOKEN=([^;]+)/)?.[1];
  const r = await fetch(c, { method: m, headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': token }, body: d && JSON.stringify(d) });
  return { status: r.status, corpo: await r.text() };
}, [metodo, caminho, corpo]);

try {
  await p.goto(FRONT);
  await entrar('operador@ariel.test', 'errada-de-proposito');
  await p.getByText('E-mail ou senha incorretos.').waitFor();
  await entrar('operador@ariel.test', SENHA);
  await p.getByRole('heading', { name: 'Cotar frete' }).waitFor();

  await p.getByRole('link', { name: 'Tabelas' }).click();
  for (const [cnpj, nome, kg] of [['12ABC34501DE35', 'Ventania Express', '95'], ['12345678000195', 'Trínculo Cargas', '180']]) {
    await p.getByLabel('CNPJ, sem pontuação').fill(cnpj);
    await p.getByLabel('Nome', { exact: true }).fill(nome);
    await p.getByRole('button', { name: 'Cadastrar' }).click();
    await p.getByLabel('Transportadora', { exact: true }).selectOption({ label: nome });
    await p.getByLabel('Faixas de peso em CSV').fill(`de_kg;ate_kg;valor_kg_centavos\n0;100;${kg}\n200;;78`);
    await p.getByRole('button', { name: 'Salvar rascunho' }).click();
    await p.getByText('falta uma faixa de 100 a 200 kg').waitFor();
    await p.getByLabel('Faixas de peso em CSV').fill(`de_kg;ate_kg;valor_kg_centavos\n0;100;${kg}\n100;;${kg}`);
    await p.getByRole('button', { name: 'Salvar rascunho' }).click();
    await p.getByRole('row', { name: new RegExp(nome) }).getByRole('button', { name: 'Publicar' }).click();
    await p.getByRole('row', { name: new RegExp(nome) }).getByText('Publicada').waitFor();
  }
  await foto('tabelas');

  const cliente = JSON.parse((await api('POST', '/api/v1/clientes', { cnpj: '98ZYX76501DE10', nome: 'Loja Miranda' })).corpo).id;
  const outro = JSON.parse((await api('POST', '/api/v1/clientes', { cnpj: '98ZYX76501DE29', nome: 'Curioso' })).corpo).id;
  await api('POST', '/api/v1/usuarios', { email: 'loja@ariel.test', senha: 'senha-da-loja-1', papel: 'CLIENTE', clienteId: cliente });
  await api('POST', '/api/v1/usuarios', { email: 'curioso@ariel.test', senha: 'senha-curiosa-1', papel: 'CLIENTE', clienteId: outro });
  await p.getByRole('button', { name: 'Sair' }).click();

  await entrar('loja@ariel.test', 'senha-da-loja-1');
  await p.getByRole('link', { name: 'Avisos' }).click();
  await p.getByRole('heading', { name: 'Quando avisar' }).waitFor();
  await p.getByLabel('Destino').fill('loja@cliente.test');
  await p.getByRole('button', { name: 'Adicionar' }).click();
  await p.getByText('Entregue → E-mail: loja@cliente.test').waitFor();
  assert.equal(await p.getByRole('link', { name: 'Tabelas' }).count(), 0);

  await p.getByRole('link', { name: 'Cotar' }).click();
  await p.getByRole('heading', { name: 'Cotar frete' }).waitFor();
  await p.getByRole('button', { name: 'Cotar' }).click();
  const primeira = p.locator('tbody tr').first();
  await primeira.getByText('Recomendada').waitFor();
  assert.match(await primeira.innerText(), /Ventania Express/);
  await primeira.getByText('Ver a conta').click();
  await foto('cotacao');
  await primeira.getByRole('button', { name: 'Escolher' }).click();
  await p.getByLabel('CNPJ do emissor da nota').fill('98ZYX76501DE10');
  await p.getByLabel('Número da nota').fill('45678');
  await p.getByRole('button', { name: /Contratar por/ }).click();
  await p.getByRole('heading', { name: /^Embarque \d+$/ }).waitFor();
  const chave = (await p.getByText('CT-e simulado, sem valor fiscal').innerText()).match(/[0-9A-Z]{44}/)[0];
  const endereco = new URL(p.url()).pathname;
  await p.getByText('CT-e autorizado').waitFor();

  const corpo = JSON.stringify({ chaveCte: chave, codigo: 5, dataHora: '2026-12-24T14:30:47', descricao: 'Entregue a Miranda' });
  const enviar = (assinatura) => fetch(`${WEBHOOK}/api/v1/webhooks/ocorrencias/1`, { method: 'POST', body: corpo, headers: { 'X-Assinatura': assinatura } });
  const certa = createHmac('sha256', SEGREDO).update(corpo).digest('hex');
  assert.equal((await enviar('00')).status, 401);
  assert.equal((await enviar(certa)).status, 202);
  assert.equal((await enviar(certa)).status, 200);
  assert.equal((await fetch(`${WEBHOOK}/api/v1/eu`)).status, 404, 'a API não pode responder sem passar pelo Worker');

  await p.getByRole('button', { name: 'Atualizar' }).click();
  await p.locator('.cartao__metrica', { hasText: 'Entregue' }).waitFor();
  assert.equal(await p.locator('.linha-tempo li').count(), 1);
  await foto('embarque');
  let recebidos = [];
  for (let i = 0; i < 60 && !recebidos.length; i++) {
    await new Promise((r) => setTimeout(r, 250));
    recebidos = await emailsRecebidos();
  }
  assert.equal(recebidos.length, 1, 'o aviso por e-mail deveria chegar uma vez');
  assert.match(recebidos[0], /loja@cliente\.test/);

  await p.getByRole('link', { name: 'Rotas' }).click();
  await p.getByText('Goiânia → Itumbiara').waitFor();
  await p.locator('tbody tr').nth(5).waitFor();
  await foto('rotas');

  await p.getByRole('button', { name: 'Sair' }).click();
  await entrar('curioso@ariel.test', 'senha-curiosa-1');
  await p.getByRole('heading', { name: 'Cotar frete' }).waitFor();
  await p.goto(FRONT + endereco);
  await p.getByRole('heading', { name: 'Embarque não encontrado' }).waitFor();
  assert.deepEqual(errosDePagina, []);
  console.log('fluxo completo: ok');
} catch (e) {
  await foto('falha');
  console.error(p.url(), errosDePagina);
  throw e;
} finally {
  await navegador.close();
  smtp.close();
  setTimeout(() => process.exit(process.exitCode ?? 0), 200);
}
