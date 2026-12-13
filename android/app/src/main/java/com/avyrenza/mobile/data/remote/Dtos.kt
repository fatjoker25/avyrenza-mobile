package com.avyrenza.mobile.data.remote

// Modelos trafegados em JSON com a Avyrenza API (nomes iguais aos campos do back-end).

data class LoginRequest(val login: String, val senha: String)

data class Usuario(val id: Long, val nome: String, val login: String, val perfil: String)

data class LoginResponse(val token: String, val usuario: Usuario)

data class Cliente(
    val id: Long,
    val nome: String,
    val documento: String?,
    val telefone: String,
    val email: String?,
    val endereco: String?,
    val totalOrdens: Int = 0,
    val criadoEm: String? = null,
)

data class ClienteDetalhe(
    val id: Long,
    val nome: String,
    val documento: String?,
    val telefone: String,
    val email: String?,
    val endereco: String?,
    val totalOrdens: Int = 0,
    val ordens: List<OrdemResumo> = emptyList(),
)

data class ClienteRequest(
    val nome: String,
    val telefone: String,
    val documento: String?,
    val email: String?,
    val endereco: String?,
)

data class OrdemResumo(
    val id: Long,
    val numero: String,
    val clienteId: Long,
    val clienteNome: String,
    val equipamento: String,
    val marca: String?,
    val modelo: String?,
    val defeito: String,
    val prioridade: String,
    val status: String,
    val statusNome: String,
    val statusGrupo: String,
    val encerrada: Boolean,
    val valorCentavos: Long,
    val totalFotos: Int = 0,
    val atualizadoEm: String?,
)

data class StatusOpcao(val code: String, val name: String)

data class HistoricoItem(
    val id: Long,
    val statusDe: String?,
    val statusPara: String,
    val statusParaNome: String,
    val observacao: String?,
    val usuario: String?,
    val criadoEm: String,
)

data class Foto(val id: Long, val legenda: String?, val url: String, val criadoEm: String)

data class OrdemDetalhe(
    val id: Long,
    val numero: String,
    val clienteId: Long,
    val clienteNome: String,
    val clienteTelefone: String?,
    val equipamento: String,
    val marca: String?,
    val modelo: String?,
    val numeroSerie: String?,
    val defeito: String,
    val diagnostico: String?,
    val prioridade: String,
    val status: String,
    val statusNome: String,
    val statusGrupo: String,
    val encerrada: Boolean,
    val valorCentavos: Long,
    val criadoEm: String,
    val atualizadoEm: String,
    val proximosStatus: List<StatusOpcao> = emptyList(),
    val historico: List<HistoricoItem> = emptyList(),
    val fotos: List<Foto> = emptyList(),
)

data class NovaOrdemRequest(
    val clienteId: Long,
    val equipamento: String,
    val marca: String?,
    val modelo: String?,
    val numeroSerie: String?,
    val defeito: String,
    val prioridade: String,
    val valorCentavos: Long,
)

data class AtualizarOrdemRequest(val diagnostico: String?, val valorCentavos: Long, val prioridade: String)

data class MudarStatusRequest(val status: String, val observacao: String?)

data class FotoRequest(val imagemBase64: String, val legenda: String?)

data class Painel(
    val abertas: Int,
    val aguardandoAprovacao: Int,
    val emExecucao: Int,
    val prontas: Int,
    val clientes: Int,
    val recentes: List<OrdemResumo>,
)

data class ErroApi(val erro: String?)
