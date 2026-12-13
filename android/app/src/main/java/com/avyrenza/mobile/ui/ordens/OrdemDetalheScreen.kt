package com.avyrenza.mobile.ui.ordens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.avyrenza.mobile.data.remote.AtualizarOrdemRequest
import com.avyrenza.mobile.data.remote.OrdemDetalhe
import com.avyrenza.mobile.data.repository.AvyrenzaRepository
import com.avyrenza.mobile.ui.common.Carregando
import com.avyrenza.mobile.ui.common.ErroComTentarNovamente
import com.avyrenza.mobile.ui.common.EtiquetaPrioridade
import com.avyrenza.mobile.ui.common.EtiquetaStatus
import com.avyrenza.mobile.ui.common.PRIORIDADES
import com.avyrenza.mobile.ui.common.UiState
import com.avyrenza.mobile.ui.common.avyViewModel
import com.avyrenza.mobile.ui.common.centavosParaTexto
import com.avyrenza.mobile.ui.common.formatarCentavos
import com.avyrenza.mobile.ui.common.formatarData
import com.avyrenza.mobile.ui.common.lerValorEmCentavos
import com.avyrenza.mobile.ui.common.nomePrioridade
import com.avyrenza.mobile.ui.theme.corDoGrupo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class OrdemDetalheViewModel(private val repo: AvyrenzaRepository, private val id: Long) : ViewModel() {
    private val _estado = MutableStateFlow<UiState<OrdemDetalhe>>(UiState.Carregando)
    val estado = _estado.asStateFlow()
    private val _ocupado = MutableStateFlow(false)
    val ocupado = _ocupado.asStateFlow()
    val mensagens = MutableSharedFlow<String>(extraBufferCapacity = 4)

    init { carregar() }

    fun carregar() {
        _estado.value = UiState.Carregando
        viewModelScope.launch {
            _estado.value = repo.ordem(id).fold({ UiState.Sucesso(it) }, { UiState.Erro(it.message ?: "Erro") })
        }
    }

    private fun executar(sucesso: String, acao: suspend () -> Result<OrdemDetalhe>) {
        if (_ocupado.value) return
        _ocupado.value = true
        viewModelScope.launch {
            acao()
                .onSuccess { _estado.value = UiState.Sucesso(it); mensagens.tryEmit(sucesso) }
                .onFailure { mensagens.tryEmit(it.message ?: "Erro") }
            _ocupado.value = false
        }
    }

    fun mudarStatus(status: String, obs: String) =
        executar("Status atualizado") { repo.mudarStatus(id, status, obs) }

    fun salvarOrcamento(diagnostico: String, valorCentavos: Long, prioridade: String) =
        executar("Orçamento salvo") { repo.atualizarOrdem(id, AtualizarOrdemRequest(diagnostico, valorCentavos, prioridade)) }

    fun enviarFoto(context: Context, uri: Uri) = executar("Foto enviada") {
        val base64 = try {
            withContext(Dispatchers.Default) { FotoUtil.prepararBase64(context, uri) }
        } catch (e: Exception) {
            return@executar Result.failure(Exception("Não foi possível ler a imagem."))
        }
        repo.enviarFoto(id, base64)
    }

    fun urlFoto(caminho: String) = repo.urlFoto(caminho)
    val token get() = repo.token
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdemDetalheScreen(id: Long, onVoltar: () -> Unit) {
    val vm = avyViewModel(key = "ordem-$id") { OrdemDetalheViewModel(it, id) }
    val estado by vm.estado.collectAsStateWithLifecycle()
    val ocupado by vm.ocupado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val escopo = rememberCoroutineScope()

    var dialogoStatus by remember { mutableStateOf(false) }
    var dialogoOrcamento by remember { mutableStateOf(false) }
    var uriPendente by rememberSaveable { mutableStateOf<Uri?>(null) }

    LaunchedEffect(Unit) { vm.mensagens.collect { snackbar.showSnackbar(it) } }

    // Recurso do dispositivo: câmera (app de câmera do sistema grava no arquivo do FileProvider).
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = uriPendente
        if (ok && uri != null) vm.enviarFoto(context, uri)
        else escopo.launch { snackbar.showSnackbar("Foto cancelada") }
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.enviarFoto(context, uri)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text((estado as? UiState.Sucesso)?.dados?.numero ?: "Ordem de serviço") },
                navigationIcon = { IconButton(onClick = onVoltar) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
                actions = { IconButton(onClick = vm::carregar) { Icon(Icons.Filled.Refresh, "Atualizar") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (val e = estado) {
                UiState.Carregando -> Carregando()
                is UiState.Erro -> ErroComTentarNovamente(e.mensagem, vm::carregar)
                is UiState.Sucesso -> {
                    val o = e.dados
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item { CabecalhoOrdem(o, context) }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { dialogoStatus = true },
                                    enabled = !o.encerrada && o.proximosStatus.isNotEmpty() && !ocupado,
                                    modifier = Modifier.weight(1f),
                                ) { Text("Mudar status") }
                                OutlinedButton(
                                    onClick = { dialogoOrcamento = true },
                                    enabled = !o.encerrada && !ocupado,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.Edit, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Orçamento")
                                }
                            }
                        }
                        item { SecaoFotos(o, vm, ocupado, onCamera = {
                            val uri = FotoUtil.novaUriTemporaria(context)
                            uriPendente = uri
                            camera.launch(uri)
                        }, onGaleria = {
                            galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) }
                        item { Text("Histórico", style = MaterialTheme.typography.titleMedium) }
                        items(o.historico, key = { it.id }) { h ->
                            Row(verticalAlignment = Alignment.Top) {
                                Box(
                                    Modifier.padding(top = 6.dp).size(10.dp).clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(h.statusParaNome, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${formatarData(h.criadoEm)} · ${h.usuario ?: "—"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    h.observacao?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                                }
                            }
                        }
                    }
                    if (dialogoStatus) DialogoStatus(o, onFechar = { dialogoStatus = false }) { s, obs ->
                        dialogoStatus = false
                        vm.mudarStatus(s, obs)
                    }
                    if (dialogoOrcamento) DialogoOrcamento(o, onFechar = { dialogoOrcamento = false }) { d, v, p ->
                        dialogoOrcamento = false
                        vm.salvarOrcamento(d, v, p)
                    }
                }
            }
            if (ocupado) CircularProgressIndicator(Modifier.align(Alignment.Center))
        }
    }
}

@Composable
private fun CabecalhoOrdem(o: OrdemDetalhe, context: Context) {
    Card(Modifier.fillMaxWidth(), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EtiquetaStatus(o.statusNome, o.statusGrupo)
                Spacer(Modifier.width(8.dp))
                EtiquetaPrioridade(o.prioridade)
            }
            Text(o.clienteNome, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            o.clienteTelefone?.let { tel ->
                // Recurso do dispositivo: abre o discador já com o número do cliente.
                TextButton(onClick = {
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + tel.filter { it.isDigit() || it == '+' })))
                }, contentPadding = PaddingValues(0.dp)) {
                    Icon(Icons.Filled.Call, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ligar: $tel")
                }
            }
            HorizontalDivider()
            Campo("Equipamento", listOfNotNull(o.equipamento, o.marca, o.modelo).joinToString(" · "))
            o.numeroSerie?.let { Campo("Nº de série", it) }
            Campo("Defeito relatado", o.defeito)
            Campo("Diagnóstico", o.diagnostico ?: "Ainda não informado")
            Campo("Valor do orçamento", if (o.valorCentavos > 0) formatarCentavos(o.valorCentavos) else "Não definido")
            Campo("Entrada", formatarData(o.criadoEm))
        }
    }
}

@Composable
private fun Campo(rotulo: String, valor: String) {
    Column {
        Text(rotulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SecaoFotos(o: OrdemDetalhe, vm: OrdemDetalheViewModel, ocupado: Boolean, onCamera: () -> Unit, onGaleria: () -> Unit) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Fotos do equipamento (${o.fotos.size})", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onGaleria, enabled = !ocupado && !o.encerrada) { Text("Galeria") }
            Button(onClick = onCamera, enabled = !ocupado && !o.encerrada) {
                Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Câmera")
            }
        }
        if (o.fotos.isEmpty()) {
            Text(
                "Registre o estado do aparelho na entrada (riscos, tela, lacres).",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(o.fotos, key = { it.id }) { f ->
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(vm.urlFoto(f.url))
                            .addHeader("Authorization", "Bearer ${vm.token}")
                            .crossfade(true)
                            .build(),
                        contentDescription = "Foto da OS",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(120.dp).clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogoStatus(o: OrdemDetalhe, onFechar: () -> Unit, onConfirmar: (String, String) -> Unit) {
    var escolhido by remember { mutableStateOf(o.proximosStatus.firstOrNull()?.code) }
    var obs by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onFechar,
        title = { Text("Mudar status") },
        text = {
            Column {
                Text("Atual: ${o.statusNome}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                o.proximosStatus.forEach { s ->
                    Row(
                        Modifier.fillMaxWidth().selectable(escolhido == s.code) { escolhido = s.code },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = escolhido == s.code, onClick = { escolhido = s.code })
                        Text(s.name)
                    }
                }
                OutlinedTextField(obs, { obs = it }, label = { Text("Observação (opcional)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = { escolhido?.let { onConfirmar(it, obs) } }, enabled = escolhido != null) { Text("Confirmar") }
        },
        dismissButton = { TextButton(onClick = onFechar) { Text("Cancelar") } },
    )
}

@Composable
private fun DialogoOrcamento(o: OrdemDetalhe, onFechar: () -> Unit, onSalvar: (String, Long, String) -> Unit) {
    var diag by remember { mutableStateOf(o.diagnostico ?: "") }
    var valor by remember { mutableStateOf(centavosParaTexto(o.valorCentavos)) }
    var prioridade by remember { mutableStateOf(o.prioridade) }
    val centavos = lerValorEmCentavos(valor)
    AlertDialog(
        onDismissRequest = onFechar,
        title = { Text("Diagnóstico e orçamento") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(diag, { diag = it }, label = { Text("Diagnóstico técnico") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    valor, { valor = it },
                    label = { Text("Valor (R$)") },
                    isError = centavos == null,
                    supportingText = { if (centavos == null) Text("Valor inválido") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Prioridade", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    PRIORIDADES.forEach { p ->
                        val sel = p == prioridade
                        Text(
                            nomePrioridade(p),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (sel) corDoGrupo("diagnostico") else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { prioridade = p }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { centavos?.let { onSalvar(diag, it, prioridade) } }, enabled = centavos != null) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onFechar) { Text("Cancelar") } },
    )
}
