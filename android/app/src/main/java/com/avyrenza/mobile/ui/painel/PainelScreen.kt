package com.avyrenza.mobile.ui.painel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.avyrenza.mobile.data.remote.Painel
import com.avyrenza.mobile.data.repository.AvyrenzaRepository
import com.avyrenza.mobile.ui.common.Carregando
import com.avyrenza.mobile.ui.common.ErroComTentarNovamente
import com.avyrenza.mobile.ui.common.UiState
import com.avyrenza.mobile.ui.common.avyViewModel
import com.avyrenza.mobile.ui.ordens.CartaoOrdem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PainelViewModel(private val repo: AvyrenzaRepository) : ViewModel() {
    private val _estado = MutableStateFlow<UiState<Painel>>(UiState.Carregando)
    val estado = _estado.asStateFlow()
    private val _atualizando = MutableStateFlow(false)
    val atualizando = _atualizando.asStateFlow()
    val nomeUsuario = repo.sessao

    init { carregar() }

    fun carregar(puxou: Boolean = false) {
        if (puxou) _atualizando.value = true else _estado.value = UiState.Carregando
        viewModelScope.launch {
            _estado.value = repo.painel().fold({ UiState.Sucesso(it) }, { UiState.Erro(it.message ?: "Erro") })
            _atualizando.value = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PainelScreen(modifier: Modifier, onAbrirOrdem: (Long) -> Unit) {
    val vm = avyViewModel { PainelViewModel(it) }
    val estado by vm.estado.collectAsStateWithLifecycle()
    val atualizando by vm.atualizando.collectAsStateWithLifecycle()
    val sessao by vm.nomeUsuario.collectAsStateWithLifecycle(initialValue = null)

    Column(modifier.fillMaxSize()) {
        when (val e = estado) {
            UiState.Carregando -> Carregando()
            is UiState.Erro -> ErroComTentarNovamente(e.mensagem) { vm.carregar() }
            is UiState.Sucesso -> PullToRefreshBox(isRefreshing = atualizando, onRefresh = { vm.carregar(true) }) {
                val p = e.dados
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Text(
                            "Olá, ${sessao?.nomeUsuario ?: ""}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text("Resumo da assistência", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Indicador("OS abertas", p.abertas, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            Indicador("Aguardando aprovação", p.aguardandoAprovacao, Color(0xFFD97706), Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Indicador("Em execução", p.emExecucao, Color(0xFF7C3AED), Modifier.weight(1f))
                            Indicador("Prontas p/ retirada", p.prontas, Color(0xFF16A34A), Modifier.weight(1f))
                        }
                    }
                    item {
                        Text(
                            "Movimentação recente",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    if (p.recentes.isEmpty()) {
                        item { Text("Nenhuma OS cadastrada ainda.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    items(p.recentes, key = { it.id }) { CartaoOrdem(it) { onAbrirOrdem(it.id) } }
                }
            }
        }
    }
}

@Composable
private fun Indicador(titulo: String, valor: Int, cor: Color, modifier: Modifier) {
    Card(
        modifier,
        colors = CardDefaults.cardColors(containerColor = cor.copy(alpha = 0.12f)),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(valor.toString(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = cor)
            Text(titulo, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
