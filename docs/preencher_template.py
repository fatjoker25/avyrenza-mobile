"""Preenche o template oficial do Trabalho Interdisciplinar com o conteúdo do Avyrenza Mobile.

Uso: PYTHONPATH=<python-docx> python3 preencher_template.py template.docx sql.json saida.docx
"""
import copy
import json
import sys
from pathlib import Path

import docx
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor

TEMPLATE, SQLJSON, SAIDA = sys.argv[1], sys.argv[2], sys.argv[3]
DOCS = Path(__file__).resolve().parent
SHOTS = DOCS / 'screenshots'
MODELOS = DOCS / 'modelos'
SQLDIR = DOCS.parent / 'backend' / 'sql'
dados = json.load(open(SQLJSON, encoding='utf-8'))

d = docx.Document(TEMPLATE)
body = d.element.body


# ---------------------------------------------------------------- helpers
class Cursor:
    """Insere elementos em sequência logo após um elemento âncora."""

    def __init__(self, anchor):
        self.el = anchor

    def _put(self, new_el):
        self.el.addnext(new_el)
        self.el = new_el

    def p(self, texto='', bold_prefix=None, style='normal1', size=None, italic=False, align=None):
        par = d.add_paragraph(style=style)
        if bold_prefix:
            r = par.add_run(bold_prefix)
            r.bold = True
            if size: r.font.size = Pt(size)
        if texto:
            r = par.add_run(texto)
            r.italic = italic
            if size: r.font.size = Pt(size)
        if align == 'center': par.alignment = WD_ALIGN_PARAGRAPH.CENTER
        if bold_prefix or not texto or align: par.paragraph_format.first_line_indent = Cm(0)
        self._put(par._p)
        return par

    def sub(self, texto):
        par = self.p()
        r = par.add_run(texto)
        r.bold = True
        r.font.size = Pt(12)
        par.paragraph_format.space_before = Pt(8)
        par.paragraph_format.keep_with_next = True
        return par

    def bullets(self, itens):
        for it in itens:
            if isinstance(it, tuple):
                self.p(it[1], bold_prefix='•  ' + it[0])
            else:
                self.p('•  ' + it).paragraph_format.first_line_indent = Cm(0)

    def code(self, texto):
        par = d.add_paragraph(style='normal1')
        par.paragraph_format.left_indent = Cm(0.4)
        par.paragraph_format.first_line_indent = Cm(0)
        par.paragraph_format.space_after = Pt(6)
        par.alignment = WD_ALIGN_PARAGRAPH.LEFT
        linhas = texto.rstrip('\n').split('\n')
        for i, ln in enumerate(linhas):
            r = par.add_run(ln)
            r.font.name = 'Liberation Mono'
            r._element.rPr.rFonts.set(qn('w:eastAsia'), 'Liberation Mono')
            r.font.size = Pt(8)
            if i < len(linhas) - 1:
                r.add_break()
        sombrear(par, 'F2F4F7')
        self._put(par._p)

    def img(self, caminho, largura_cm, legenda=None):
        par = d.add_paragraph(style='normal1')
        par.alignment = WD_ALIGN_PARAGRAPH.CENTER
        par.add_run().add_picture(str(caminho), width=Cm(largura_cm))
        par.paragraph_format.first_line_indent = Cm(0)
        par.paragraph_format.keep_with_next = True
        self._put(par._p)
        if legenda:
            lp = self.p(legenda, size=9, italic=True, align='center')
            return lp

    def table(self, cabecalho, linhas, larguras=None, fonte=8.5):
        t = d.add_table(rows=1 + len(linhas), cols=len(cabecalho))
        bordas(t)
        for j, h in enumerate(cabecalho):
            c = t.rows[0].cells[j]
            c.text = ''
            r = c.paragraphs[0].add_run(str(h))
            r.bold = True
            r.font.size = Pt(fonte)
            sombrear_celula(c, 'DCE7FF')
        for i, ln in enumerate(linhas, start=1):
            for j, v in enumerate(ln):
                c = t.rows[i].cells[j]
                c.text = ''
                r = c.paragraphs[0].add_run('NULL' if v is None else str(v))
                r.font.size = Pt(fonte)
        if not larguras:
            tam = [max([len(str(h))] + [min(len('NULL' if l[j] is None else str(l[j])), 40) for l in linhas]) + 2
                   for j, h in enumerate(cabecalho)]
            larguras = [16.0 * x / sum(tam) for x in tam]
        aplicar_larguras(t, larguras)
        for row in t.rows:
            for cell in row.cells:
                for cp in cell.paragraphs:
                    cp.paragraph_format.first_line_indent = Cm(0)
                    cp.paragraph_format.left_indent = Cm(0)
                    cp.alignment = WD_ALIGN_PARAGRAPH.LEFT
        self._put(t._tbl)
        self.p('')
        return t


def aplicar_larguras(t, larguras):
    grid = t._tbl.tblGrid
    for gc, w in zip(grid.findall(qn('w:gridCol')), larguras):
        gc.set(qn('w:w'), str(int(Cm(w).twips)))
    for row in t.rows:
        for cell, w in zip(row.cells, larguras):
            cell.width = Cm(w)


def sombrear(par, cor):
    pPr = par._p.get_or_add_pPr()
    shd = OxmlElement('w:shd')
    shd.set(qn('w:val'), 'clear')
    shd.set(qn('w:color'), 'auto')
    shd.set(qn('w:fill'), cor)
    pPr.append(shd)


def sombrear_celula(cell, cor):
    tcPr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement('w:shd')
    shd.set(qn('w:val'), 'clear')
    shd.set(qn('w:color'), 'auto')
    shd.set(qn('w:fill'), cor)
    tcPr.append(shd)


def bordas(t):
    tblPr = t._tbl.tblPr
    b = OxmlElement('w:tblBorders')
    for lado in ('top', 'left', 'bottom', 'right', 'insideH', 'insideV'):
        e = OxmlElement(f'w:{lado}')
        e.set(qn('w:val'), 'single')
        e.set(qn('w:sz'), '4')
        e.set(qn('w:color'), '888888')
        b.append(e)
    tblPr.append(b)


def set_text(par, texto):
    """Troca o texto do parágrafo mantendo a formatação do primeiro run."""
    runs = par.runs
    if not runs:
        par.add_run(texto)
        return
    runs[0].text = texto
    for r in runs[1:]:
        r._element.getparent().remove(r._element)


# ---------------------------------------------------------------- capa
pars = d.paragraphs
set_text(pars[0], 'Avyrenza Sistemas')
set_text(pars[9], 'Avyrenza Mobile — Gestão de Assistência Técnica')
set_text(pars[12], 'Equipe: Gilson Belarmino Passabao e Guilherme Araujo')
set_text(pars[15], 'Vitória – ES')
set_text(pars[16], '13 de dezembro de 2026')
hist = d.tables[0]
for j, v in enumerate(['1.0', 'Entrega final: aplicativo Android, API REST, banco de dados e documentação', '13/12/2026']):
    hist.rows[1].cells[j].text = v

# ---------------------------------------------------------------- limpa as seções
titulos = [p for p in d.paragraphs if p.style.name == 'Title']
secoes = {}
for i, tp in enumerate(titulos):
    el = tp._p.getnext()
    fim = titulos[i + 1]._p if i + 1 < len(titulos) else None
    remover = []
    while el is not None and el is not fim and el.tag != qn('w:sectPr'):
        remover.append(el)
        el = el.getnext()
    for e in remover:
        body.remove(e)
    secoes[tp.text.strip()] = Cursor(tp._p)


def secao(prefixo):
    for k, v in secoes.items():
        if k.startswith(prefixo):
            return v
    raise KeyError(prefixo)


# ---------------------------------------------------------------- 1. Introdução
c = secao('Introdução')
c.p('Este documento apresenta o projeto de um sistema para gerenciar o atendimento de assistências técnicas de '
    'informática — clientes, ordens de serviço, diagnósticos, orçamentos, andamento dos reparos e fotos dos '
    'equipamentos —, acessível por um aplicativo Android integrado a uma API REST.')
c.p('O Avyrenza já possui uma versão desktop completa. Neste trabalho foi desenvolvida a versão móvel (Avyrenza '
    'Mobile), mais compacta, voltada ao técnico no balcão e na bancada. O código-fonte está em '
    'https://github.com/fatjoker25/avyrenza-mobile (pastas backend/ e android/).')

# ---------------------------------------------------------------- 2. Mini-mundo
c = secao('Descrição do Mini-Mundo')
c.p('Assistências técnicas de informática recebem diariamente notebooks, computadores, celulares, impressoras e '
    'outros equipamentos com defeito. Em muitas lojas pequenas o controle ainda é feito em cadernos, planilhas ou '
    'mensagens de WhatsApp, o que gera perda de informação, dúvidas sobre em que etapa está cada aparelho e '
    'conflitos com clientes sobre o estado em que o equipamento foi entregue.')
c.p('Quando o cliente chega à loja, o atendente registra seus dados (nome, telefone, CPF ou CNPJ, e-mail e '
    'endereço) e abre uma ordem de serviço (OS) para o equipamento, informando tipo, marca, modelo, número de série, '
    'o defeito relatado e a prioridade do atendimento. Cada OS recebe um número sequencial por ano (por exemplo, '
    'OS-2026-00001), que é informado ao cliente. Para evitar discussões futuras, o técnico fotografa o equipamento '
    'na entrada, registrando riscos, trincas e lacres.')
c.p('Em seguida o técnico faz o diagnóstico e define o valor do orçamento. A OS percorre um fluxo de etapas: '
    'Recebido, Em diagnóstico, Aguardando aprovação do cliente, Orçamento aprovado ou recusado, Aguardando peças, '
    'Em manutenção, Em testes, Pronto para retirada e, por fim, Entregue — ou Cancelado. Nem toda mudança é '
    'permitida: por exemplo, uma OS não pode ir de "Recebido" direto para "Entregue", e só pode aguardar aprovação '
    'depois de ter um valor de orçamento. Cada mudança de etapa fica registrada em um histórico com data, '
    'responsável e observação, permitindo saber exatamente o que aconteceu com o aparelho.')
c.p('Os técnicos precisam consultar e atualizar as OS longe do computador do balcão — na bancada, com o aparelho '
    'aberto — e ligar rapidamente para o cliente para pedir aprovação. Por isso o sistema é acessado por um '
    'aplicativo Android, que se comunica com um servidor central onde ficam os dados. O acesso é restrito a '
    'usuários cadastrados (administrador, técnicos e atendentes), que entram com login e senha.')
c.p('O responsável pela loja também quer uma visão rápida do movimento: quantas OS estão abertas, quantas '
    'aguardam aprovação, quantas estão em execução e quantas estão prontas para retirada. Módulos como emissão de '
    'notas fiscais, ponto de venda, estoque e financeiro existem na versão desktop do Avyrenza e não fazem parte '
    'deste escopo.')

# ---------------------------------------------------------------- 3. RFs
c = secao('Principais Requisitos Funcionais')
c.table(['#', 'Descrição'], [
    ['RF01', 'O sistema deve permitir que o usuário entre com login e senha e mantenha a sessão no aparelho.'],
    ['RF02', 'O sistema deve exibir um painel com a quantidade de OS abertas, aguardando aprovação, em execução e prontas para retirada.'],
    ['RF03', 'O sistema deve permitir que o atendente cadastre, edite, consulte, busque e exclua clientes (clientes com OS não podem ser excluídos).'],
    ['RF04', 'O sistema deve permitir que o atendente abra uma OS informando cliente, equipamento, marca, modelo, número de série, defeito e prioridade, gerando número sequencial.'],
    ['RF05', 'O sistema deve permitir listar e buscar OS por número, cliente ou equipamento, filtrando abertas, encerradas ou todas.'],
    ['RF06', 'O sistema deve permitir que o técnico altere o status da OS somente para as etapas permitidas, registrando histórico com responsável e observação.'],
    ['RF07', 'O sistema deve permitir que o técnico registre o diagnóstico, o valor do orçamento e a prioridade da OS.'],
    ['RF08', 'O sistema deve permitir anexar fotos do equipamento à OS pela câmera ou galeria do celular.'],
    ['RF09', 'O sistema deve permitir ligar ou enviar e-mail ao cliente a partir da OS ou do cadastro do cliente.'],
], larguras=[1.6, 14.4], fonte=9.5)

# ---------------------------------------------------------------- 4. Modelo conceitual
c = secao('Modelo Conceitual')
c.img(MODELOS / 'modelo-conceitual.png', 16, 'Figura 1 — Modelo entidade-relacionamento do Avyrenza')
entidades = [
    ('Cliente', 'uma instância representa uma pessoa ou empresa que leva equipamentos à assistência.',
     [('nome', 'nome completo ou razão social (obrigatório).'), ('documento', 'CPF ou CNPJ (opcional).'),
      ('telefone', 'telefone com DDD, usado para contato e aprovação de orçamento (obrigatório).'),
      ('email', 'e-mail de contato (opcional).'), ('endereco', 'endereço (opcional).'),
      ('criadoEm', 'data e hora do cadastro.')],
     ['Mariana Souza, CPF 123.456.789-09, telefone (31) 99876-5432.',
      'Escritório Lima Contabilidade, CNPJ 12.345.678/0001-95, telefone (31) 3333-4444.'],
     ['Um cliente solicita zero ou muitas ordens de serviço; cada OS pertence a exatamente um cliente.']),
    ('OrdemServico', 'uma instância representa o atendimento de um equipamento entregue para reparo.',
     [('numero', 'identificador legível e único no formato OS-AAAA-NNNNN.'),
      ('equipamento, marca, modelo, numeroSerie', 'identificação do aparelho.'),
      ('defeito', 'problema relatado pelo cliente (obrigatório).'), ('diagnostico', 'parecer técnico.'),
      ('prioridade', 'BAIXA, NORMAL, ALTA ou URGENTE.'),
      ('status', 'etapa atual: RECEBIDO, EM_DIAGNOSTICO, AG_APROVACAO, APROVADO, RECUSADO, AG_PECAS, EM_MANUTENCAO, EM_TESTES, PRONTO_RETIRADA, ENTREGUE ou CANCELADO.'),
      ('valorCentavos', 'valor do orçamento em centavos, para evitar erros de arredondamento.'),
      ('criadoEm, atualizadoEm', 'datas de abertura e da última alteração.')],
     ['OS-2026-00002: celular Samsung Galaxy A54 de Carlos Pereira, tela trincada, aguardando aprovação, R$ 680,00.',
      'OS-2026-00004: impressora HP Ink Tank 416 de Mariana Souza, pronta para retirada, R$ 150,00.'],
     ['Uma OS é atendida por no máximo um usuário técnico responsável; um técnico atende várias OS.',
      'Uma OS registra um ou mais itens de histórico e possui zero ou mais fotos.']),
    ('Usuário', 'uma instância representa uma pessoa da loja que acessa o sistema.',
     [('nome', 'nome de exibição.'), ('login', 'identificador de acesso, único.'),
      ('senhaHash', 'senha protegida com scrypt e sal aleatório (a senha nunca é guardada em texto).'),
      ('perfil', 'ADMIN, TECNICO ou ATENDENTE.')],
     ['Usuário "admin", perfil ADMIN.', 'Usuária "ana" (Ana Lima), perfil TECNICO.'],
     ['Um usuário abre zero ou muitas sessões e executa zero ou muitas mudanças de status (histórico).']),
    ('Histórico', 'uma instância representa uma mudança de etapa de uma OS.',
     [('statusDe / statusPara', 'etapa anterior e nova etapa.'), ('observacao', 'comentário opcional.'),
      ('criadoEm', 'data e hora da mudança.')],
     ['A OS-2026-00002 passou de EM_DIAGNOSTICO para AG_APROVACAO em 04/12/2026, por Ana Lima, com a observação "Orçamento enviado ao cliente".'],
     ['Cada item de histórico pertence a uma OS e pode indicar o usuário responsável.']),
    ('Foto', 'uma instância representa uma imagem do equipamento anexada à OS.',
     [('arquivo', 'nome do arquivo gravado no servidor.'), ('legenda', 'descrição opcional.'),
      ('criadoEm', 'data e hora do envio.')],
     ['Foto "Tela trincada" da OS-2026-00002.'],
     ['Cada foto pertence a exatamente uma OS.']),
    ('Sessão', 'uma instância representa um acesso autenticado de um usuário pelo aplicativo.',
     [('token', 'código aleatório enviado pelo app no cabeçalho Authorization.'),
      ('criadaEm / expiraEm', 'validade da sessão (7 dias).')],
     ['Sessão do usuário admin criada em 13/12/2026 e válida até 20/12/2026.'],
     ['Cada sessão pertence a exatamente um usuário.']),
]
for nome, signif, attrs, exemplos, rels in entidades:
    c.sub(f'Entidade: {nome}')
    c.p(signif, bold_prefix='Significado: ')
    c.p('', bold_prefix='Atributos')
    c.bullets([(a + ': ', b) for a, b in attrs])
    c.p('', bold_prefix='Exemplos de instâncias')
    c.bullets(exemplos)
    c.p('', bold_prefix='Relacionamentos')
    c.bullets(rels)

# ---------------------------------------------------------------- 5. Modelo lógico
c = secao('Modelo Lógico')
c.img(MODELOS / 'modelo-logico.png', 16, 'Figura 2 — Modelo lógico relacional (SQLite)')
c.p('O modelo está na 3ª forma normal: todos os atributos são atômicos (1FN); as tabelas têm chave primária '
    'simples, então não há dependência parcial (2FN); e dados do cliente e do usuário ficam em suas próprias tabelas, '
    'referenciadas por chave estrangeira, sem dependências transitivas (3FN). Abaixo, os dados de cada tabela.')
TAB = {
    'usuarios': (['id', 'nome', 'login', 'senha_hash', 'perfil'], None),
    'clientes': (['id', 'nome', 'documento', 'telefone', 'email', 'endereco'], None),
    'ordens': (['id', 'numero', 'cliente_id', 'equipamento', 'marca', 'modelo', 'prioridade', 'status',
                'valor_centavos', 'tecnico_id'],
               'Colunas numero_serie, defeito, diagnostico, criado_em e atualizado_em omitidas por espaço; constam na seção 7.'),
    'historico': (['id', 'ordem_id', 'status_de', 'status_para', 'observacao', 'usuario_id', 'criado_em'], None),
    'fotos': (['id', 'ordem_id', 'arquivo', 'legenda', 'criado_em'], None),
    'sessoes': (['token', 'usuario_id', 'criada_em', 'expira_em'], 'Tokens abreviados.'),
}
for tab, (cols, nota) in TAB.items():
    c.sub(f'Tabela {tab}')
    c.table(cols, [[r[k] for k in cols] for r in dados[tab]], fonte=7.5)
    if nota:
        c.p(nota, size=8.5, italic=True)

# ---------------------------------------------------------------- 6/7. Scripts
c = secao('Scripts de Criação')
c.p('Script executado pela API na primeira inicialização (backend/sql/01-esquema.sql e backend/src/db.js):')
c.code((SQLDIR / '01-esquema.sql').read_text(encoding='utf-8'))
c = secao('Scripts de Carga')
c.p('Carga com os mesmos dados apresentados na seção 5 (backend/sql/02-carga.sql):')
c.code((SQLDIR / '02-carga.sql').read_text(encoding='utf-8'))

# ---------------------------------------------------------------- 8. Consultas
c = secao('Scripts de Consultas')
c.p('As consultas estão em backend/sql/03-consultas.sql. Os resultados abaixo foram obtidos executando os scripts '
    'das seções 6, 7 e 8 em um banco SQLite.')
explic = [
    'Responde quantas OS existem em cada etapa do fluxo, ajudando a identificar gargalos (por exemplo, muitas OS aguardando aprovação). Usa GROUP BY com COUNT e ordenação decrescente.',
    'Lista as OS que ainda não foram encerradas, com o nome e o telefone do cliente para contato. Usa INNER JOIN entre ordens e clientes e filtro por status.',
    'Mostra, para cada cliente, quantas OS ele já abriu e o total orçado, incluindo clientes que ainda não têm OS (LEFT JOIN com COALESCE).',
    'Mostra a carga de trabalho e o faturamento previsto de cada técnico, incluindo técnicos sem OS. Usa LEFT JOIN com SUM e AVG.',
    'Compara o valor médio, mínimo e máximo dos orçamentos por tipo de equipamento, desconsiderando OS sem valor. Usa AVG, MIN e MAX com GROUP BY.',
    'Reconstrói a linha do tempo de uma OS, com quem fez cada mudança. Junta três tabelas (historico, ordens e usuarios).',
    'Encontra OS sem nenhuma foto registrada, para que o técnico fotografe o equipamento. Usa LEFT JOIN com IS NULL.',
    'Identifica clientes recorrentes (mais de uma OS) e a data da última OS. Usa GROUP BY com HAVING e MAX.',
]
for q, ex in zip(dados['consultas'], explic):
    c.sub(q['titulo'])
    c.code(q['sql'])
    c.p(ex, bold_prefix='Objetivo: ')
    c.p('', bold_prefix='Resultado:')
    cols = list(q['rows'][0].keys()) if q['rows'] else ['(sem linhas)']
    c.table(cols, [[r[k] for k in cols] for r in q['rows']], fonte=8)

# ---------------------------------------------------------------- 9. Protótipos
c = secao('Protótipos')
c.p('As telas abaixo são capturas do aplicativo implementado em Kotlin com Jetpack Compose, executando no emulador '
    'Android contra a API real. O protótipo inicial foi desenhado diretamente em Compose, com pré-visualização no '
    'Android Studio, e evoluiu até a versão final; a principal mudança em relação ao planejado foi incluir o atalho '
    '"Cadastrar novo cliente" dentro da tela de Nova OS, para reduzir passos no balcão.')
c.sub('Mapa de navegação')
c.code('Login ──► Barra inferior: [ Painel | Ordens | Clientes ]\n'
       '   Painel ──► Detalhe da OS\n'
       '   Ordens ──► Nova OS ──► (atalho) Novo cliente ──► volta à Nova OS com o cliente selecionado\n'
       '          └─► Detalhe da OS ──► Mudar status · Orçamento · Câmera · Galeria · Ligar\n'
       '   Clientes ─► Novo cliente\n'
       '          └─► Detalhe do cliente ──► Editar · Excluir · Ligar · E-mail · Nova OS')
telas = [
    ('01-login.png', 'Login', 'Autenticar o usuário e configurar o endereço da API.',
     'logotipo, campos Usuário e Senha, atalho "Servidor", botão Entrar com indicador de carregamento, mensagem de erro.',
     'informar usuário e senha, alterar o endereço do servidor, entrar.', 'Painel.'),
    ('03-painel.png', 'Painel', 'Dar uma visão rápida do movimento da assistência.',
     'saudação, quatro indicadores coloridos (abertas, aguardando aprovação, em execução, prontas), lista de OS recentes, barra inferior, botão Sair.',
     'puxar para atualizar, tocar em uma OS, sair da conta.', 'Detalhe da OS, Ordens, Clientes, Login (ao sair).'),
    ('04-ordens.png', 'Ordens de serviço', 'Encontrar e acompanhar as OS.',
     'campo de busca, filtros Abertas/Encerradas/Todas, cartões com número, status colorido, cliente, equipamento, defeito, prioridade, fotos e valor, botão flutuante "Nova OS".',
     'buscar, filtrar, puxar para atualizar, abrir uma OS, criar OS.', 'Detalhe da OS, Nova OS.'),
    ('05-nova-os-cliente.png', 'Nova OS', 'Registrar a entrada de um equipamento.',
     'seleção de cliente com busca, atalho "Cadastrar novo cliente", chips de equipamento, marca, modelo, número de série, defeito, prioridade, valor estimado, botão "Abrir ordem de serviço".',
     'escolher cliente, preencher dados, salvar.', 'Detalhe da OS criada, Novo cliente.'),
    ('06-os-detalhe.png', 'Detalhe da OS', 'Acompanhar e atualizar o atendimento.',
     'status e prioridade, cliente com botão Ligar, dados do equipamento, defeito, diagnóstico, valor, data, botões "Mudar status" e "Orçamento", fotos com botões Câmera e Galeria, histórico.',
     'mudar status (diálogo com as etapas permitidas), registrar diagnóstico e valor, tirar ou escolher foto, ligar para o cliente.', 'Voltar à lista; discador do telefone; câmera.'),
    ('10-clientes.png', 'Clientes', 'Consultar a carteira de clientes.',
     'busca por nome, telefone ou documento, cartões com iniciais, telefone e quantidade de OS, botão "Novo cliente".',
     'buscar, abrir cliente, cadastrar cliente.', 'Detalhe do cliente, Novo cliente.'),
    ('11-cliente-validacao.png', 'Cadastro de cliente', 'Cadastrar ou editar um cliente.',
     'campos nome, telefone, CPF/CNPJ, e-mail e endereço com mensagens de erro por campo, botão Salvar.',
     'preencher e salvar.', 'Detalhe do cliente (ou Nova OS, quando aberto pelo atalho).'),
    ('12-cliente-detalhe.png', 'Detalhe do cliente', 'Ver dados e histórico de um cliente.',
     'dados de contato, botões Ligar e E-mail, lista de OS do cliente, botão "Nova OS", ações Editar e Excluir.',
     'ligar, enviar e-mail, abrir OS, criar OS para o cliente, editar, excluir (com confirmação).', 'Detalhe da OS, Nova OS, Cadastro de cliente.'),
]
for n, (arq, nome, obj, elem, acoes, nav) in enumerate(telas, start=3):
    c.sub(f'Tela: {nome}')
    c.img(SHOTS / arq, 5.2, f'Figura {n} — {nome}')
    c.p(obj, bold_prefix='Objetivo: ')
    c.p(elem, bold_prefix='Principais elementos: ')
    c.p(acoes, bold_prefix='Ações do usuário: ')
    c.p(nav, bold_prefix='Navega para: ')

# ---------------------------------------------------------------- 10. UX
c = secao('Experiência do Usuário')
ux = [
    ('Feedback visual e estados de carregamento, ausência de dados e erro',
     'Todas as telas que consultam a API (Painel, Ordens, Clientes, Detalhe da OS e do cliente) e os botões de envio.',
     'O usuário sempre sabe o que está acontecendo: um indicador circular aparece durante o carregamento; listas vazias mostram uma mensagem e o próximo passo ("Toque em Nova OS…"); falhas mostram a causa e o botão "Tentar novamente". Botões de envio ficam desabilitados e com indicador durante a requisição, evitando cadastros duplicados. Ações concluídas mostram um aviso rápido (snackbar) como "Status atualizado".',
     'Figura 3 (botão Entrar) e Figura 7 (Detalhe da OS). Código: UiState em ui/common/Components.kt.'),
    ('Prevenção de erros',
     'Mudança de status, cadastro de cliente, Nova OS, exclusão de cliente.',
     'O diálogo de status mostra somente as etapas permitidas a partir da atual, então o usuário não consegue fazer uma transição inválida. Os campos usam o teclado adequado (numérico, telefone, e-mail) e são validados antes do envio, com a mensagem ao lado do campo. A exclusão pede confirmação, e ações ficam indisponíveis em OS encerradas.',
     'Figura 9 (cadastro com validação).'),
    ('Consistência entre as telas',
     'Todo o aplicativo.',
     'Material Design 3 com as cores da marca Avyrenza (azul #005BFB), barra inferior fixa com os três destinos principais, botão flutuante para a ação principal de cada lista e botão Voltar no topo das telas internas. O usuário aprende o padrão uma vez e o reconhece em todas as telas. Tema claro e escuro acompanham o sistema.',
     'Figuras 4, 5 e 8.'),
    ('Redução da carga cognitiva (reconhecer em vez de lembrar)',
     'Nova OS, lista de Ordens.',
     'O cliente é escolhido por busca em lista, e equipamento e prioridade por chips, em vez de digitação livre. Cada status tem uma cor por grupo (entrada cinza, diagnóstico azul, aprovação âmbar, execução roxo, saída verde), permitindo identificar a situação de relance.',
     'Figuras 5 e 6.'),
    ('Hierarquia visual e clareza',
     'Cartões de OS e Detalhe da OS.',
     'O número da OS e o status ficam no topo do cartão, seguidos do cliente em destaque e dos detalhes em tom mais claro; o valor fica alinhado à direita. Os textos usam o vocabulário da assistência (defeito relatado, diagnóstico, pronto para retirada), valores em R$ e datas no formato brasileiro.',
     'Figuras 5 e 7.'),
    ('Menos passos nas tarefas principais',
     'Nova OS, Detalhe da OS e do cliente.',
     'O atalho "Cadastrar novo cliente" dentro da Nova OS volta com o cliente já selecionado; o botão Ligar abre o discador com o número preenchido; a busca espera 350 ms após a digitação, evitando uma requisição por tecla; puxar para baixo atualiza as listas.',
     'Figuras 6 e 10.'),
    ('Mensagens de erro claras',
     'Todas as integrações com a API.',
     'Os erros da API são exibidos em português e explicam o que fazer, por exemplo "Informe o valor do orçamento antes de enviar para aprovação" ou "Sem conexão com o servidor. Verifique o endereço da API e a rede." Sessão expirada leva automaticamente ao login.',
     'AvyrenzaRepository.chamar() (seção 11).'),
    ('Acessibilidade e legibilidade',
     'Todo o aplicativo.',
     'Ícones com descrição para leitores de tela, áreas de toque de pelo menos 48 dp, contraste adequado e respeito ao tamanho de fonte configurado no celular.',
     'Figuras 3 a 10.'),
]
for tec, onde, just, evid in ux:
    c.sub(tec)
    c.p(onde, bold_prefix='Onde foi aplicado: ')
    c.p(just, bold_prefix='Justificativa: ')
    c.p(evid, bold_prefix='Evidência: ')

# ---------------------------------------------------------------- 11. Integração
c = secao('Integração do Aplicativo')
c.p('Retrofit 2 (endpoints declarados como interface Kotlin), conversor Gson (JSON ↔ classes Kotlin), OkHttp '
    '(interceptores de endereço e autenticação, tempo limite e log) e Kotlin Coroutines (funções suspend). A sessão '
    'é guardada com DataStore e as fotos são carregadas com Coil, enviando o token.',
    bold_prefix='Tecnologia/biblioteca utilizada para comunicação com a API: ')
c.p('a API (Node.js 22 + Express + SQLite, pasta backend/) roda na porta 3000. No emulador o endereço padrão é '
    'http://10.0.2.2:3000; em celular físico, http://IP-do-computador:3000. O endereço pode ser alterado na tela de '
    'login (botão "Servidor") e fica salvo no aparelho.', bold_prefix='Endereço-base da API: ')
c.p('Todas as rotas, exceto login, exigem o cabeçalho Authorization: Bearer <token>. Os erros voltam como JSON '
    '{"erro": "mensagem"} com o código HTTP adequado: 400 (dados inválidos), 401 (não autenticado), 404 (não '
    'encontrado) e 409 (regra de negócio).')
ends = [
    ('Autenticar usuário', 'POST', '/api/auth/login', '{"login": "admin", "senha": "admin123"}',
     'token da sessão e dados do usuário (id, nome, login, perfil).',
     'O token é salvo no DataStore e enviado nas próximas requisições; o nome aparece no Painel.'),
    ('Painel', 'GET', '/api/painel', '—', 'contadores de OS por situação, total de clientes e as 5 OS mais recentes.',
     'Preenche os quatro indicadores e a lista "Movimentação recente".'),
    ('Listar/buscar clientes', 'GET', '/api/clientes?busca=', 'termo de busca (opcional)',
     'lista de clientes com a quantidade de OS de cada um.', 'Tela Clientes e seleção de cliente na Nova OS.'),
    ('Cadastrar / editar cliente', 'POST / PUT', '/api/clientes  ·  /api/clientes/{id}',
     '{"nome", "telefone", "documento", "email", "endereco"}', 'cliente criado (201) ou atualizado; 400 com mensagem se inválido.',
     'Após salvar, o app abre o detalhe do cliente (ou volta à Nova OS com ele selecionado).'),
    ('Excluir cliente', 'DELETE', '/api/clientes/{id}', '—', '204, ou 409 se o cliente tiver OS.',
     'Volta para a lista; em caso de 409 a mensagem aparece em um aviso.'),
    ('Listar/buscar OS', 'GET', '/api/ordens?busca=&situacao=abertas|encerradas', 'busca e filtro',
     'lista resumida de OS (número, cliente, equipamento, status, prioridade, valor, fotos).', 'Tela Ordens e lista de OS do cliente.'),
    ('Detalhe da OS', 'GET', '/api/ordens/{id}', '—',
     'OS completa com histórico, fotos e a lista de próximos status permitidos.',
     'Tela Detalhe da OS; os próximos status alimentam o diálogo "Mudar status".'),
    ('Abrir OS', 'POST', '/api/ordens',
     '{"clienteId", "equipamento", "marca", "modelo", "numeroSerie", "defeito", "prioridade", "valorCentavos"}',
     'OS criada (201) com número gerado, ex.: OS-2026-00005.', 'O app abre o detalhe da nova OS.'),
    ('Registrar diagnóstico e orçamento', 'PUT', '/api/ordens/{id}', '{"diagnostico", "valorCentavos", "prioridade"}',
     'OS atualizada.', 'Atualiza a tela e mostra "Orçamento salvo".'),
    ('Mudar status', 'POST', '/api/ordens/{id}/status', '{"status": "EM_DIAGNOSTICO", "observacao": "..."}',
     'OS atualizada com novo item no histórico; 409 se a transição não for permitida ou faltar orçamento.',
     'Atualiza a etiqueta de status e a linha do tempo.'),
    ('Enviar foto', 'POST', '/api/ordens/{id}/fotos', '{"imagemBase64": "..."} (JPEG reduzido a 1280 px)',
     'OS com a nova foto (201); 400 se o arquivo não for JPEG/PNG ou passar de 5 MB.',
     'A foto aparece na galeria da OS, carregada de GET /api/fotos/{id} com o token.'),
]
for func, met, ep, env, rec, uso in ends:
    c.sub(func)
    c.p(met, bold_prefix='Método HTTP: ')
    c.p(ep, bold_prefix='Endpoint: ')
    c.p(env, bold_prefix='Dados enviados: ')
    c.p(rec, bold_prefix='Dados recebidos: ')
    c.p(uso, bold_prefix='Utilização no aplicativo: ')

c.sub('Trechos de código')
c.p('Definição dos endpoints com Retrofit (data/remote/AvyrenzaApi.kt). O Retrofit gera a implementação: converte '
    'o objeto em JSON, faz a requisição e converte a resposta. Por ser suspend, a chamada não trava a tela.')
c.code('@POST("api/ordens/{id}/status")\n'
       'suspend fun mudarStatus(@Path("id") id: Long, @Body body: MudarStatusRequest): OrdemDetalhe')
c.p('Interceptor do OkHttp (data/remote/ApiClient.kt): troca o endereço de cada requisição pelo servidor configurado '
    'no login e adiciona o token.')
c.code('val base = servidor.toHttpUrlOrNull()\n'
       'if (base != null) {\n'
       '    val url = req.url.newBuilder().scheme(base.scheme).host(base.host).port(base.port).build()\n'
       '    req = req.newBuilder().url(url).build()\n'
       '}\n'
       'token?.let { req = req.newBuilder().header("Authorization", "Bearer $it").build() }')
c.p('Tratamento centralizado de erros (data/repository/AvyrenzaRepository.kt): toda chamada passa por esta função, '
    'que devolve um Result com mensagem pronta para a tela.')
c.code('private suspend fun <T> chamar(bloco: suspend () -> T): Result<T> = try {\n'
       '    Result.success(bloco())\n'
       '} catch (e: HttpException) {          // 4xx/5xx: lê {"erro": "..."} da API\n'
       '    val msg = mensagemDoServidor(e) ?: "Erro ${e.code()} ao comunicar com o servidor."\n'
       '    if (e.code() == 401) { sessionStore.sair(); _sessaoExpirada.tryEmit(Unit) }\n'
       '    Result.failure(AppException(msg))\n'
       '} catch (e: IOException) {            // sem rede ou servidor desligado\n'
       '    Result.failure(AppException("Sem conexão com o servidor. Verifique o endereço da API e a rede."))\n'
       '}')
c.p('ViewModel e estado da tela (ui/ordens/OrdemDetalheScreen.kt): o resultado vira UiState, observado pela tela.')
c.code('_estado.value = repo.ordem(id).fold({ UiState.Sucesso(it) }, { UiState.Erro(it.message ?: "Erro") })\n'
       '...\n'
       'when (val e = estado) {\n'
       '    UiState.Carregando -> Carregando()\n'
       '    is UiState.Erro -> ErroComTentarNovamente(e.mensagem, vm::carregar)\n'
       '    is UiState.Sucesso -> /* conteúdo da OS */\n'
       '}')
c.p('Regra de negócio no servidor (backend/src/app.js): a transição é validada e status e histórico são gravados '
    'na mesma transação.')
c.code("if (!canTransition(o.status, para)) {\n"
       "  throw new HttpError(409, `Não é possível passar de \"${de}\" para \"${para}\".`);\n"
       "}\n"
       "db.exec('BEGIN');\n"
       "db.prepare(\"UPDATE ordens SET status = ?, atualizado_em = datetime('now') WHERE id = ?\").run(para, o.id);\n"
       "db.prepare('INSERT INTO historico (ordem_id, status_de, status_para, observacao, usuario_id) VALUES (?, ?, ?, ?, ?)')\n"
       "  .run(o.id, o.status, para, observacao, req.usuario.id);\n"
       "db.exec('COMMIT');")

c.sub('Tratamento das situações de comunicação')
c.bullets([
    ('Carregamento dos dados: ', 'indicador circular na tela e nos botões; botões desabilitados durante o envio.'),
    ('Resposta bem-sucedida: ', 'a tela é atualizada com os dados devolvidos pela API e um aviso confirma a ação.'),
    ('Ausência de dados: ', 'listas vazias exibem mensagem explicativa e sugerem o próximo passo.'),
    ('Dados inválidos: ', 'validação no app (campos obrigatórios, telefone, e-mail, CPF/CNPJ, valor) e no servidor (400 com a mensagem do campo).'),
    ('Falha de comunicação: ', 'IOException vira "Sem conexão com o servidor…" com botão "Tentar novamente".'),
    ('Erros retornados pela API: ', '401 leva ao login; 404 e 409 mostram a mensagem enviada pela API (ex.: transição de status inválida).'),
])
c.sub('Evidências da integração funcionando')
c.p('Fluxo executado no emulador Android 14 contra a API rodando no computador. O log do servidor registrou '
    'POST /api/auth/login, GET /api/painel, POST /api/ordens, POST /api/ordens/5/fotos, POST /api/ordens/5/status '
    'e PUT /api/ordens/5. A Figura 4 mostra o painel já contabilizando a OS-2026-00005, criada pelo aplicativo, com '
    'status "Em diagnóstico", orçamento de R$ 320,00 e uma foto tirada pela câmera; a Figura 10 mostra a cliente '
    'Joana Ribeiro cadastrada pelo app. Além disso, a API tem 6 testes automatizados (npm test) cobrindo login, '
    'rota sem token (401), validação de cliente, abertura de OS, transição inválida (409), orçamento obrigatório '
    '(409), envio de foto, bloqueio de exclusão e painel — todos passando.')

# ---------------------------------------------------------------- 12. IA
c = secao('Uso de Inteligência Artificial')
c.p('Claude (Anthropic), usado como assistente de programação.', bold_prefix='Ferramenta(s) utilizada(s): ')
c.p('', bold_prefix='Principais usos:')
c.bullets(['estruturar o projeto Android (Gradle e dependências de Compose, Retrofit e DataStore);',
           'gerar a primeira versão das telas e da API REST a partir do modelo de dados da versão desktop do Avyrenza;',
           'revisar o tratamento de erros e dos estados de carregamento;',
           'automatizar os testes no emulador e gerar as capturas de tela;',
           'apoiar a redação do README e desta documentação.'])
c.p('', bold_prefix='Exemplos de prompts relevantes:')
c.bullets(['"Use o Avyrenza que já estamos fazendo e faça uma versão mobile em Kotlin com Jetpack Compose, mais compacta, sem NF-e, consumindo a API do back-end."',
           '"Como tratar no Retrofit a diferença entre erro de rede e erro HTTP e mostrar a mensagem que a API devolve?"',
           '"Como tirar uma foto com a câmera no Compose e enviar para a API sem estourar o limite de tamanho?"'])
c.p('', bold_prefix='Análise crítica:')
c.bullets([
    ('Câmera derrubando o emulador: ', 'ao abrir a câmera o emulador fechava. Pelo log do sistema vimos que o serviço earlyoom encerrava o processo por falta de memória (o computador tem 5 GB de RAM). A sugestão inicial não resolvia; adaptamos iniciando o emulador com câmera simulada simples (-camera-back emulated) e menos memória.'),
    ('Cores dos cartões: ', 'o tema gerado usava as cores padrão do Material 3, deixando os cartões com tom lilás que não combinava com a marca. Corrigimos definindo as cores surfaceContainer no Theme.kt com os neutros do Avyrenza.'),
    ('Tamanho das fotos: ', 'a primeira versão enviava a foto original (vários MB). Complementamos com redução para 1280 px, correção de rotação pelo EXIF e compressão JPEG no app, e validação do tipo de arquivo pelos bytes iniciais no servidor.'),
    ('Teste de interface: ', 'o botão flutuante "Nova OS" não aparecia na árvore de acessibilidade usada nos testes automatizados; o roteiro de teste foi adaptado para tocar pela posição na tela.'),
])
c = secao('Observação')
c.p('A equipe revisou todo o código gerado com apoio de IA e se preparou para a validação individual. Cada '
    'integrante sabe explicar e modificar: o caminho de uma requisição (Tela → ViewModel → Repository → '
    'Retrofit/OkHttp → Express → SQLite); o padrão MVVM e o uso de StateFlow; por que os valores são guardados em '
    'centavos; como o servidor valida as transições de status; como o token é salvo no DataStore e enviado no '
    'cabeçalho; como o app trata 401, 409 e falta de conexão; e como funciona o envio de fotos pela câmera com '
    'FileProvider.')
c.p('Para executar o projeto: cd backend && npm install && npm start (API na porta 3000; usuário admin / admin123) '
    'e abrir a pasta android/ no Android Studio. Instruções completas no README do repositório.')

d.save(SAIDA)
print('salvo', SAIDA)
