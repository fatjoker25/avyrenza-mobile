package com.avyrenza.mobile.ui.clientes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.avyrenza.mobile.data.remote.ClienteRequest
import com.avyrenza.mobile.data.repository.AvyrenzaRepository
import com.avyrenza.mobile.ui.common.Carregando
import com.avyrenza.mobile.ui.common.avyViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ClienteFormUi(
    val carregando: Boolean = false,
    val nome: String = "",
    val telefone: String = "",
    val documento: String = "",
    val email: String = "",
    val endereco: String = "",
    val enviando: Boolean = false,
    val erros: Map<String, String> = emptyMap(),
    val erroGeral: String? = null,
)

class ClienteFormViewModel(private val repo: AvyrenzaRepository, private val id: Long?) : ViewModel() {
    private val _ui = MutableStateFlow(ClienteFormUi(carregando = id != null))
    val ui = _ui.asStateFlow()

    init {
        if (id != null) viewModelScope.launch {
            repo.cliente(id).onSuccess { c ->
                _ui.value = ClienteFormUi(
                    nome = c.nome, telefone = c.telefone, documento = c.documento ?: "",
                    email = c.email ?: "", endereco = c.endereco ?: "",
                )
            }.onFailure { e -> _ui.update { it.copy(carregando = false, erroGeral = e.message) } }
        }
    }

    fun alterar(f: (ClienteFormUi) -> ClienteFormUi) = _ui.update { f(it).copy(erros = emptyMap(), erroGeral = null) }

    /** Validação local antes de enviar (a API valida novamente). */
    private fun validar(s: ClienteFormUi): Map<String, String> = buildMap {
        if (s.nome.trim().length < 3) put("nome", "Informe o nome completo")
        if (s.telefone.count { it.isDigit() } < 10) put("telefone", "Telefone com DDD (mín. 10 dígitos)")
        if (s.email.isNotBlank() && !android.util.Patterns.EMAIL_ADDRESS.matcher(s.email.trim()).matches()) put("email", "E-mail inválido")
        val digitos = s.documento.count { it.isDigit() }
        if (s.documento.isNotBlank() && digitos != 11 && digitos != 14) put("documento", "CPF (11) ou CNPJ (14 dígitos)")
    }

    fun salvar(onSalvo: (Long) -> Unit) {
        val s = _ui.value
        val erros = validar(s)
        if (erros.isNotEmpty()) return _ui.update { it.copy(erros = erros) }
        _ui.update { it.copy(enviando = true) }
        viewModelScope.launch {
            repo.salvarCliente(
                id,
                ClienteRequest(
                    nome = s.nome.trim(),
                    telefone = s.telefone.trim(),
                    documento = s.documento.trim().ifBlank { null },
                    email = s.email.trim().ifBlank { null },
                    endereco = s.endereco.trim().ifBlank { null },
                ),
            ).onSuccess { onSalvo(it.id) }
                .onFailure { e -> _ui.update { it.copy(enviando = false, erroGeral = e.message) } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClienteFormScreen(id: Long?, onVoltar: () -> Unit, onSalvo: (Long) -> Unit) {
    val vm = avyViewModel(key = "cliente-form-$id") { ClienteFormViewModel(it, id) }
    val ui by vm.ui.collectAsStateWithLifecycle()

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(if (id == null) "Novo cliente" else "Editar cliente") },
            navigationIcon = { IconButton(onClick = onVoltar) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
        )
    }) { pad ->
        if (ui.carregando) {
            Column(Modifier.padding(pad)) { Carregando() }
            return@Scaffold
        }
        Column(
            Modifier.padding(pad).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CampoTexto("Nome *", ui.nome, ui.erros["nome"], KeyboardOptions(capitalization = KeyboardCapitalization.Words)) { v -> vm.alterar { it.copy(nome = v) } }
            CampoTexto("Telefone (com DDD) *", ui.telefone, ui.erros["telefone"], KeyboardOptions(keyboardType = KeyboardType.Phone)) { v -> vm.alterar { it.copy(telefone = v) } }
            CampoTexto("CPF ou CNPJ", ui.documento, ui.erros["documento"], KeyboardOptions(keyboardType = KeyboardType.Number)) { v -> vm.alterar { it.copy(documento = v) } }
            CampoTexto("E-mail", ui.email, ui.erros["email"], KeyboardOptions(keyboardType = KeyboardType.Email)) { v -> vm.alterar { it.copy(email = v) } }
            CampoTexto("Endereço", ui.endereco, null, KeyboardOptions(capitalization = KeyboardCapitalization.Words)) { v -> vm.alterar { it.copy(endereco = v) } }

            ui.erroGeral?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Button(onClick = { vm.salvar(onSalvo) }, enabled = !ui.enviando, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                if (ui.enviando) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                else Text("Salvar")
            }
        }
    }
}

@Composable
private fun CampoTexto(rotulo: String, valor: String, erro: String?, teclado: KeyboardOptions, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = valor, onValueChange = onChange,
        label = { Text(rotulo) },
        isError = erro != null,
        supportingText = erro?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = teclado,
        modifier = Modifier.fillMaxWidth(),
    )
}
