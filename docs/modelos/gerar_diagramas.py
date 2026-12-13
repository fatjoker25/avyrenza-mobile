"""Gera os diagramas dos modelos conceitual e lógico do banco do Avyrenza (PNG)."""
from PIL import Image, ImageDraw, ImageFont

F = '/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf'
FB = '/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
f = ImageFont.truetype(F, 17)
fb = ImageFont.truetype(FB, 19)
fs = ImageFont.truetype(FB, 16)
ft = ImageFont.truetype(FB, 24)
AZ, AZC, CINZA, TIT = (0, 91, 251), (220, 231, 255), (60, 60, 60), (11, 58, 133)


def tabela(d, x, y, w, nome, cols):
    h = 50 + 26 * len(cols)
    d.rectangle([x, y, x + w, y + h], fill='white', outline=AZ, width=3)
    d.rectangle([x, y, x + w, y + 36], fill=AZ)
    d.text((x + w / 2, y + 18), nome, font=fb, fill='white', anchor='mm')
    for i, c in enumerate(cols):
        d.text((x + 10, y + 46 + 26 * i), c, font=f, fill=CINZA)
    return (x, y, x + w, y + h)


def linha(d, pts):
    d.line(pts, fill=CINZA, width=3)


def rotulo(d, xy, t):
    d.text(xy, t, font=fs, fill=AZ)


# ---------- Modelo lógico ----------
img = Image.new('RGB', (1500, 940), 'white')
d = ImageDraw.Draw(img)
d.text((750, 30), 'Avyrenza — Modelo Lógico Relacional', font=ft, fill=TIT, anchor='mm')
cli = tabela(d, 40, 90, 330, 'clientes', ['PK id INTEGER', 'nome TEXT NN', 'documento TEXT', 'telefone TEXT NN',
                                          'email TEXT', 'endereco TEXT', 'criado_em TEXT'])
tabela(d, 560, 90, 380, 'ordens', ['PK id INTEGER', 'UQ numero TEXT', 'FK cliente_id → clientes', 'equipamento TEXT NN',
                                   'marca, modelo, numero_serie', 'defeito TEXT NN', 'diagnostico TEXT',
                                   'prioridade TEXT (CHECK)', 'status TEXT', 'valor_centavos INTEGER (≥0)',
                                   'FK tecnico_id → usuarios', 'criado_em, atualizado_em'])
tabela(d, 1130, 90, 330, 'usuarios', ['PK id INTEGER', 'nome TEXT NN', 'UQ login TEXT', 'senha_hash TEXT NN',
                                      'perfil TEXT (CHECK)'])
tabela(d, 560, 580, 380, 'historico', ['PK id INTEGER', 'FK ordem_id → ordens', 'status_de TEXT', 'status_para TEXT NN',
                                       'observacao TEXT', 'FK usuario_id → usuarios', 'criado_em TEXT'])
tabela(d, 40, 580, 330, 'fotos', ['PK id INTEGER', 'FK ordem_id → ordens', 'arquivo TEXT NN', 'legenda TEXT',
                                  'criado_em TEXT'])
tabela(d, 1130, 580, 330, 'sessoes', ['PK token TEXT', 'FK usuario_id → usuarios', 'criada_em TEXT', 'expira_em TEXT NN'])
linha(d, [370, 200, 560, 200]); rotulo(d, (378, 178), '1'); rotulo(d, (538, 178), 'N')            # clientes-ordens
linha(d, [940, 170, 1130, 170]); rotulo(d, (948, 148), 'N'); rotulo(d, (1110, 148), '1')          # ordens-usuarios (técnico)
linha(d, [750, 452, 750, 580]); rotulo(d, (760, 456), '1'); rotulo(d, (760, 552), 'N')            # ordens-historico
linha(d, [1295, 270, 1295, 580]); rotulo(d, (1305, 274), '1'); rotulo(d, (1305, 552), 'N')        # usuarios-sessoes
linha(d, [370, 660, 450, 660, 450, 330, 560, 330]); rotulo(d, (380, 636), 'N'); rotulo(d, (536, 308), '1')  # fotos-ordens
linha(d, [940, 720, 1060, 720, 1060, 240, 1130, 240]); rotulo(d, (950, 696), 'N'); rotulo(d, (1108, 216), '1')  # historico-usuarios
d.text((40, 900), 'PK = chave primária · FK = chave estrangeira · UQ = única · NN = não nula', font=f, fill=CINZA)
img.save('modelo-logico.png')

# ---------- Modelo conceitual ----------
img = Image.new('RGB', (1500, 760), 'white')
d = ImageDraw.Draw(img)
d.text((750, 30), 'Avyrenza — Modelo Conceitual (Entidade-Relacionamento)', font=ft, fill=TIT, anchor='mm')


def ent(x, y, n):
    d.rectangle([x, y, x + 200, y + 60], fill=AZC, outline=AZ, width=3)
    d.text((x + 100, y + 30), n, font=fb, fill=(0, 26, 77), anchor='mm')


def rel(cx, cy, n):
    d.polygon([(cx - 95, cy), (cx, cy - 45), (cx + 95, cy), (cx, cy + 45)], fill='white', outline=CINZA)
    d.text((cx, cy), n, font=fs, fill=CINZA, anchor='mm')


for x, y, n in [(60, 160, 'Cliente'), (650, 160, 'OrdemServico'), (1240, 160, 'Usuário'),
                (650, 560, 'Histórico'), (60, 560, 'Foto'), (1240, 560, 'Sessão')]:
    ent(x, y, n)
rel(455, 190, 'solicita'); linha(d, [260, 190, 360, 190]); linha(d, [550, 190, 650, 190])
rotulo(d, (270, 166), '(1,1)'); rotulo(d, (585, 166), '(0,N)')
rel(1045, 190, 'é atendida'); linha(d, [850, 190, 950, 190]); linha(d, [1140, 190, 1240, 190])
rotulo(d, (860, 166), '(0,N)'); rotulo(d, (1175, 166), '(0,1)')
rel(750, 390, 'registra'); linha(d, [750, 220, 750, 345]); linha(d, [750, 435, 750, 560])
rotulo(d, (760, 232), '(1,1)'); rotulo(d, (760, 530), '(0,N)')
rel(160, 390, 'possui'); linha(d, [700, 220, 700, 300, 160, 300, 160, 345]); linha(d, [160, 435, 160, 560])
rotulo(d, (170, 530), '(0,N)'); rotulo(d, (640, 232), '(1,1)')
rel(1340, 390, 'abre'); linha(d, [1390, 220, 1390, 345]); linha(d, [1340, 435, 1340, 560])
d.line([(1340, 345), (1390, 345)], fill=CINZA, width=3)
rotulo(d, (1400, 232), '(1,1)'); rotulo(d, (1350, 530), '(0,N)')
rel(1045, 590, 'executa'); linha(d, [850, 590, 950, 590]); linha(d, [1140, 590, 1180, 590, 1180, 260, 1280, 260, 1280, 220])
rotulo(d, (860, 566), '(0,N)'); rotulo(d, (1200, 232), '(0,1)')
d.text((60, 700), 'Cardinalidades no formato (mínimo, máximo). Os atributos de cada entidade estão descritos no texto da seção 4.',
       font=f, fill=CINZA)
img.save('modelo-conceitual.png')
print('ok')
