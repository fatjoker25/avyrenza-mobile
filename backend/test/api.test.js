import { test, before, after } from 'node:test';
import assert from 'node:assert/strict';
import { mkdtempSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';

process.env.NODE_ENV = 'test';
process.env.AVYRENZA_DATA = mkdtempSync(join(tmpdir(), 'avyrenza-test-'));
const { openDb } = await import('../src/db.js');
const { createApp } = await import('../src/app.js');
const { seedSeVazio } = await import('../src/seed.js');

let server;
let base;
let token;

async function api(method, path, body, auth = true) {
  const res = await fetch(base + path, {
    method,
    headers: { 'Content-Type': 'application/json', ...(auth && token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body ? JSON.stringify(body) : undefined,
  });
  const text = await res.text();
  return { status: res.status, body: text ? JSON.parse(text) : null };
}

before(async () => {
  const db = openDb(':memory:');
  seedSeVazio(db);
  server = createApp(db).listen(0);
  await new Promise((r) => server.once('listening', r));
  base = `http://127.0.0.1:${server.address().port}`;
});
after(() => server.close());

test('login recusa senha errada e aceita a correta', async () => {
  assert.equal((await api('POST', '/api/auth/login', { login: 'admin', senha: 'x' })).status, 401);
  const r = await api('POST', '/api/auth/login', { login: 'admin', senha: 'admin123' });
  assert.equal(r.status, 200);
  token = r.body.token;
});

test('rotas protegidas exigem token', async () => {
  const r = await api('GET', '/api/ordens', null, false);
  assert.equal(r.status, 401);
});

test('cliente: validação e cadastro', async () => {
  assert.equal((await api('POST', '/api/clientes', { nome: 'Jo', telefone: '1' })).status, 400);
  const r = await api('POST', '/api/clientes', { nome: 'João Teste', telefone: '(31) 91234-5678' });
  assert.equal(r.status, 201);
  assert.equal(r.body.nome, 'João Teste');
});

test('OS: abertura, transição válida, transição inválida e foto', async () => {
  const cli = (await api('GET', '/api/clientes?busca=João')).body[0];
  const os = await api('POST', '/api/ordens', { clienteId: cli.id, equipamento: 'Notebook', defeito: 'Não carrega a bateria' });
  assert.equal(os.status, 201);
  assert.match(os.body.numero, /^OS-\d{4}-\d{5}$/);
  assert.equal(os.body.status, 'RECEBIDO');

  const invalida = await api('POST', `/api/ordens/${os.body.id}/status`, { status: 'ENTREGUE' });
  assert.equal(invalida.status, 409);

  const ok = await api('POST', `/api/ordens/${os.body.id}/status`, { status: 'EM_DIAGNOSTICO', observacao: 'Iniciado' });
  assert.equal(ok.status, 200);
  assert.equal(ok.body.historico.length, 2);

  const semValor = await api('POST', `/api/ordens/${os.body.id}/status`, { status: 'AG_APROVACAO' });
  assert.equal(semValor.status, 409);

  const png = Buffer.from('89504e470d0a1a0a0000000d4948445200000001000000010806000000', 'hex').toString('base64');
  const foto = await api('POST', `/api/ordens/${os.body.id}/fotos`, { imagemBase64: png });
  assert.equal(foto.status, 201);
  assert.equal(foto.body.fotos.length, 1);
});

test('cliente com OS não pode ser excluído', async () => {
  const cli = (await api('GET', '/api/clientes?busca=João')).body[0];
  assert.equal((await api('DELETE', `/api/clientes/${cli.id}`)).status, 409);
});

test('painel retorna contadores', async () => {
  const r = await api('GET', '/api/painel');
  assert.equal(r.status, 200);
  assert.ok(r.body.abertas >= 4);
});
