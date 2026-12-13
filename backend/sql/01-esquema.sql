-- Avyrenza: esquema do banco (SQLite)
PRAGMA foreign_keys = ON;

CREATE TABLE usuarios (
  id          INTEGER PRIMARY KEY AUTOINCREMENT,
  nome        TEXT NOT NULL,
  login       TEXT NOT NULL UNIQUE,
  senha_hash  TEXT NOT NULL,
  perfil      TEXT NOT NULL DEFAULT 'TECNICO' CHECK (perfil IN ('ADMIN', 'TECNICO', 'ATENDENTE'))
);

CREATE TABLE sessoes (
  token       TEXT PRIMARY KEY,
  usuario_id  INTEGER NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
  criada_em   TEXT NOT NULL DEFAULT (datetime('now')),
  expira_em   TEXT NOT NULL
);

CREATE TABLE clientes (
  id          INTEGER PRIMARY KEY AUTOINCREMENT,
  nome        TEXT NOT NULL,
  documento   TEXT,
  telefone    TEXT NOT NULL,
  email       TEXT,
  endereco    TEXT,
  criado_em   TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE ordens (
  id              INTEGER PRIMARY KEY AUTOINCREMENT,
  numero          TEXT NOT NULL UNIQUE,
  cliente_id      INTEGER NOT NULL REFERENCES clientes(id),
  equipamento     TEXT NOT NULL,
  marca           TEXT,
  modelo          TEXT,
  numero_serie    TEXT,
  defeito         TEXT NOT NULL,
  diagnostico     TEXT,
  prioridade      TEXT NOT NULL DEFAULT 'NORMAL' CHECK (prioridade IN ('BAIXA', 'NORMAL', 'ALTA', 'URGENTE')),
  status          TEXT NOT NULL DEFAULT 'RECEBIDO',
  valor_centavos  INTEGER NOT NULL DEFAULT 0 CHECK (valor_centavos >= 0),
  tecnico_id      INTEGER REFERENCES usuarios(id),
  criado_em       TEXT NOT NULL DEFAULT (datetime('now')),
  atualizado_em   TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE historico (
  id           INTEGER PRIMARY KEY AUTOINCREMENT,
  ordem_id     INTEGER NOT NULL REFERENCES ordens(id) ON DELETE CASCADE,
  status_de    TEXT,
  status_para  TEXT NOT NULL,
  observacao   TEXT,
  usuario_id   INTEGER REFERENCES usuarios(id),
  criado_em    TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE fotos (
  id         INTEGER PRIMARY KEY AUTOINCREMENT,
  ordem_id   INTEGER NOT NULL REFERENCES ordens(id) ON DELETE CASCADE,
  arquivo    TEXT NOT NULL,
  legenda    TEXT,
  criado_em  TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE INDEX idx_ordens_status  ON ordens(status);
CREATE INDEX idx_ordens_cliente ON ordens(cliente_id);
