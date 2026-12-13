import { fileURLToPath } from 'node:url';
import { hashSenha, openDb, proximoNumeroOS } from './db.js';

/** Cria usuários e dados de demonstração quando o banco está vazio. */
export function seedSeVazio(db) {
  const n = db.prepare('SELECT COUNT(*) AS n FROM usuarios').get().n;
  if (n > 0) return false;

  const addUser = db.prepare('INSERT INTO usuarios (nome, login, senha_hash, perfil) VALUES (?, ?, ?, ?)');
  const admin = addUser.run('Administrador', 'admin', hashSenha('admin123'), 'ADMIN').lastInsertRowid;
  addUser.run('Técnico', 'tecnico', hashSenha('tecnico123'), 'TECNICO');

  const addCli = db.prepare('INSERT INTO clientes (nome, documento, telefone, email, endereco) VALUES (?, ?, ?, ?, ?)');
  const c1 = addCli.run('Mariana Souza', '123.456.789-09', '(31) 99876-5432', 'mariana@exemplo.com', 'Rua das Flores, 120 - Centro').lastInsertRowid;
  const c2 = addCli.run('Carlos Pereira', null, '(31) 98765-1234', null, 'Av. Brasil, 455').lastInsertRowid;
  const c3 = addCli.run('Escritório Lima Contabilidade', '12.345.678/0001-95', '(31) 3333-4444', 'contato@limacontab.com', 'Rua Goiás, 88 - Sala 3').lastInsertRowid;

  const addOs = db.prepare(`INSERT INTO ordens (numero, cliente_id, equipamento, marca, modelo, numero_serie, defeito, diagnostico, prioridade, status, valor_centavos, tecnico_id)
    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`);
  const addHist = db.prepare('INSERT INTO historico (ordem_id, status_de, status_para, observacao, usuario_id) VALUES (?, ?, ?, ?, ?)');

  const ordens = [
    [c1, 'Notebook', 'Dell', 'Inspiron 15 3520', 'BR-7HX2K', 'Não liga, cheiro de queimado após queda de energia.', null, 'ALTA', ['RECEBIDO'], 0],
    [c2, 'Celular', 'Samsung', 'Galaxy A54', null, 'Tela trincada e touch falhando no canto inferior.', 'Troca do frontal completo.', 'NORMAL', ['RECEBIDO', 'EM_DIAGNOSTICO', 'AG_APROVACAO'], 68000],
    [c3, 'Desktop', 'Lenovo', 'ThinkCentre M70s', 'MJ0XY12', 'Lentidão extrema e reinicializações.', 'SSD com setores defeituosos; substituir e reinstalar o sistema.', 'URGENTE', ['RECEBIDO', 'EM_DIAGNOSTICO', 'AG_APROVACAO', 'APROVADO', 'EM_MANUTENCAO'], 45000],
    [c1, 'Impressora', 'HP', 'Ink Tank 416', null, 'Puxando papel torto e manchando.', 'Limpeza do rolete e cabeça de impressão.', 'BAIXA', ['RECEBIDO', 'EM_DIAGNOSTICO', 'AG_APROVACAO', 'APROVADO', 'EM_MANUTENCAO', 'EM_TESTES', 'PRONTO_RETIRADA'], 15000],
  ];

  for (const [cli, eq, marca, modelo, serie, defeito, diag, prio, caminho, valor] of ordens) {
    const numero = proximoNumeroOS(db);
    const status = caminho[caminho.length - 1];
    const id = addOs.run(numero, cli, eq, marca, modelo, serie, defeito, diag, prio, status, valor, admin).lastInsertRowid;
    let anterior = null;
    for (const s of caminho) {
      addHist.run(id, anterior, s, anterior ? null : 'Abertura da OS', admin);
      anterior = s;
    }
  }
  return true;
}

// Executado diretamente: `npm run seed`
if (process.argv[1] === fileURLToPath(import.meta.url)) {
  const db = openDb();
  console.log(seedSeVazio(db) ? 'Dados de demonstração criados (admin/admin123, tecnico/tecnico123).' : 'Banco já possui dados; nada foi alterado.');
}
