package com.avyrenza.mobile.ui.ordens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.avyrenza.mobile.data.remote.Cliente
import com.avyrenza.mobile.data.remote.NovaOrdemRequest
import com.avyrenza.mobile.data.repository.AvyrenzaRepository
import com.avyrenza.mobile.ui.common.PRIORIDADES
import com.avyrenza.mobile.ui.common.avyViewModel
import com.avyrenza.mobile.ui.common.lerValorEmCentavos
import com.avyrenza.mobile.ui.common.nomePrioridade
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

val EQUIPAMENTOS = listOf("Notebook", "Desktop", "Celular", "Tablet", "Impressora", "Monitor", "Console", "Outro")

data class NovaOrdemUi(
    val clientes: List<Cliente> = emptyList(),
    val carregandoClientes: Boolean = true,
    val cliente: Cliente? = null,
    val equipamento: String = "Notebook",
    val marca: String = "",
    val modelo: String = "",
    val numeroSerie: String = "",
    val defeito: String = "",
    val prioridade: String = "NORMAL",
    val valor: String = "",
    val enviando: Boolean = false,
    val erro: String? = null,
)

class NovaOrdemViewModel(private val repo: AvyrenzaRepository, clienteInicial: Long?) : ViewModel() {
    private val _ui = MutableStateFlow(NovaOrdemUi())
    val ui = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            repo.clientes(null)
                .onSuccess { lista ->
                    _ui.update { it.copy(clientes = lista, carregandoClientes = false, cliente = lista.find { c -> c.id == clienteInicial }) }
                }
                .onFailure { e -> _ui.update { it.copy(carregandoClientes = false, erro = e.message) } }
        }
    }

    fun alterar(f: (NovaOrdemUi) -> NovaOrdemUi) = _ui.update { f(it).copy(erro = null) }

    fun salvar(onCriada: (Long) -> Unit) {
        val s = _ui.value
        val centavos = lerValorEmCentavos(s.valor)
        val erro = when {
            s.cliente == null -> "Selecione o cliente."
            s.defeito.trim().length < 5 -> "Descreva o defeito (mínimo 5 caracteres)."
            centavos == null -> "Valor estimado inválido."
            else -> null
        }
        if (erro != null) return _ui.update { it.copy(erro = erro) }
        _ui.update { it.copy(enviando = true) }
        viewModelScope.launch {
            repo.criarOrdem(
                NovaOrdemRequest(
                    clienteId = s.cliente!!.id,
                    equipamento = s.equipamento,
                    marca = s.marca.ifBlank { null },
                    modelo = s.modelo.ifBlank { null },
                    numeroSerie = s.numeroSerie.ifBlank { null },
                    defeito = s.defeito.trim(),
                    prioridade = s.prioridade,
                    valorCentavos = centavos!!,
                ),
            ).onSuccess { onCriada(it.id) }
                .onFailure { e -> _ui.update { it.copy(enviando = false, erro = e.message) } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NovaOrdemScreen(clienteId: Long?, onVoltar: () -> Unit, onCriada: (Long) -> Unit, onNovoCliente: () -> Unit) {
    val vm = avyViewModel(key = "nova-os-$clienteId") { NovaOrdemViewModel(it, clienteId) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    var menuCliente by remember { mutableStateOf(false) }
    var filtro by remember { mutableStateOf("") }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Nova ordem de serviço") },
            navigationIcon = { IconButton(onClick = onVoltar) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
        )
    }) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Cliente", style = MaterialTheme.typography.titleSmall)
            ExposedDropdownMenuBox(expanded = menuCliente, onExpandedChange = { menuCliente = it }) {
                OutlinedTextField(
                    value = if (menuCliente) filtro else ui.cliente?.nome ?: "",
                    onValueChange = { filtro = it; menuCliente = true },
                    label = { Text(if (ui.carregandoClientes) "Carregando clientes…" else "Buscar cliente *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(menuCliente) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryEditable),
                )
                val filtrados = ui.clientes.filter { filtro.isBlank() || it.nome.contains(filtro, true) || it.telefone.contains(filtro) }
                ExposedDropdownMenu(expanded = menuCliente, onDismissRequest = { menuCliente = false }) {
                    if (filtrados.isEmpty()) DropdownMenuItem(text = { Text("Nenhum cliente encontrado") }, onClick = {}, enabled = false)
                    filtrados.take(30).forEach { c ->
                        DropdownMenuItem(
                            text = { Column { Text(c.nome); Text(c.telefone, style = MaterialTheme.typography.bodySmall) } },
                            onClick = { vm.alterar { it.copy(cliente = c) }; filtro = ""; menuCliente = false },
                        )
                    }
                }
            }
            TextButton(onClick = onNovoCliente) { Text("+ Cadastrar novo cliente") }

            Text("Equipamento", style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EQUIPAMENTOS.forEach { eq ->
                    FilterChip(selected = ui.equipamento == eq, onClick = { vm.alterar { it.copy(equipamento = eq) } }, label = { Text(eq) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(ui.marca, { v -> vm.alterar { it.copy(marca = v) } }, label = { Text("Marca") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(ui.modelo, { v -> vm.alterar { it.copy(modelo = v) } }, label = { Text("Modelo") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(
                ui.numeroSerie, { v -> vm.alterar { it.copy(numeroSerie = v) } },
                label = { Text("Número de série") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            )
            OutlinedTextField(
                ui.defeito, { v -> vm.alterar { it.copy(defeito = v) } },
                label = { Text("Defeito relatado pelo cliente *") }, minLines = 3, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )

            Text("Prioridade", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PRIORIDADES.forEach { p ->
                    FilterChip(selected = ui.prioridade == p, onClick = { vm.alterar { it.copy(prioridade = p) } }, label = { Text(nomePrioridade(p)) })
                }
            }
            OutlinedTextField(
                ui.valor, { v -> vm.alterar { it.copy(valor = v) } },
                label = { Text("Valor estimado (R$) — opcional") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )

            ui.erro?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Button(onClick = { vm.salvar(onCriada) }, enabled = !ui.enviando, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                if (ui.enviando) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                else Text("Abrir ordem de serviço")
            }
        }
    }
}
