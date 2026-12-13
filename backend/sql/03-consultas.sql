-- C1. Quantas OS existem em cada status? (agrupamento + contagem + ordenação)
SELECT status, COUNT(*) AS quantidade
FROM ordens
GROUP BY status
ORDER BY quantidade DESC, status;

-- C2. Quais OS estão abertas, com nome e telefone do cliente? (INNER JOIN)
SELECT o.numero, c.nome AS cliente, c.telefone, o.equipamento, o.status
FROM ordens o
INNER JOIN clientes c ON c.id = o.cliente_id
WHERE o.status NOT IN ('ENTREGUE', 'CANCELADO')
ORDER BY o.criado_em;

-- C3. Quantas OS e qual o valor total orçado por cliente, incluindo clientes sem OS? (LEFT JOIN + agregação)
SELECT c.nome AS cliente, COUNT(o.id) AS total_os,
       ROUND(COALESCE(SUM(o.valor_centavos), 0) / 100.0, 2) AS total_orcado_reais
FROM clientes c
LEFT JOIN ordens o ON o.cliente_id = c.id
GROUP BY c.id, c.nome
ORDER BY total_os DESC, c.nome;

-- C4. Quantas OS e qual o faturamento previsto por técnico responsável? (LEFT JOIN + SUM/AVG)
SELECT u.nome AS tecnico, COUNT(o.id) AS qtd_os,
       ROUND(COALESCE(SUM(o.valor_centavos), 0) / 100.0, 2) AS total_reais,
       ROUND(COALESCE(AVG(o.valor_centavos), 0) / 100.0, 2) AS media_reais
FROM usuarios u
LEFT JOIN ordens o ON o.tecnico_id = u.id
WHERE u.perfil <> 'ATENDENTE'
GROUP BY u.id, u.nome
ORDER BY total_reais DESC;

-- C5. Qual o valor médio, mínimo e máximo de orçamento por tipo de equipamento? (agregação com filtro)
SELECT equipamento, COUNT(*) AS qtd,
       ROUND(AVG(valor_centavos) / 100.0, 2) AS media_reais,
       ROUND(MIN(valor_centavos) / 100.0, 2) AS minimo_reais,
       ROUND(MAX(valor_centavos) / 100.0, 2) AS maximo_reais
FROM ordens
WHERE valor_centavos > 0
GROUP BY equipamento
ORDER BY media_reais DESC;

-- C6. Histórico completo de uma OS, com quem fez cada mudança (JOIN de 3 tabelas)
SELECT o.numero, h.status_de, h.status_para, u.nome AS responsavel, h.observacao, h.criado_em
FROM historico h
INNER JOIN ordens o ON o.id = h.ordem_id
LEFT JOIN usuarios u ON u.id = h.usuario_id
WHERE o.numero = 'OS-2026-00002'
ORDER BY h.criado_em;

-- C7. Quais OS não têm nenhuma foto registrada? (LEFT JOIN com IS NULL)
SELECT o.numero, o.equipamento, o.status
FROM ordens o
LEFT JOIN fotos f ON f.ordem_id = o.id
WHERE f.id IS NULL
ORDER BY o.numero;

-- C8. Quais clientes têm mais de uma OS, e quando foi a última? (GROUP BY + HAVING + MAX)
SELECT c.nome AS cliente, COUNT(o.id) AS qtd_os, MAX(o.criado_em) AS ultima_os
FROM clientes c
INNER JOIN ordens o ON o.cliente_id = c.id
GROUP BY c.id, c.nome
HAVING COUNT(o.id) > 1
ORDER BY qtd_os DESC;
