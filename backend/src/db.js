import { DatabaseSync } from 'node:sqlite';
import { mkdirSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { randomBytes, scryptSync, timingSafeEqual } from 'node:crypto';

export const DATA_DIR = resolve(process.env.AVYRENZA_DATA ?? 'data');
export const UPLOAD_DIR = resolve(DATA_DIR, 'fotos');

export function openDb(file = resolve(DATA_DIR, 'avyrenza.db')) {
  if (file !== ':memory:') mkdirSync(dirname(file), { recursive: true });
  mkdirSync(UPLOAD_DIR, { recursive: true });
  const db = new DatabaseSync(file);
  db.exec(`
    PRAGMA foreign_keys = ON;
    PRAGMA journal_mode = WAL;

    CREATE TABLE IF NOT EXISTS usuarios (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      nome TEXT NOT NULL,
      login TEXT NOT NULL UNIQUE,
      senha_hash TEXT NOT NULL,
      perfil TEXT NOT NULL DEFAULT 'TECNICO' CHECK (perfil IN ('ADMIN', 'TECNICO', 'ATENDENTE'))
    );

    CREATE TABLE IF NOT EXISTS sessoes (
      token TEXT PRIMARY KEY,
      usuario_id INTEGER NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
      criada_em TEXT NOT NULL DEFAULT (datetime('now')),
      expira_em TEXT NOT NULL
    );

    CREATE TABLE IF NOT EXISTS clientes (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      nome TEXT NOT NULL,
      documento TEXT,
      telefone TEXT NOT NULL,
      email TEXT,
      endereco TEXT,
      criado_em TEXT NOT NULL DEFAULT (datetime('now'))
    );

    CREATE TABLE IF NOT EXISTS ordens (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      numero TEXT NOT NULL UNIQUE,
      cliente_id INTEGER NOT NULL REFERENCES clientes(id),
      equipamento TEXT NOT NULL,
      marca TEXT,
      modelo TEXT,
      numero_serie TEXT,
      defeito TEXT NOT NULL,
      diagnostico TEXT,
      prioridade TEXT NOT NULL DEFAULT 'NORMAL' CHECK (prioridade IN ('BAIXA', 'NORMAL', 'ALTA', 'URGENTE')),
      status TEXT NOT NULL DEFAULT 'RECEBIDO',
      valor_centavos INTEGER NOT NULL DEFAULT 0 CHECK (valor_centavos >= 0),
      tecnico_id INTEGER REFERENCES usuarios(id),
      criado_em TEXT NOT NULL DEFAULT (datetime('now')),
      atualizado_em TEXT NOT NULL DEFAULT (datetime('now'))
    );

    CREATE TABLE IF NOT EXISTS historico (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      ordem_id INTEGER NOT NULL REFERENCES ordens(id) ON DELETE CASCADE,
      status_de TEXT,
      status_para TEXT NOT NULL,
      observacao TEXT,
      usuario_id INTEGER REFERENCES usuarios(id),
      criado_em TEXT NOT NULL DEFAULT (datetime('now'))
    );

    CREATE TABLE IF NOT EXISTS fotos (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      ordem_id INTEGER NOT NULL REFERENCES ordens(id) ON DELETE CASCADE,
      arquivo TEXT NOT NULL,
      legenda TEXT,
      criado_em TEXT NOT NULL DEFAULT (datetime('now'))
    );

    CREATE INDEX IF NOT EXISTS idx_ordens_status ON ordens(status);
    CREATE INDEX IF NOT EXISTS idx_ordens_cliente ON ordens(cliente_id);
  `);
  return db;
}

/** Senha com scrypt + sal aleatório: "sal:hash" em hexadecimal. */
export function hashSenha(senha) {
  const sal = randomBytes(16);
  const hash = scryptSync(senha, sal, 64);
  return `${sal.toString('hex')}:${hash.toString('hex')}`;
}

export function conferirSenha(senha, armazenado) {
  const [salHex, hashHex] = String(armazenado).split(':');
  if (!salHex || !hashHex) return false;
  const esperado = Buffer.from(hashHex, 'hex');
  const calculado = scryptSync(senha, Buffer.from(salHex, 'hex'), esperado.length);
  return timingSafeEqual(esperado, calculado);
}

/** Número legível da OS: OS-AAAA-00001 (sequência por ano). */
export function proximoNumeroOS(db) {
  const ano = new Date().getFullYear();
  const prefixo = `OS-${ano}-`;
  const row = db.prepare('SELECT numero FROM ordens WHERE numero LIKE ? ORDER BY numero DESC LIMIT 1').get(`${prefixo}%`);
  const seq = row ? Number(row.numero.slice(prefixo.length)) + 1 : 1;
  return `${prefixo}${String(seq).padStart(5, '0')}`;
}
