import express from 'express';
import cors from 'cors';
import { randomBytes } from 'node:crypto';
import { writeFileSync, existsSync } from 'node:fs';
import { resolve } from 'node:path';
import { conferirSenha, proximoNumeroOS, UPLOAD_DIR } from './db.js';
import { STATUSES, PRIORIDADES, statusDef, canTransition } from './status.js';

/** Erro de negócio com status HTTP. */
class HttpError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

const texto = (v, max = 500) => (typeof v === 'string' ? v.trim().slice(0, max) : '');
const opcional = (v, max) => texto(v, max) || null;

function exigir(cond, msg) {
  if (!cond) throw new HttpError(400, msg);
}

export function createApp(db) {
  const app = express();
  app.use(cors());
  app.use(express.json({ limit: '8mb' }));

  // Log simples de requisições (útil na demonstração).
  app.use((req, _res, next) => {
    if (process.env.NODE_ENV !== 'test') console.log(`${new Date().toISOString()} ${req.method} ${req.originalUrl}`);
    next();
  });

  // ---------- Públicos ----------
  app.get('/api/info', (_req, res) => {
    res.json({ nome: 'Avyrenza API', versao: '1.0.0', status: 'ok' });
  });

  app.post('/api/auth/login', (req, res) => {
    const login = texto(req.body?.login, 60).toLowerCase();
    const senha = typeof req.body?.senha === 'string' ? req.body.senha : '';
    exigir(login && senha, 'Informe usuário e senha.');
    const u = db.prepare('SELECT * FROM usuarios WHERE login = ?').get(login);
    if (!u || !conferirSenha(senha, u.senha_hash)) throw new HttpError(401, 'Usuário ou senha inválidos.');
    const token = randomBytes(32).toString('hex');
    db.prepare("INSERT INTO sessoes (token, usuario_id, expira_em) VALUES (?, ?, datetime('now', '+7 days'))").run(token, u.id);
    res.json({ token, usuario: { id: u.id, nome: u.nome, login: u.login, perfil: u.perfil } });
  });

  // ---------- Autenticação por token (Authorization: Bearer <token>) ----------
  app.use('/api', (req, _res, next) => {
    const h = req.headers.authorization ?? '';
    const token = h.startsWith('Bearer ') ? h.slice(7) : '';
    const sessao = token
      ? db.prepare(`SELECT u.id, u.nome, u.login, u.perfil FROM sessoes s JOIN usuarios u ON u.id = s.usuario_id
                    WHERE s.token = ? AND s.expira_em > datetime('now')`).get(token)
      : null;
    if (!sessao) return next(new HttpError(401, 'Sessão expirada. Entre novamente.'));
    req.usuario = sessao;
    req.token = token;
    next();
  });

  app.get('/api/auth/me', (req, res) => res.json(req.usuario));

  app.post('/api/auth/logout', (req, res) => {
    db.prepare('DELETE FROM sessoes WHERE token = ?').run(req.token);
    res.status(204).end();
  });

  app.get('/api/status', (_req, res) => res.json(STATUSES));

  // ---------- Painel ----------
  app.get('/api/painel', (_req, res) => {
    const porStatus = db.prepare('SELECT status, COUNT(*) AS total FROM ordens GROUP BY status').all();
    const conta = (codes) => porStatus.filter((r) => codes.includes(r.status)).reduce((a, r) => a + r.total, 0);
    const abertas = porStatus.filter((r) => !statusDef(r.status)?.final).reduce((a, r) => a + r.total, 0);
    const recentes = db.prepare(`${SELECT_ORDEM} ORDER BY o.atualizado_em DESC, o.id DESC LIMIT 5`).all().map(mapOrdem);
    res.json({
      abertas,
      aguardandoAprovacao: conta(['AG_APROVACAO']),
      emExecucao: conta(['APROVADO', 'AG_PECAS', 'EM_MANUTENCAO', 'EM_TESTES', 'EM_DIAGNOSTICO']),
      prontas: conta(['PRONTO_RETIRADA']),
      clientes: db.prepare('SELECT COUNT(*) AS n FROM clientes').get().n,
      recentes,
    });
  });

  // ---------- Clientes ----------
  function lerCliente(body) {
    const nome = texto(body?.nome, 120);
    const telefone = texto(body?.telefone, 30);
    const email = opcional(body?.email, 120);
    exigir(nome.length >= 3, 'Nome do cliente deve ter pelo menos 3 caracteres.');
    exigir(telefone.replace(/\D/g, '').length >= 10, 'Telefone inválido (inclua o DDD).');
    exigir(!email || /^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(email), 'E-mail inválido.');
    return { nome, telefone, email, documento: opcional(body?.documento, 20), endereco: opcional(body?.endereco, 200) };
  }

  app.get('/api/clientes', (req, res) => {
    const busca = `%${texto(req.query.busca, 60)}%`;
    const rows = db.prepare(`SELECT c.*, (SELECT COUNT(*) FROM ordens o WHERE o.cliente_id = c.id) AS total_ordens
      FROM clientes c WHERE c.nome LIKE ? OR c.telefone LIKE ? OR IFNULL(c.documento,'') LIKE ?
      ORDER BY c.nome COLLATE NOCASE`).all(busca, busca, busca);
    res.json(rows.map(mapCliente));
  });

  app.get('/api/clientes/:id', (req, res) => {
    const c = buscarCliente(req.params.id);
    const ordens = db.prepare(`${SELECT_ORDEM} WHERE o.cliente_id = ? ORDER BY o.id DESC`).all(c.id).map(mapOrdem);
    res.json({ ...mapCliente(c), ordens });
  });

  app.post('/api/clientes', (req, res) => {
    const c = lerCliente(req.body);
    const r = db.prepare('INSERT INTO clientes (nome, documento, telefone, email, endereco) VALUES (?, ?, ?, ?, ?)')
      .run(c.nome, c.documento, c.telefone, c.email, c.endereco);
    res.status(201).json(mapCliente(buscarCliente(r.lastInsertRowid)));
  });

  app.put('/api/clientes/:id', (req, res) => {
    const atual = buscarCliente(req.params.id);
    const c = lerCliente(req.body);
    db.prepare('UPDATE clientes SET nome=?, documento=?, telefone=?, email=?, endereco=? WHERE id=?')
      .run(c.nome, c.documento, c.telefone, c.email, c.endereco, atual.id);
    res.json(mapCliente(buscarCliente(atual.id)));
  });

  app.delete('/api/clientes/:id', (req, res) => {
    const c = buscarCliente(req.params.id);
    const n = db.prepare('SELECT COUNT(*) AS n FROM ordens WHERE cliente_id = ?').get(c.id).n;
    if (n > 0) throw new HttpError(409, 'Cliente possui ordens de serviço e não pode ser excluído.');
    db.prepare('DELETE FROM clientes WHERE id = ?').run(c.id);
    res.status(204).end();
  });

  function buscarCliente(id) {
    const c = db.prepare('SELECT c.*, (SELECT COUNT(*) FROM ordens o WHERE o.cliente_id = c.id) AS total_ordens FROM clientes c WHERE c.id = ?').get(Number(id));
    if (!c) throw new HttpError(404, 'Cliente não encontrado.');
    return c;
  }

  // ---------- Ordens de serviço ----------
  app.get('/api/ordens', (req, res) => {
    const where = [];
    const params = [];
    const status = texto(req.query.status, 30);
    const situacao = texto(req.query.situacao, 20); // abertas | encerradas
    const busca = texto(req.query.busca, 60);
    if (status) { where.push('o.status = ?'); params.push(status); }
    if (situacao === 'abertas') where.push("o.status NOT IN ('ENTREGUE','CANCELADO')");
    if (situacao === 'encerradas') where.push("o.status IN ('ENTREGUE','CANCELADO')");
    if (busca) {
      where.push('(o.numero LIKE ? OR c.nome LIKE ? OR o.equipamento LIKE ? OR IFNULL(o.modelo,\'\') LIKE ?)');
      params.push(...Array(4).fill(`%${busca}%`));
    }
    const sql = `${SELECT_ORDEM} ${where.length ? 'WHERE ' + where.join(' AND ') : ''} ORDER BY o.id DESC`;
    res.json(db.prepare(sql).all(...params).map(mapOrdem));
  });

  app.get('/api/ordens/:id', (req, res) => res.json(detalheOrdem(req.params.id)));

  app.post('/api/ordens', (req, res) => {
    const b = req.body ?? {};
    const clienteId = Number(b.clienteId);
    exigir(Number.isInteger(clienteId) && clienteId > 0, 'Selecione o cliente.');
    buscarCliente(clienteId);
    const equipamento = texto(b.equipamento, 60);
    const defeito = texto(b.defeito, 1000);
    const prioridade = PRIORIDADES.includes(b.prioridade) ? b.prioridade : 'NORMAL';
    exigir(equipamento, 'Informe o tipo de equipamento.');
    exigir(defeito.length >= 5, 'Descreva o defeito relatado (mínimo 5 caracteres).');
    const valor = Number.isInteger(b.valorCentavos) && b.valorCentavos >= 0 ? b.valorCentavos : 0;

    db.exec('BEGIN');
    try {
      const numero = proximoNumeroOS(db);
      const r = db.prepare(`INSERT INTO ordens (numero, cliente_id, equipamento, marca, modelo, numero_serie, defeito, prioridade, valor_centavos, tecnico_id)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`).run(numero, clienteId, equipamento, opcional(b.marca, 60), opcional(b.modelo, 60),
        opcional(b.numeroSerie, 60), defeito, prioridade, valor, req.usuario.id);
      db.prepare('INSERT INTO historico (ordem_id, status_de, status_para, observacao, usuario_id) VALUES (?, NULL, ?, ?, ?)')
        .run(r.lastInsertRowid, 'RECEBIDO', 'Abertura da OS pelo aplicativo', req.usuario.id);
      db.exec('COMMIT');
      res.status(201).json(detalheOrdem(r.lastInsertRowid));
    } catch (e) {
      db.exec('ROLLBACK');
      throw e;
    }
  });

  app.put('/api/ordens/:id', (req, res) => {
    const o = buscarOrdem(req.params.id);
    if (statusDef(o.status)?.final) throw new HttpError(409, 'OS encerrada não pode ser alterada.');
    const b = req.body ?? {};
    const valor = Number.isInteger(b.valorCentavos) && b.valorCentavos >= 0 ? b.valorCentavos : o.valor_centavos;
    const prioridade = PRIORIDADES.includes(b.prioridade) ? b.prioridade : o.prioridade;
    db.prepare("UPDATE ordens SET diagnostico = ?, valor_centavos = ?, prioridade = ?, atualizado_em = datetime('now') WHERE id = ?")
      .run(b.diagnostico === undefined ? o.diagnostico : opcional(b.diagnostico, 2000), valor, prioridade, o.id);
    res.json(detalheOrdem(o.id));
  });

  app.post('/api/ordens/:id/status', (req, res) => {
    const o = buscarOrdem(req.params.id);
    const para = texto(req.body?.status, 30);
    exigir(statusDef(para), 'Status inválido.');
    if (!canTransition(o.status, para)) {
      throw new HttpError(409, `Não é possível passar de "${statusDef(o.status).name}" para "${statusDef(para).name}".`);
    }
    if (para === 'AG_APROVACAO' && o.valor_centavos <= 0) {
      throw new HttpError(409, 'Informe o valor do orçamento antes de enviar para aprovação.');
    }
    db.exec('BEGIN');
    try {
      db.prepare("UPDATE ordens SET status = ?, atualizado_em = datetime('now') WHERE id = ?").run(para, o.id);
      db.prepare('INSERT INTO historico (ordem_id, status_de, status_para, observacao, usuario_id) VALUES (?, ?, ?, ?, ?)')
        .run(o.id, o.status, para, opcional(req.body?.observacao, 500), req.usuario.id);
      db.exec('COMMIT');
    } catch (e) {
      db.exec('ROLLBACK');
      throw e;
    }
    res.json(detalheOrdem(o.id));
  });

  // Foto do equipamento (câmera do celular), enviada em Base64 (JPEG/PNG).
  app.post('/api/ordens/:id/fotos', (req, res) => {
    const o = buscarOrdem(req.params.id);
    const base64 = typeof req.body?.imagemBase64 === 'string' ? req.body.imagemBase64 : '';
    exigir(base64, 'Imagem não enviada.');
    const buf = Buffer.from(base64, 'base64');
    const jpeg = buf[0] === 0xff && buf[1] === 0xd8;
    const png = buf.subarray(0, 4).toString('hex') === '89504e47';
    exigir(jpeg || png, 'Formato de imagem não suportado (use JPEG ou PNG).');
    exigir(buf.length <= 5 * 1024 * 1024, 'Imagem maior que 5 MB.');
    const arquivo = `${o.id}-${randomBytes(8).toString('hex')}.${jpeg ? 'jpg' : 'png'}`;
    writeFileSync(resolve(UPLOAD_DIR, arquivo), buf);
    db.prepare('INSERT INTO fotos (ordem_id, arquivo, legenda) VALUES (?, ?, ?)').run(o.id, arquivo, opcional(req.body?.legenda, 120));
    db.prepare("UPDATE ordens SET atualizado_em = datetime('now') WHERE id = ?").run(o.id);
    res.status(201).json(detalheOrdem(o.id));
  });

  app.get('/api/fotos/:id', (req, res) => {
    const f = db.prepare('SELECT * FROM fotos WHERE id = ?').get(Number(req.params.id));
    const caminho = f && resolve(UPLOAD_DIR, f.arquivo);
    if (!f || !existsSync(caminho)) throw new HttpError(404, 'Foto não encontrada.');
    res.sendFile(caminho);
  });

  function buscarOrdem(id) {
    const o = db.prepare('SELECT * FROM ordens WHERE id = ?').get(Number(id));
    if (!o) throw new HttpError(404, 'Ordem de serviço não encontrada.');
    return o;
  }

  function detalheOrdem(id) {
    const o = db.prepare(`${SELECT_ORDEM} WHERE o.id = ?`).get(Number(id));
    if (!o) throw new HttpError(404, 'Ordem de serviço não encontrada.');
    const historico = db.prepare(`SELECT h.*, u.nome AS usuario_nome FROM historico h LEFT JOIN usuarios u ON u.id = h.usuario_id
      WHERE h.ordem_id = ? ORDER BY h.id DESC`).all(o.id).map((h) => ({
      id: h.id,
      statusDe: h.status_de,
      statusPara: h.status_para,
      statusParaNome: statusDef(h.status_para)?.name ?? h.status_para,
      observacao: h.observacao,
      usuario: h.usuario_nome,
      criadoEm: h.criado_em,
    }));
    const fotos = db.prepare('SELECT id, legenda, criado_em FROM fotos WHERE ordem_id = ? ORDER BY id').all(o.id)
      .map((f) => ({ id: f.id, legenda: f.legenda, url: `/api/fotos/${f.id}`, criadoEm: f.criado_em }));
    const def = statusDef(o.status);
    return {
      ...mapOrdem(o),
      clienteTelefone: o.cliente_telefone,
      proximosStatus: def.next.map((c) => ({ code: c, name: statusDef(c).name })),
      historico,
      fotos,
    };
  }

  // ---------- Erros ----------
  app.use('/api', (_req, _res, next) => next(new HttpError(404, 'Rota não encontrada.')));
  // eslint-disable-next-line no-unused-vars
  app.use((err, _req, res, _next) => {
    if (err.type === 'entity.parse.failed') return res.status(400).json({ erro: 'JSON inválido.' });
    if (err.type === 'entity.too.large') return res.status(413).json({ erro: 'Conteúdo muito grande.' });
    const status = err.status ?? 500;
    if (status === 500) console.error(err);
    res.status(status).json({ erro: status === 500 ? 'Erro interno do servidor.' : err.message });
  });

  return app;
}

const SELECT_ORDEM = `SELECT o.*, c.nome AS cliente_nome, c.telefone AS cliente_telefone,
  (SELECT COUNT(*) FROM fotos f WHERE f.ordem_id = o.id) AS total_fotos
  FROM ordens o JOIN clientes c ON c.id = o.cliente_id`;

function mapOrdem(o) {
  const def = statusDef(o.status);
  return {
    id: o.id,
    numero: o.numero,
    clienteId: o.cliente_id,
    clienteNome: o.cliente_nome,
    equipamento: o.equipamento,
    marca: o.marca,
    modelo: o.modelo,
    numeroSerie: o.numero_serie,
    defeito: o.defeito,
    diagnostico: o.diagnostico,
    prioridade: o.prioridade,
    status: o.status,
    statusNome: def?.name ?? o.status,
    statusGrupo: def?.group ?? 'entrada',
    encerrada: !!def?.final,
    valorCentavos: o.valor_centavos,
    totalFotos: o.total_fotos ?? 0,
    criadoEm: o.criado_em,
    atualizadoEm: o.atualizado_em,
  };
}

function mapCliente(c) {
  return {
    id: c.id,
    nome: c.nome,
    documento: c.documento,
    telefone: c.telefone,
    email: c.email,
    endereco: c.endereco,
    totalOrdens: c.total_ordens ?? 0,
    criadoEm: c.criado_em,
  };
}
