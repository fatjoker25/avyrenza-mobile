package com.avyrenza.mobile.ui.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.avyrenza.mobile.R
import com.avyrenza.mobile.data.repository.AvyrenzaRepository
import com.avyrenza.mobile.ui.common.avyViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUi(
    val servidor: String = "",
    val login: String = "",
    val senha: String = "",
    val enviando: Boolean = false,
    val erro: String? = null,
)

class LoginViewModel(private val repo: AvyrenzaRepository) : ViewModel() {
    private val _ui = MutableStateFlow(LoginUi())
    val ui = _ui.asStateFlow()

    init {
        viewModelScope.launch { _ui.update { it.copy(servidor = repo.servidorSalvo()) } }
    }

    fun servidor(v: String) = _ui.update { it.copy(servidor = v, erro = null) }
    fun login(v: String) = _ui.update { it.copy(login = v, erro = null) }
    fun senha(v: String) = _ui.update { it.copy(senha = v, erro = null) }

    fun entrar(onOk: () -> Unit) {
        val s = _ui.value
        when {
            s.servidor.isBlank() -> return _ui.update { it.copy(erro = "Informe o endereço do servidor.") }
            s.login.isBlank() || s.senha.isBlank() -> return _ui.update { it.copy(erro = "Informe usuário e senha.") }
        }
        _ui.update { it.copy(enviando = true, erro = null) }
        viewModelScope.launch {
            repo.login(s.servidor, s.login, s.senha)
                .onSuccess { _ui.update { it.copy(enviando = false, senha = "") }; onOk() }
                .onFailure { e -> _ui.update { it.copy(enviando = false, erro = e.message) } }
        }
    }
}

@Composable
fun LoginScreen(onLogado: () -> Unit) {
    val vm = avyViewModel { LoginViewModel(it) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    var mostrarServidor by androidx.compose.runtime.remember { mutableStateOf(false) }

    LaunchedEffect(ui.erro) { if (ui.erro?.contains("conexão") == true) mostrarServidor = true }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.height(32.dp))
            Image(painterResource(R.drawable.marca), contentDescription = "Logotipo Avyrenza", modifier = Modifier.size(88.dp))
            Text("Avyrenza", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "Gestão de assistência técnica no seu bolso",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = ui.login, onValueChange = vm::login,
                label = { Text("Usuário") },
                leadingIcon = { Icon(Icons.Filled.Person, null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = ui.senha, onValueChange = vm::senha,
                label = { Text("Senha") },
                leadingIcon = { Icon(Icons.Filled.Lock, null) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { vm.entrar(onLogado) }),
                modifier = Modifier.fillMaxWidth(),
            )

            if (mostrarServidor) {
                OutlinedTextField(
                    value = ui.servidor, onValueChange = vm::servidor,
                    label = { Text("Endereço da API") },
                    supportingText = { Text("Emulador: http://10.0.2.2:3000 · Celular: http://IP-do-computador:3000") },
                    leadingIcon = { Icon(Icons.Filled.Settings, null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                androidx.compose.material3.TextButton(onClick = { mostrarServidor = true }) {
                    Icon(Icons.Filled.Settings, null)
                    Spacer(Modifier.size(6.dp))
                    Text("Servidor: ${ui.servidor}")
                }
            }

            ui.erro?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Button(
                onClick = { vm.entrar(onLogado) },
                enabled = !ui.enviando,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                if (ui.enviando) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Entrar")
                }
            }
        }
    }
}
