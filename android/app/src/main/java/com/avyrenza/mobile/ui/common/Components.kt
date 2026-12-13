package com.avyrenza.mobile.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avyrenza.mobile.ui.theme.corDaPrioridade
import com.avyrenza.mobile.ui.theme.corDoGrupo
import java.text.NumberFormat
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Estado genérico de uma tela que carrega dados da API. */
sealed interface UiState<out T> {
    data object Carregando : UiState<Nothing>
    data class Sucesso<T>(val dados: T) : UiState<T>
    data class Erro(val mensagem: String) : UiState<Nothing>
}

@Composable
fun Carregando(texto: String = "Carregando…") {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
            Text(texto, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ErroComTentarNovamente(mensagem: String, onTentar: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Filled.Warning, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(48.dp))
            Text("Não foi possível carregar", style = MaterialTheme.typography.titleMedium)
            Text(mensagem, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onTentar) {
                Icon(Icons.Filled.Refresh, null)
                Spacer(Modifier.size(8.dp))
                Text("Tentar novamente")
            }
        }
    }
}

@Composable
fun Vazio(titulo: String, descricao: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Info, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            Text(descricao, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun Etiqueta(texto: String, cor: Color, modifier: Modifier = Modifier) {
    Text(
        texto,
        modifier = modifier
            .background(cor.copy(alpha = 0.15f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 3.dp),
        color = cor,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
fun EtiquetaStatus(nome: String, grupo: String, modifier: Modifier = Modifier) =
    Etiqueta(nome, corDoGrupo(grupo), modifier)

@Composable
fun EtiquetaPrioridade(prioridade: String) =
    Etiqueta(nomePrioridade(prioridade), corDaPrioridade(prioridade))

fun nomePrioridade(p: String) = when (p) {
    "BAIXA" -> "Baixa"
    "ALTA" -> "Alta"
    "URGENTE" -> "Urgente"
    else -> "Normal"
}

val PRIORIDADES = listOf("BAIXA", "NORMAL", "ALTA", "URGENTE")

private val moeda = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
fun formatarCentavos(c: Long): String = moeda.format(c / 100.0)

/** "150,00" / "150" / "R$ 1.234,56" -> centavos. Retorna null se inválido. */
fun lerValorEmCentavos(texto: String): Long? {
    val limpo = texto.replace("R$", "").replace(" ", "").replace(".", "").replace(",", ".").trim()
    if (limpo.isEmpty()) return 0
    val v = limpo.toBigDecimalOrNull() ?: return null
    if (v.signum() < 0) return null
    return v.movePointRight(2).setScale(0, java.math.RoundingMode.HALF_UP).toLong()
}

fun centavosParaTexto(c: Long): String = if (c == 0L) "" else String.format(Locale("pt", "BR"), "%.2f", c / 100.0)

private val formatoData = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

/** Datas do SQLite vêm em UTC ("yyyy-MM-dd HH:mm:ss"); exibe no fuso do aparelho. */
fun formatarData(sqlite: String?): String {
    if (sqlite.isNullOrBlank()) return ""
    return try {
        LocalDateTime.parse(sqlite.replace(' ', 'T'))
            .atOffset(ZoneOffset.UTC)
            .atZoneSameInstant(ZoneId.systemDefault())
            .format(formatoData)
    } catch (_: Exception) {
        sqlite
    }
}
