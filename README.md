# Avyrenza Mobile

Aplicativo Android (Kotlin + Jetpack Compose) do **Avyrenza**, sistema de gestão para assistências técnicas de informática. Esta é a versão móvel e compacta do sistema (sem módulos fiscais/NF-e, PDV e financeiro), voltada ao técnico no balcão e na bancada: abrir ordens de serviço, acompanhar o andamento, registrar diagnóstico/orçamento, fotografar o equipamento e falar com o cliente.

O repositório contém as duas partes do projeto interdisciplinar:

```
backend/   Avyrenza API — REST em Node.js (Express) + SQLite
android/   Aplicativo Android — Kotlin, Jetpack Compose, Retrofit, DataStore, Coil
docs/      documentação (template oficial preenchido), capturas de tela e diagramas
```

**Documentação do Trabalho Interdisciplinar:** [docs/Avyrenza-Trabalho-Interdisciplinar.pdf](docs/Avyrenza-Trabalho-Interdisciplinar.pdf) (template oficial, seções 1 a 12). Scripts SQL em `backend/sql/`.

<p>
  <img src="docs/screenshots/01-login.png" width="180">
  <img src="docs/screenshots/03-painel.png" width="180">
  <img src="docs/screenshots/04-ordens.png" width="180">
  <img src="docs/screenshots/06-os-detalhe.png" width="180">
</p>

## Funcionalidades (requisitos funcionais atendidos)

| RF | Descrição | Tela |
|---|---|---|
| RF01 | Autenticação de usuário com token (sessão mantida no aparelho) | Login |
| RF02 | Painel com indicadores das OS (abertas, aguardando aprovação, em execução, prontas) | Painel |
| RF03 | Cadastrar, editar, consultar, buscar e excluir clientes | Clientes |
| RF04 | Abrir ordem de serviço com cliente, equipamento, defeito e prioridade | Nova OS |
| RF05 | Listar e buscar OS com filtro (abertas / encerradas / todas) | Ordens |
| RF06 | Alterar status da OS respeitando o fluxo permitido, com histórico | Detalhe da OS |
| RF07 | Registrar diagnóstico técnico e valor do orçamento | Detalhe da OS |
| RF08 | Anexar fotos do equipamento pela **câmera** ou galeria | Detalhe da OS |
| RF09 | Ligar / enviar e-mail para o cliente a partir da OS | Detalhe da OS / Cliente |

Regras de negócio validadas na API: número da OS sequencial (`OS-AAAA-00001`), transições de status permitidas (mesmo fluxo do Avyrenza desktop), orçamento obrigatório antes de "Aguardando aprovação", OS encerrada não pode ser alterada, cliente com OS não pode ser excluído.

## Como executar

### 1. API (back-end)

Requisitos: **Node.js 22.13 ou superior** (usa o SQLite nativo `node:sqlite`).

```bash
cd backend
npm install
npm start
```

A API sobe na porta **3000** e cria o banco `backend/data/avyrenza.db` com dados de demonstração na primeira execução. O terminal mostra os endereços para o emulador e para celulares na mesma rede.

Usuários de demonstração:

| Usuário | Senha | Perfil |
|---|---|---|
| `admin` | `admin123` | Administrador |
| `tecnico` | `tecnico123` | Técnico |

Testes automatizados da API: `npm test`.

### 2. Aplicativo Android

Requisitos: Android Studio (Ladybug ou mais recente) com JDK 17 e SDK 35. Abra a pasta `android/` no Android Studio e execute em um emulador ou celular (Android 8.0+). Pela linha de comando:

```bash
cd android
./gradlew assembleDebug
# APK: android/app/build/outputs/apk/debug/app-debug.apk
```

### 3. Configurar o acesso à API

Na tela de login toque em **Servidor** e informe o endereço da API:

- **Emulador Android:** `http://10.0.2.2:3000` (padrão — `10.0.2.2` é o computador visto de dentro do emulador)
- **Celular físico:** `http://IP-DO-COMPUTADOR:3000` (celular e computador na mesma rede Wi-Fi; o IP aparece no terminal ao iniciar a API). Libere a porta 3000 no firewall se necessário.

O endereço fica salvo no aparelho.

## Endpoints da API

Todas as rotas, exceto `/api/info` e `/api/auth/login`, exigem o cabeçalho `Authorization: Bearer <token>`. Erros retornam JSON `{ "erro": "mensagem" }` com o código HTTP adequado (400 validação, 401 não autenticado, 404 não encontrado, 409 conflito de regra de negócio).

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/info` | Situação da API |
| POST | `/api/auth/login` | Login `{login, senha}` → `{token, usuario}` |
| POST | `/api/auth/logout` | Encerra a sessão |
| GET | `/api/auth/me` | Usuário logado |
| GET | `/api/painel` | Indicadores + OS recentes |
| GET | `/api/status` | Status e transições permitidas |
| GET | `/api/clientes?busca=` | Lista/busca clientes |
| GET | `/api/clientes/{id}` | Cliente + suas OS |
| POST | `/api/clientes` | Cadastra cliente |
| PUT | `/api/clientes/{id}` | Atualiza cliente |
| DELETE | `/api/clientes/{id}` | Exclui cliente (sem OS) |
| GET | `/api/ordens?busca=&situacao=abertas\|encerradas` | Lista/busca OS |
| GET | `/api/ordens/{id}` | Detalhe com histórico, fotos e próximos status |
| POST | `/api/ordens` | Abre OS |
| PUT | `/api/ordens/{id}` | Atualiza diagnóstico, valor e prioridade |
| POST | `/api/ordens/{id}/status` | Muda status `{status, observacao}` |
| POST | `/api/ordens/{id}/fotos` | Envia foto `{imagemBase64}` (JPEG/PNG, até 5 MB) |
| GET | `/api/fotos/{id}` | Imagem da foto |

## Arquitetura do aplicativo

```
com.avyrenza.mobile
├── AvyrenzaApp.kt            Application: cria o repositório (injeção manual)
├── MainActivity.kt           restaura a sessão e abre a navegação
├── data
│   ├── remote                Retrofit: AvyrenzaApi (endpoints), ApiClient (OkHttp + token), Dtos
│   ├── local                 SessionStore (DataStore: servidor, token, usuário)
│   └── repository            AvyrenzaRepository: chamadas + tradução de erros em mensagens
└── ui
    ├── navigation            NavHost, rotas e barra inferior
    ├── common                estados (Carregando/Sucesso/Erro), componentes e formatação
    ├── theme                 cores da marca, tema claro/escuro
    ├── login | painel | ordens | clientes   telas (Composable) + ViewModel de cada uma
```

Padrão **MVVM**: cada tela observa um `StateFlow` do seu `ViewModel`; o `ViewModel` chama o repositório em corrotinas; o repositório é a única camada que conhece a API e o DataStore.

**Persistência:** os dados do negócio ficam no back-end (SQLite no servidor); no aparelho, o DataStore guarda o endereço do servidor e o token, permitindo reabrir o app já autenticado. As fotos ficam em `backend/data/fotos`.

**Recurso do dispositivo:** câmera (`ActivityResultContracts.TakePicture` + `FileProvider`) para fotografar o equipamento na entrada, com correção de rotação EXIF e compressão para JPEG ≤ 1280 px antes do envio; também discador (`ACTION_DIAL`) e e-mail (`ACTION_SENDTO`) para contato com o cliente.

## Tecnologias

Kotlin 2.0 · Jetpack Compose (Material 3) · Navigation Compose · ViewModel + StateFlow · Coroutines · Retrofit 2 + Gson · OkHttp · DataStore Preferences · Coil · Node.js 22 · Express 4 · SQLite (`node:sqlite`) · `node:test`.
