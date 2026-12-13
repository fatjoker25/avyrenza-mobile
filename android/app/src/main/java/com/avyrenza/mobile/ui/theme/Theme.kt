package com.avyrenza.mobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Azul da marca Avyrenza (gradiente do logotipo #005bfb → #018efe) e grafite do app desktop.
val AzulMarca = Color(0xFF005BFB)
val AzulClaro = Color(0xFF2B8FFF)
val Ciano = Color(0xFF22C3E6)
val Grafite = Color(0xFF0C0E12)
val Painel = Color(0xFF16191E)
val Painel2 = Color(0xFF1C2026)

private val Claro = lightColorScheme(
    primary = AzulMarca,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7FF),
    onPrimaryContainer = Color(0xFF001A4D),
    secondary = Color(0xFF0B7FA0),
    secondaryContainer = Color(0xFFD5F2FA),
    background = Color(0xFFF6F7FA),
    surface = Color.White,
    surfaceVariant = Color(0xFFEEF1F5),
    onSurfaceVariant = Color(0xFF4A5260),
    outline = Color(0xFFCBD2DC),
    error = Color(0xFFC62828),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9FAFC),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
)

private val Escuro = darkColorScheme(
    primary = AzulClaro,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0B3A85),
    onPrimaryContainer = Color(0xFFDCE7FF),
    secondary = Ciano,
    secondaryContainer = Color(0xFF0E4757),
    background = Grafite,
    surface = Painel,
    surfaceVariant = Painel2,
    onSurfaceVariant = Color(0xFFB4BCC8),
    outline = Color(0xFF333A44),
    error = Color(0xFFFF6B6B),
    surfaceContainerLowest = Grafite,
    surfaceContainerLow = Painel,
    surfaceContainer = Painel,
    surfaceContainerHigh = Painel2,
    surfaceContainerHighest = Painel2,
)

@Composable
fun AvyrenzaTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Escuro else Claro, content = content)
}

/** Cor por grupo de status da OS (mesma lógica de cores do desktop). */
fun corDoGrupo(grupo: String): Color = when (grupo) {
    "entrada" -> Color(0xFF64748B)
    "diagnostico" -> Color(0xFF2563EB)
    "aprovacao" -> Color(0xFFD97706)
    "execucao" -> Color(0xFF7C3AED)
    "saida" -> Color(0xFF16A34A)
    "encerrado" -> Color(0xFF71717A)
    else -> Color(0xFF64748B)
}

fun corDaPrioridade(p: String): Color = when (p) {
    "URGENTE" -> Color(0xFFDC2626)
    "ALTA" -> Color(0xFFEA580C)
    "BAIXA" -> Color(0xFF64748B)
    else -> Color(0xFF2563EB)
}
