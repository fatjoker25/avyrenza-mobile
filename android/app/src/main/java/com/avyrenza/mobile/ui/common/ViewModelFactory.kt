package com.avyrenza.mobile.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.avyrenza.mobile.AvyrenzaApp
import com.avyrenza.mobile.data.repository.AvyrenzaRepository

@Composable
fun repositorio(): AvyrenzaRepository = (LocalContext.current.applicationContext as AvyrenzaApp).repository

/** Cria um ViewModel recebendo o repositório (injeção manual). */
@Composable
inline fun <reified VM : ViewModel> avyViewModel(
    key: String? = null,
    crossinline criar: (AvyrenzaRepository) -> VM,
): VM {
    val repo = repositorio()
    return viewModel(key = key, factory = viewModelFactory { initializer { criar(repo) } })
}
