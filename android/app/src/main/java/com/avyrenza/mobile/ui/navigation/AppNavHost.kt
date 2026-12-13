package com.avyrenza.mobile.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.avyrenza.mobile.ui.clientes.ClienteDetalheScreen
import com.avyrenza.mobile.ui.clientes.ClienteFormScreen
import com.avyrenza.mobile.ui.clientes.ClientesScreen
import com.avyrenza.mobile.ui.common.repositorio
import com.avyrenza.mobile.ui.login.LoginScreen
import com.avyrenza.mobile.ui.ordens.NovaOrdemScreen
import com.avyrenza.mobile.ui.ordens.OrdemDetalheScreen
import com.avyrenza.mobile.ui.ordens.OrdensScreen
import com.avyrenza.mobile.ui.painel.PainelScreen
import kotlinx.coroutines.launch

/** Rotas do aplicativo. */
object Rotas {
    const val LOGIN = "login"
    const val PAINEL = "painel"
    const val ORDENS = "ordens"
    const val CLIENTES = "clientes"
    const val ORDEM = "ordem/{id}"
    const val NOVA_ORDEM = "ordem-nova?clienteId={clienteId}"
    const val CLIENTE = "cliente/{id}"
    const val CLIENTE_FORM = "cliente-form?id={id}&paraOs={paraOs}"

    fun ordem(id: Long) = "ordem/$id"
    fun novaOrdem(clienteId: Long? = null) = "ordem-nova?clienteId=${clienteId ?: -1}"
    fun cliente(id: Long) = "cliente/$id"
    fun clienteForm(id: Long? = null, paraOs: Boolean = false) = "cliente-form?id=${id ?: -1}&paraOs=$paraOs"
}

private data class Aba(val rota: String, val titulo: String, val icone: ImageVector)

private val ABAS = listOf(
    Aba(Rotas.PAINEL, "Painel", Icons.Filled.Home),
    Aba(Rotas.ORDENS, "Ordens", Icons.AutoMirrored.Filled.List),
    Aba(Rotas.CLIENTES, "Clientes", Icons.Filled.Person),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavHost(logado: Boolean) {
    val nav = rememberNavController()
    val repo = repositorio()
    val escopo = rememberCoroutineScope()
    val entrada by nav.currentBackStackEntryAsState()
    val rotaAtual = entrada?.destination?.route
    val abaAtual = ABAS.find { it.rota == rotaAtual }
    var confirmarSaida by remember { mutableStateOf(false) }

    fun irParaLogin() = nav.navigate(Rotas.LOGIN) { popUpTo(0) { inclusive = true } }

    // Token expirado (HTTP 401): volta para o login.
    LaunchedEffect(Unit) { repo.sessaoExpirada.collect { irParaLogin() } }

    Scaffold(
        topBar = {
            if (abaAtual != null) TopAppBar(
                title = { Text(if (abaAtual.rota == Rotas.PAINEL) "Avyrenza" else abaAtual.titulo) },
                actions = {
                    IconButton(onClick = { confirmarSaida = true }) { Icon(Icons.AutoMirrored.Filled.ExitToApp, "Sair") }
                },
            )
        },
        bottomBar = {
            if (abaAtual != null) NavigationBar {
                ABAS.forEach { aba ->
                    NavigationBarItem(
                        selected = aba == abaAtual,
                        onClick = {
                            nav.navigate(aba.rota) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(aba.icone, null) },
                        label = { Text(aba.titulo) },
                    )
                }
            }
        },
    ) { pad ->
        val m = Modifier.padding(pad)
        NavHost(nav, startDestination = if (logado) Rotas.PAINEL else Rotas.LOGIN) {
            composable(Rotas.LOGIN) {
                LoginScreen(onLogado = { nav.navigate(Rotas.PAINEL) { popUpTo(Rotas.LOGIN) { inclusive = true } } })
            }
            composable(Rotas.PAINEL) { PainelScreen(m, onAbrirOrdem = { nav.navigate(Rotas.ordem(it)) }) }
            composable(Rotas.ORDENS) {
                OrdensScreen(m, onAbrir = { nav.navigate(Rotas.ordem(it)) }, onNova = { nav.navigate(Rotas.novaOrdem()) })
            }
            composable(Rotas.CLIENTES) {
                ClientesScreen(m, onAbrir = { nav.navigate(Rotas.cliente(it)) }, onNovo = { nav.navigate(Rotas.clienteForm()) })
            }
            composable(Rotas.ORDEM, listOf(navArgument("id") { type = NavType.LongType })) { e ->
                OrdemDetalheScreen(e.arguments!!.getLong("id"), onVoltar = { nav.popBackStack() })
            }
            composable(
                Rotas.NOVA_ORDEM,
                listOf(navArgument("clienteId") { type = NavType.LongType; defaultValue = -1L }),
            ) { e ->
                val clienteId = e.arguments!!.getLong("clienteId").takeIf { it > 0 }
                NovaOrdemScreen(
                    clienteId,
                    onVoltar = { nav.popBackStack() },
                    onCriada = { id -> nav.navigate(Rotas.ordem(id)) { popUpTo(Rotas.NOVA_ORDEM) { inclusive = true } } },
                    onNovoCliente = { nav.navigate(Rotas.clienteForm(paraOs = true)) },
                )
            }
            composable(Rotas.CLIENTE, listOf(navArgument("id") { type = NavType.LongType })) { e ->
                val id = e.arguments!!.getLong("id")
                ClienteDetalheScreen(
                    id,
                    onVoltar = { nav.popBackStack() },
                    onEditar = { nav.navigate(Rotas.clienteForm(id)) },
                    onNovaOrdem = { nav.navigate(Rotas.novaOrdem(id)) },
                    onAbrirOrdem = { nav.navigate(Rotas.ordem(it)) },
                )
            }
            composable(
                Rotas.CLIENTE_FORM,
                listOf(
                    navArgument("id") { type = NavType.LongType; defaultValue = -1L },
                    navArgument("paraOs") { type = NavType.BoolType; defaultValue = false },
                ),
            ) { e ->
                val id = e.arguments!!.getLong("id").takeIf { it > 0 }
                val paraOs = e.arguments!!.getBoolean("paraOs")
                ClienteFormScreen(id, onVoltar = { nav.popBackStack() }, onSalvo = { salvoId ->
                    when {
                        // Veio da tela "Nova OS": reabre a OS já com o cliente selecionado.
                        paraOs -> nav.navigate(Rotas.novaOrdem(salvoId)) { popUpTo(Rotas.NOVA_ORDEM) { inclusive = true } }
                        id == null -> nav.navigate(Rotas.cliente(salvoId)) { popUpTo(Rotas.CLIENTE_FORM) { inclusive = true } }
                        else -> nav.popBackStack()
                    }
                })
            }
        }
    }

    if (confirmarSaida) {
        AlertDialog(
            onDismissRequest = { confirmarSaida = false },
            title = { Text("Sair da conta?") },
            text = { Text("Você precisará entrar novamente para acessar os dados.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarSaida = false
                    escopo.launch { repo.logout(); irParaLogin() }
                }) { Text("Sair") }
            },
            dismissButton = { TextButton(onClick = { confirmarSaida = false }) { Text("Cancelar") } },
        )
    }
}

@Suppress("unused")
private fun NavHostController.voltarOuPainel() {
    if (!popBackStack()) navigate(Rotas.PAINEL)
}
