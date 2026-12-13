-- Avyrenza: carga inicial de dados (senhas: hash scrypt ilustrativo)
INSERT INTO usuarios (id, nome, login, senha_hash, perfil) VALUES
 (1, 'Administrador',   'admin',   'a1f3...:9c2e...', 'ADMIN'),
 (2, 'Técnico',         'tecnico', 'b7d0...:41aa...', 'TECNICO'),
 (3, 'Ana Lima',        'ana',     'c2e9...:7f10...', 'TECNICO'),
 (4, 'Bruno Rocha',     'bruno',   'd4c1...:0b3d...', 'ATENDENTE'),
 (5, 'Carla Mendes',    'carla',   'e8b2...:5e6f...', 'TECNICO');

INSERT INTO clientes (id, nome, documento, telefone, email, endereco, criado_em) VALUES
 (1, 'Mariana Souza', '123.456.789-09', '(31) 99876-5432', 'mariana@exemplo.com', 'Rua das Flores, 120 - Centro', '2026-11-03 13:10:00'),
 (2, 'Carlos Pereira', NULL, '(31) 98765-1234', NULL, 'Av. Brasil, 455', '2026-11-10 14:22:00'),
 (3, 'Escritório Lima Contabilidade', '12.345.678/0001-95', '(31) 3333-4444', 'contato@limacontab.com', 'Rua Goiás, 88 - Sala 3', '2026-11-18 09:05:00'),
 (4, 'Joana Ribeiro', NULL, '(31) 99123-4567', 'joana@exemplo.com', NULL, '2026-12-01 16:40:00'),
 (5, 'Pedro Alves', '987.654.321-00', '(27) 99888-7766', NULL, 'Rua Sete, 45 - Vitória', '2026-12-05 10:15:00');

INSERT INTO ordens (id, numero, cliente_id, equipamento, marca, modelo, numero_serie, defeito, diagnostico, prioridade, status, valor_centavos, tecnico_id, criado_em, atualizado_em) VALUES
 (1, 'OS-2026-00001', 1, 'Notebook', 'Dell', 'Inspiron 15 3520', 'BR-7HX2K', 'Não liga após queda de energia.', NULL, 'ALTA', 'RECEBIDO', 0, 1, '2026-12-02 09:00:00', '2026-12-02 09:00:00'),
 (2, 'OS-2026-00002', 2, 'Celular', 'Samsung', 'Galaxy A54', NULL, 'Tela trincada e touch falhando.', 'Troca do frontal completo.', 'NORMAL', 'AG_APROVACAO', 68000, 3, '2026-12-03 10:30:00', '2026-12-04 15:00:00'),
 (3, 'OS-2026-00003', 3, 'Desktop', 'Lenovo', 'ThinkCentre M70s', 'MJ0XY12', 'Lentidão extrema e reinicializações.', 'SSD com setores defeituosos.', 'URGENTE', 'EM_MANUTENCAO', 45000, 3, '2026-12-04 08:15:00', '2026-12-06 11:20:00'),
 (4, 'OS-2026-00004', 1, 'Impressora', 'HP', 'Ink Tank 416', NULL, 'Puxando papel torto e manchando.', 'Limpeza do rolete e cabeça.', 'BAIXA', 'PRONTO_RETIRADA', 15000, 5, '2026-12-05 14:00:00', '2026-12-08 17:45:00'),
 (5, 'OS-2026-00005', 4, 'Notebook', 'Acer', 'Aspire 5', NULL, 'Teclado falhando após derramar café.', 'Teclado oxidado - substituir.', 'ALTA', 'ENTREGUE', 32000, 5, '2026-12-06 09:40:00', '2026-12-10 16:00:00');

INSERT INTO historico (id, ordem_id, status_de, status_para, observacao, usuario_id, criado_em) VALUES
 (1, 2, NULL, 'RECEBIDO', 'Abertura da OS', 4, '2026-12-03 10:30:00'),
 (2, 2, 'RECEBIDO', 'EM_DIAGNOSTICO', NULL, 3, '2026-12-03 14:00:00'),
 (3, 2, 'EM_DIAGNOSTICO', 'AG_APROVACAO', 'Orçamento enviado ao cliente', 3, '2026-12-04 15:00:00'),
 (4, 5, 'EM_TESTES', 'PRONTO_RETIRADA', NULL, 5, '2026-12-09 11:00:00'),
 (5, 5, 'PRONTO_RETIRADA', 'ENTREGUE', 'Retirado pelo cliente', 4, '2026-12-10 16:00:00');

INSERT INTO fotos (id, ordem_id, arquivo, legenda, criado_em) VALUES
 (1, 1, '1-a3f9c1d2.jpg', 'Equipamento na entrada', '2026-12-02 09:05:00'),
 (2, 2, '2-b81e04aa.jpg', 'Tela trincada', '2026-12-03 10:35:00'),
 (3, 3, '3-c09d77e1.jpg', NULL, '2026-12-04 08:20:00'),
 (4, 5, '5-d4a2f0b9.jpg', 'Teclado oxidado', '2026-12-06 09:45:00'),
 (5, 5, '5-e7c3b812.jpg', 'Teclado novo instalado', '2026-12-09 10:50:00');

INSERT INTO sessoes (token, usuario_id, criada_em, expira_em) VALUES
 ('9f2c...e01', 1, '2026-12-13 08:00:00', '2026-12-20 08:00:00'),
 ('1b7a...4c2', 3, '2026-12-13 08:10:00', '2026-12-20 08:10:00'),
 ('77de...a90', 5, '2026-12-12 13:00:00', '2026-12-19 13:00:00'),
 ('c3a1...5f7', 4, '2026-12-11 09:30:00', '2026-12-18 09:30:00'),
 ('e0b9...d31', 2, '2026-12-01 07:45:00', '2026-12-08 07:45:00');
