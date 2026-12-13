package com.avyrenza.mobile.ui.ordens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.avyrenza.mobile.data.remote.OrdemResumo
import com.avyrenza.mobile.data.repository.AvyrenzaRepository
import com.avyrenza.mobile.ui.common.Carregando
import com.avyrenza.mobile.ui.common.ErroComTentarNovamente
import com.avyrenza.mobile.ui.common.EtiquetaPrioridade
import com.avyrenza.mobile.ui.common.EtiquetaStatus
import com.avyrenza.mobile.ui.common.UiState
import com.avyrenza.mobile.ui.common.Vazio
import com.avyrenza.mobile.ui.common.avyViewModel
import com.avyrenza.mobile.ui.common.formatarCentavos
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class OrdensViewModel(private val repo: AvyrenzaRepository) : ViewModel() {
    private val _estado = MutableStateFlow<UiState<List<OrdemResumo>>>(UiState.Carregando)
    val estado = _estado.asStateFlow()
    private val _busca = MutableStateFlow("")
    val busca = _busca.asStateFlow()
    private val _situacao = MutableStateFlow("abertas")
    val situacao = _situacao.asStateFlow()
    private val _atualizando = MutableStateFlow(false)
    val atualizando = _atualizando.asStateFlow()
    private var job: Job? = null

    init { carregar() }

    fun buscar(texto: String) {
        _busca.value = texto
        carregar(atraso = 350) // espera o usuário parar de digitar
    }

    fun situacao(s: String) {
        _situacao.value = s
        carregar()
    }

    fun carregar(puxou: Boolean = false, atraso: Long = 0) {
        job?.cancel()
        job = viewModelScope.launch {
            if (atraso > 0) delay(atraso)
            if (puxou) _atualizando.value = true
            else if (_estado.value !is UiState.Sucesso) _estado.value = UiState.Carregando
            val sit = _situacao.value.takeIf { it != "todas" }
            _estado.value = repo.ordens(_busca.value, sit).fold({ UiState.Sucesso(it) }, { UiState.Erro(it.message ?: "Erro") })
            _atualizando.value = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun OrdensScreen(modifier: Modifier, onAbrir: (Long) -> Unit, onNova: () -> Unit) {
    val vm = avyViewModel { OrdensViewModel(it) }
    val estado by vm.estado.collectAsStateWithLifecycle()
    val busca by vm.busca.collectAsStateWithLifecycle()
    val situacao by vm.situacao.collectAsStateWithLifecycle()
    val atualizando by vm.atualizando.collectAsStateWithLifecycle()

    // Recarrega ao voltar de outra tela (ex.: após mudar o status de uma OS).
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        vm.carregar(puxou = estado is UiState.Sucesso)
        onPauseOrDispose { }
    }

    androidx.compose.foundation.layout.Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = busca,
                onValueChange = vm::buscar,
                placeholder = { Text("Buscar por número, cliente ou equipamento") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (busca.isNotEmpty()) IconButton(onClick = { vm.buscar("") }) { Icon(Icons.Filled.Clear, "Limpar busca") }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("abertas" to "Abertas", "encerradas" to "Encerradas", "todas" to "Todas").forEach { (cod, nome) ->
                    FilterChip(selected = situacao == cod, onClick = { vm.situacao(cod) }, label = { Text(nome) })
                }
            }
            when (val e = estado) {
                UiState.Carregando -> Carregando()
                is UiState.Erro -> ErroComTentarNovamente(e.mensagem) { vm.carregar() }
                is UiState.Sucesso -> PullToRefreshBox(atualizando, onRefresh = { vm.carregar(true) }) {
                    if (e.dados.isEmpty()) {
                        Vazio("Nenhuma OS encontrada", if (busca.isBlank()) "Toque em \"Nova OS\" para registrar um atendimento." else "Tente outro termo de busca.")
                    } else {
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(e.dados, key = { it.id }) { CartaoOrdem(it) { onAbrir(it.id) } }
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = onNova,
            icon = { Icon(Icons.Filled.Add, null) },
            text = { Text("Nova OS") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }
}

@Composable
fun CartaoOrdem(o: OrdemResumo, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(o.numero, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.weight(1f))
                EtiquetaStatus(o.statusNome, o.statusGrupo)
            }
            Text(o.clienteNome, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                listOfNotNull(o.equipamento, o.marca, o.modelo).joinToString(" · "),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(o.defeito, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                EtiquetaPrioridade(o.prioridade)
                Spacer(Modifier.width(8.dp))
                if (o.totalFotos > 0) Text("📷 ${o.totalFotos}", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.weight(1f))
                if (o.valorCentavos > 0) Text(formatarCentavos(o.valorCentavos), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
