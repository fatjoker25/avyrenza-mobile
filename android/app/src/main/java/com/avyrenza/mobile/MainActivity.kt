package com.avyrenza.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.avyrenza.mobile.ui.common.Carregando
import com.avyrenza.mobile.ui.navigation.AppNavHost
import com.avyrenza.mobile.ui.theme.AvyrenzaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repo = (application as AvyrenzaApp).repository
        setContent {
            AvyrenzaTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    // Restaura a sessão salva no DataStore antes de decidir a tela inicial.
                    var logado by remember { mutableStateOf<Boolean?>(null) }
                    LaunchedEffect(Unit) { logado = repo.restaurarSessao() }
                    when (val l = logado) {
                        null -> Carregando("Abrindo…")
                        else -> AppNavHost(logado = l)
                    }
                }
            }
        }
    }
}
