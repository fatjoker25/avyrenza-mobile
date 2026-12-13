package com.avyrenza.mobile.ui.clientes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.avyrenza.mobile.data.remote.Cliente
import com.avyrenza.mobile.data.repository.AvyrenzaRepository
import com.avyrenza.mobile.ui.common.Carregando
import com.avyrenza.mobile.ui.common.ErroComTentarNovamente
import com.avyrenza.mobile.ui.common.UiState
import com.avyrenza.mobile.ui.common.Vazio
import com.avyrenza.mobile.ui.common.avyViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ClientesViewModel(private val repo: AvyrenzaRepository) : ViewModel() {
    private val _estado = MutableStateFlow<UiState<List<Cliente>>>(UiState.Carregando)
    val estado = _estado.asStateFlow()
    private val _busca = MutableStateFlow("")
    val busca = _busca.asStateFlow()
    private val _atualizando = MutableStateFlow(false)
    val atualizando = _atualizando.asStateFlow()
    private var job: Job? = null

    fun buscar(t: String) {
        _busca.value = t
        carregar(atraso = 350)
    }

    fun carregar(puxou: Boolean = false, atraso: Long = 0) {
        job?.cancel()
        job = viewModelScope.launch {
            if (atraso > 0) delay(atraso)
            if (puxou) _atualizando.value = true
            else if (_estado.value !is UiState.Sucesso) _estado.value = UiState.Carregando
            _estado.value = repo.clientes(_busca.value).fold({ UiState.Sucesso(it) }, { UiState.Erro(it.message ?: "Erro") })
            _atualizando.value = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientesScreen(modifier: Modifier, onAbrir: (Long) -> Unit, onNovo: () -> Unit) {
    val vm = avyViewModel { ClientesViewModel(it) }
    val estado by vm.estado.collectAsStateWithLifecycle()
    val busca by vm.busca.collectAsStateWithLifecycle()
    val atualizando by vm.atualizando.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        vm.carregar()
        onPauseOrDispose { }
    }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = busca, onValueChange = vm::buscar,
                placeholder = { Text("Buscar por nome, telefone ou CPF/CNPJ") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = { if (busca.isNotEmpty()) IconButton(onClick = { vm.buscar("") }) { Icon(Icons.Filled.Clear, "Limpar") } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            when (val e = estado) {
                UiState.Carregando -> Carregando()
                is UiState.Erro -> ErroComTentarNovamente(e.mensagem) { vm.carregar() }
                is UiState.Sucesso -> PullToRefreshBox(atualizando, onRefresh = { vm.carregar(true) }) {
                    if (e.dados.isEmpty()) {
                        Vazio("Nenhum cliente", if (busca.isBlank()) "Cadastre o primeiro cliente." else "Nada encontrado para \"$busca\".")
                    } else {
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(e.dados, key = { it.id }) { c ->
                                Card(onClick = { onAbrir(c.id) }, modifier = Modifier.fillMaxWidth(), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))) {
                                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Avatar(c.nome)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(c.nome, fontWeight = FontWeight.SemiBold)
                                            Text(c.telefone, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text("${c.totalOrdens} OS", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = onNovo,
            icon = { Icon(Icons.Filled.Add, null) },
            text = { Text("Novo cliente") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }
}

@Composable
fun Avatar(nome: String) {
    val iniciais = nome.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
    Box(
        Modifier.size(42.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(iniciais, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
    }
}
