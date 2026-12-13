package com.avyrenza.mobile.ui.clientes

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.avyrenza.mobile.data.remote.ClienteDetalhe
import com.avyrenza.mobile.data.repository.AvyrenzaRepository
import com.avyrenza.mobile.ui.common.Carregando
import com.avyrenza.mobile.ui.common.ErroComTentarNovamente
import com.avyrenza.mobile.ui.common.UiState
import com.avyrenza.mobile.ui.common.avyViewModel
import com.avyrenza.mobile.ui.ordens.CartaoOrdem
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ClienteDetalheViewModel(private val repo: AvyrenzaRepository, private val id: Long) : ViewModel() {
    private val _estado = MutableStateFlow<UiState<ClienteDetalhe>>(UiState.Carregando)
    val estado = _estado.asStateFlow()
    val mensagens = MutableSharedFlow<String>(extraBufferCapacity = 2)

    fun carregar() {
        if (_estado.value !is UiState.Sucesso) _estado.value = UiState.Carregando
        viewModelScope.launch {
            _estado.value = repo.cliente(id).fold({ UiState.Sucesso(it) }, { UiState.Erro(it.message ?: "Erro") })
        }
    }

    fun excluir(onOk: () -> Unit) = viewModelScope.launch {
        repo.excluirCliente(id).onSuccess { onOk() }.onFailure { mensagens.tryEmit(it.message ?: "Erro") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClienteDetalheScreen(
    id: Long,
    onVoltar: () -> Unit,
    onEditar: () -> Unit,
    onNovaOrdem: () -> Unit,
    onAbrirOrdem: (Long) -> Unit,
) {
    val vm = avyViewModel(key = "cliente-$id") { ClienteDetalheViewModel(it, id) }
    val estado by vm.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var confirmarExclusao by remember { mutableStateOf(false) }

    LifecycleResumeEffect(Unit) { vm.carregar(); onPauseOrDispose { } }
    LaunchedEffect(Unit) { vm.mensagens.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cliente") },
                navigationIcon = { IconButton(onClick = onVoltar) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
                actions = {
                    IconButton(onClick = onEditar) { Icon(Icons.Filled.Edit, "Editar") }
                    IconButton(onClick = { confirmarExclusao = true }) { Icon(Icons.Filled.Delete, "Excluir") }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (val e = estado) {
                UiState.Carregando -> Carregando()
                is UiState.Erro -> ErroComTentarNovamente(e.mensagem, vm::carregar)
                is UiState.Sucesso -> {
                    val c = e.dados
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Card(Modifier.fillMaxWidth(), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Avatar(c.nome)
                                        Spacer(Modifier.width(12.dp))
                                        Text(c.nome, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                                    }
                                    c.documento?.let { Text("CPF/CNPJ: $it") }
                                    Text("Telefone: ${c.telefone}")
                                    c.email?.let { Text("E-mail: $it") }
                                    c.endereco?.let { Text("Endereço: $it") }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                                        OutlinedButton(onClick = {
                                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + c.telefone.filter { it.isDigit() || it == '+' })))
                                        }) { Icon(Icons.Filled.Call, null); Spacer(Modifier.width(6.dp)); Text("Ligar") }
                                        c.email?.let { email ->
                                            OutlinedButton(onClick = {
                                                context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")))
                                            }) { Icon(Icons.Filled.Email, null); Spacer(Modifier.width(6.dp)); Text("E-mail") }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Ordens de serviço (${c.ordens.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Button(onClick = onNovaOrdem) { Icon(Icons.Filled.Add, null); Text("Nova OS") }
                            }
                        }
                        if (c.ordens.isEmpty()) item { Text("Nenhuma OS para este cliente.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        items(c.ordens, key = { it.id }) { CartaoOrdem(it) { onAbrirOrdem(it.id) } }
                    }
                }
            }
        }
    }

    if (confirmarExclusao) {
        AlertDialog(
            onDismissRequest = { confirmarExclusao = false },
            title = { Text("Excluir cliente?") },
            text = { Text("Esta ação não pode ser desfeita. Clientes com ordens de serviço não podem ser excluídos.") },
            confirmButton = { TextButton(onClick = { confirmarExclusao = false; vm.excluir(onVoltar) }) { Text("Excluir") } },
            dismissButton = { TextButton(onClick = { confirmarExclusao = false }) { Text("Cancelar") } },
        )
    }
}
