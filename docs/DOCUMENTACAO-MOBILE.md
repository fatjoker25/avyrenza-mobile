# Seções Mobile para o template do Trabalho Interdisciplinar

> Texto pronto para copiar para as seções 9 a 12 do template oficial (AVA). As figuras estão em `docs/screenshots/`. Revisem e ajustem a redação para a voz do grupo — o professor fará perguntas individuais sobre o código.

---

## 9. Protótipos das Interfaces do Aplicativo Mobile

O aplicativo **Avyrenza Mobile** é a versão móvel do sistema Avyrenza para assistências técnicas de informática. Foi pensado para o técnico no balcão e na bancada, priorizando os fluxos de atendimento: abrir ordem de serviço (OS), acompanhar o andamento, registrar diagnóstico/orçamento, fotografar o equipamento e contatar o cliente. Módulos administrativos do desktop (fiscal/NF-e, PDV, financeiro, estoque) não fazem parte da versão móvel.

### Mapa de navegação

```
Login ──► [Barra inferior: Painel | Ordens | Clientes]
             │           │             │
             │           ├─► Nova OS ──┼─► Novo cliente (atalho) ──► volta para Nova OS com o cliente selecionado
             │           │             │
             └──────────►├─► Detalhe da OS ─► Mudar status (diálogo) / Orçamento (diálogo) / Câmera / Galeria / Ligar
                                       ├─► Detalhe do cliente ─► Editar / Excluir / Ligar / E-mail / Nova OS para o cliente
                                       └─► Novo cliente
```

### Telas

Figuras marcadas com *(capturar)* devem ser tiradas no celular durante o teste final (foto da OS anexada, diálogos de status/orçamento e tela de erro com a API desligada) — o emulador do computador de desenvolvimento não tinha memória suficiente para essas capturas.


| Figura | Tela | Elementos e ações |
|---|---|---|
| `01-login.png` | **Login** | Logotipo, campos usuário e senha, botão Entrar com indicador de carregamento, atalho "Servidor" para configurar o endereço da API. Mensagem de erro em vermelho abaixo dos campos. |
| `03-painel.png` | **Painel** | Saudação ao usuário, 4 indicadores coloridos (OS abertas, aguardando aprovação, em execução, prontas para retirada) e lista das últimas OS movimentadas. Puxar para baixo atualiza. Botão Sair na barra superior. |
| `04-ordens.png` | **Ordens de serviço** | Campo de busca (número, cliente, equipamento), filtros Abertas/Encerradas/Todas, cartões com número, status colorido, cliente, equipamento, defeito, prioridade, quantidade de fotos e valor. Botão flutuante "Nova OS". |
| `05-nova-os-cliente.png` | **Nova OS** | Seleção de cliente com busca (lista suspensa), atalho para cadastrar cliente, chips de tipo de equipamento, marca, modelo, nº de série, defeito relatado, prioridade e valor estimado. |
| `06-os-detalhe.png` | **Detalhe da OS** | Status e prioridade, cliente com botão Ligar, dados do equipamento, defeito, diagnóstico, valor e data de entrada. Botões Mudar status e Orçamento, galeria de fotos com botões Câmera e Galeria, linha do tempo do histórico. |
| `08-mudar-status.png` (*capturar*) | **Mudar status** (diálogo) | Mostra o status atual e somente os próximos status permitidos pela regra de negócio, campo de observação. |
| `09-orcamento.png` (*capturar*) | **Diagnóstico e orçamento** (diálogo) | Diagnóstico técnico, valor em R$ com validação e prioridade. |
| `10-clientes.png` | **Clientes** | Busca por nome/telefone/CPF-CNPJ, cartões com iniciais, telefone e quantidade de OS. Botão "Novo cliente". |
| `11-cliente-validacao.png` | **Cadastro de cliente** | Nome, telefone, CPF/CNPJ, e-mail e endereço, com mensagens de erro em cada campo. |
| `12-cliente-detalhe.png` | **Detalhe do cliente** | Dados de contato, botões Ligar e E-mail, OS do cliente e botão Nova OS; ações Editar e Excluir. |
| `13-erro-sem-conexao.png` (*capturar*) | **Estado de erro** | Ícone, mensagem explicativa e botão "Tentar novamente" quando a API não responde. |

---

## 10. Experiência do Usuário (UX) e Decisões de Interface

| Princípio | Como foi aplicado | Evidência |
|---|---|---|
| **Visibilidade do estado do sistema** (Nielsen 1) | Toda tela que depende da API tem três estados: *carregando* (indicador circular), *sucesso* e *erro* (mensagem + "Tentar novamente"). Botões de envio exibem progresso e ficam desabilitados durante a requisição, evitando duplo envio. Ações concluídas geram *snackbar* ("Status atualizado", "Foto enviada"). | `UiState` em `ui/common/Components.kt`; figuras 01, 07, 13 |
| **Correspondência com o mundo real** (Nielsen 2) | Vocabulário da assistência técnica (OS, defeito relatado, diagnóstico, orçamento, pronto para retirada). Valores em R$ no formato brasileiro e datas dd/MM/aaaa no fuso do aparelho. | `formatarCentavos`, `formatarData` |
| **Prevenção de erros** (Nielsen 5) | O diálogo de status lista apenas as transições permitidas; botões ficam desabilitados em OS encerradas; exclusão de cliente pede confirmação; teclado numérico/telefone/e-mail conforme o campo; validação local antes do envio (nome, telefone com DDD, CPF/CNPJ, e-mail). | Figuras 08, 11 |
| **Reconhecer em vez de lembrar** (Nielsen 6) | Seleção de cliente por busca na lista, chips para equipamento e prioridade, status com cor por etapa (entrada cinza, diagnóstico azul, aprovação âmbar, execução roxo, saída verde). | Figuras 04, 05 |
| **Mensagens de erro claras** (Nielsen 9) | Erros HTTP são convertidos em mensagens em português vindas da própria API (ex.: "Informe o valor do orçamento antes de enviar para aprovação"). Falha de rede gera "Sem conexão com o servidor. Verifique o endereço da API e a rede." | `AvyrenzaRepository.chamar()`; figura 13 |
| **Consistência e padrões** | Material Design 3, barra inferior com 3 destinos principais, botão flutuante para a ação primária de cada lista, botão Voltar no topo das telas internas. Cores da marca Avyrenza (azul #005BFB) iguais às do desktop; tema claro e escuro automáticos. | `ui/theme/Theme.kt` |
| **Eficiência de uso** | Busca com atraso de 350 ms (não dispara uma requisição por tecla), puxar para atualizar, atalho "Novo cliente" dentro da Nova OS que retorna já com o cliente selecionado, ligação direta para o cliente a partir da OS. | `OrdensViewModel.buscar` |
| **Acessibilidade** | Ícones com `contentDescription`, alvos de toque ≥ 48 dp, textos com contraste adequado, suporte ao tamanho de fonte do sistema. | — |

**Decisões de escopo:** priorizamos a qualidade dos fluxos principais do técnico em vez da quantidade de telas. Por isso a versão móvel não traz os módulos fiscal, PDV, estoque e financeiro do Avyrenza desktop.

---

## 11. Integração do Aplicativo Mobile com a API Back-End

### 11.1 Tecnologias

- **Back-end (Avyrenza API):** Node.js 22, Express 4, SQLite (módulo nativo `node:sqlite`), senhas com `scrypt` + sal, autenticação por token Bearer (sessões de 7 dias guardadas no banco), testes com `node:test`.
- **App:** Retrofit 2 (definição dos endpoints como interface Kotlin), conversor Gson (JSON ↔ data classes), OkHttp (interceptores de endereço e autenticação, timeout, log), Kotlin Coroutines (`suspend`), DataStore (sessão), Coil (imagens com cabeçalho de autenticação).

### 11.2 Endpoints consumidos

| Método | Endpoint | Envia | Recebe | Tela |
|---|---|---|---|---|
| POST | `/api/auth/login` | `{login, senha}` | `{token, usuario{id,nome,login,perfil}}` | Login |
| POST | `/api/auth/logout` | — | 204 | Sair |
| GET | `/api/painel` | — | contadores + `recentes[]` | Painel |
| GET | `/api/clientes?busca=` | query | `Cliente[]` | Clientes, Nova OS |
| GET | `/api/clientes/{id}` | — | cliente + `ordens[]` | Detalhe do cliente |
| POST | `/api/clientes` | `{nome, telefone, documento, email, endereco}` | cliente criado (201) | Novo cliente |
| PUT | `/api/clientes/{id}` | idem | cliente atualizado | Editar cliente |
| DELETE | `/api/clientes/{id}` | — | 204 ou 409 | Detalhe do cliente |
| GET | `/api/ordens?busca=&situacao=` | query | `OrdemResumo[]` | Ordens |
| GET | `/api/ordens/{id}` | — | OS + `historico[]`, `fotos[]`, `proximosStatus[]` | Detalhe da OS |
| POST | `/api/ordens` | `{clienteId, equipamento, marca, modelo, numeroSerie, defeito, prioridade, valorCentavos}` | OS criada (201) | Nova OS |
| PUT | `/api/ordens/{id}` | `{diagnostico, valorCentavos, prioridade}` | OS atualizada | Orçamento |
| POST | `/api/ordens/{id}/status` | `{status, observacao}` | OS atualizada ou 409 | Mudar status |
| POST | `/api/ordens/{id}/fotos` | `{imagemBase64}` | OS com a nova foto (201) | Câmera/Galeria |
| GET | `/api/fotos/{id}` | — | imagem JPEG/PNG | Detalhe da OS |

Valores monetários trafegam em **centavos (inteiro)** para evitar erros de arredondamento de ponto flutuante.

### 11.3 Explicação do código

**Definição dos endpoints (Retrofit)** — `data/remote/AvyrenzaApi.kt`:

```kotlin
@POST("api/ordens/{id}/status")
suspend fun mudarStatus(@Path("id") id: Long, @Body body: MudarStatusRequest): OrdemDetalhe
```

O Retrofit gera a implementação: serializa `MudarStatusRequest` em JSON, faz o POST e converte a resposta em `OrdemDetalhe`. Por ser `suspend`, a chamada não bloqueia a thread principal.

**Endereço configurável e token** — `data/remote/ApiClient.kt`: o endereço da API é informado pelo usuário no login, então um interceptor do OkHttp troca esquema/host/porta de cada requisição pelo servidor salvo e adiciona `Authorization: Bearer <token>`.

**Tratamento de erros** — `data/repository/AvyrenzaRepository.kt`:

```kotlin
private suspend fun <T> chamar(bloco: suspend () -> T): Result<T> = try {
    Result.success(bloco())
} catch (e: HttpException) {          // 4xx/5xx: lê {"erro": "..."} enviado pela API
    ...; if (e.code() == 401) { limpa a sessão e emite sessaoExpirada }
} catch (e: IOException) {            // sem rede / servidor desligado
    Result.failure(AppException("Sem conexão com o servidor..."))
}
```

Todas as chamadas passam por `chamar`, então as telas recebem sempre um `Result` com mensagem pronta para exibir. Um 401 (token expirado) leva o usuário de volta ao login automaticamente.

**Estados da tela (MVVM)** — exemplo em `OrdemDetalheViewModel`:

```kotlin
_estado.value = repo.ordem(id).fold({ UiState.Sucesso(it) }, { UiState.Erro(it.message ?: "Erro") })
```

A tela observa `estado` com `collectAsStateWithLifecycle()` e desenha `Carregando()`, o conteúdo ou `ErroComTentarNovamente()`.

**Envio de foto** — `ui/ordens/FotoUtil.kt`: a câmera grava no arquivo indicado pelo `FileProvider`; o app reduz a imagem para no máximo 1280 px, corrige a rotação pelo EXIF, comprime em JPEG 80 % e envia em Base64. No servidor, a API confere os bytes iniciais (assinatura JPEG/PNG) e o tamanho (≤ 5 MB) antes de gravar.

**Regras de negócio no servidor** — `backend/src/app.js`: a transição de status é validada com `canTransition(de, para)` (409 se inválida), a OS não pode ir para "Aguardando aprovação" sem valor, e status + histórico são gravados na mesma transação (`BEGIN/COMMIT`).

### 11.4 Persistência

- **Servidor:** SQLite com as tabelas `usuarios`, `sessoes`, `clientes`, `ordens`, `historico`, `fotos` (chaves estrangeiras ativas, índices por status e cliente). As imagens ficam em `backend/data/fotos`.
- **Aparelho:** DataStore Preferences guarda endereço do servidor, token e nome do usuário; ao reabrir o app a sessão é restaurada sem novo login.

### 11.5 Evidências de funcionamento

- `npm test` no back-end: 6 testes passando (login, rota protegida sem token → 401, validação e cadastro de cliente, abertura de OS, transição inválida → 409, orçamento obrigatório → 409, envio de foto, bloqueio de exclusão, painel).
- Fluxo executado no emulador Android 14 contra a API real (log do servidor mostra `POST /api/auth/login`, `POST /api/ordens`, `POST /api/ordens/5/status`, `PUT /api/ordens/5`, `POST /api/ordens/5/fotos`): login com senha errada recusado, login válido, painel com dados reais, criação da OS-2026-00005, foto tirada pela câmera e exibida, status "Recebido → Em diagnóstico" com histórico, orçamento de R$ 320,00, cadastro de cliente com validação, app reaberto já autenticado.
- Capturas em `docs/screenshots/`.

---

## 12. Uso de Inteligência Artificial e Domínio Técnico

> **Preencham com a experiência real do grupo.** Sugestão de estrutura:

**Ferramentas utilizadas:** Claude (Anthropic) — assistente de programação.

**Finalidades:**
- Estruturar o projeto Android (Gradle, dependências do Compose, Retrofit e DataStore).
- Gerar a primeira versão das telas e da API REST a partir do modelo de dados do Avyrenza desktop.
- Revisar tratamento de erros e estados de carregamento.
- Redigir o README e rascunhar esta documentação.

**Exemplos de prompts relevantes:**
1. "Use o Avyrenza que já estamos fazendo e faça uma versão mobile em Kotlin com Jetpack Compose, mais compacta, sem NF-e, consumindo a API do back-end."
2. "Como tratar no Retrofit a diferença entre erro de rede e erro HTTP e mostrar a mensagem que a API devolve?"
3. "Como tirar uma foto com a câmera no Compose e enviar para a API sem estourar o limite de tamanho?"

**Situações de correção/adaptação da resposta da IA** (descrevam as que vocês viveram; exemplos ocorridos durante o desenvolvimento):
- **Câmera derrubando o emulador:** o emulador era encerrado ao abrir a câmera. Investigamos o log do sistema e descobrimos que o `earlyoom` matava o processo por falta de memória; a solução foi iniciar o emulador com câmera simulada simples (`-camera-back emulated`) e menos RAM.
- **Cores dos cartões:** o tema gerado usava as cores padrão do Material 3 (tom lilás) nos cartões. Ajustamos `surfaceContainer*` no `Theme.kt` para os neutros da marca Avyrenza.
- **Automação de testes de interface:** o botão flutuante "Nova OS" não aparecia no dump de acessibilidade usado para testar; o teste foi adaptado para tocar por coordenadas.
- **Fotos muito grandes:** a primeira ideia era enviar a foto original; adicionamos redução para 1280 px, correção de rotação EXIF e compressão JPEG, e no servidor validação do tipo pelos bytes iniciais.

**Domínio técnico:** cada integrante deve saber explicar: o caminho de uma requisição (Tela → ViewModel → Repository → Retrofit/OkHttp → Express → SQLite), por que o valor é guardado em centavos, como a regra de transição de status é validada no servidor, como o token é salvo e enviado, e como o app trata 401, 409 e falta de conexão.
