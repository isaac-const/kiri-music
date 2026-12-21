package com.isaacconst.kiri.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.isaacconst.kiri.dados.Musica

/**
 * Modo de seleção de várias músicas. Qualquer lista que usa [com.isaacconst.kiri.ui.telas.LinhaMusica]
 * passa a marcar e desmarcar ao toque; a barra de baixo age sobre as marcadas.
 */
@Stable
class Selecao {
    val itens = mutableStateListOf<Musica>()
    var ativa by mutableStateOf(false)
        private set

    /** Músicas da tela aberta, para "Selecionar todas". */
    var lista by mutableStateOf<List<Musica>>(emptyList())

    fun comecar(m: Musica? = null) {
        ativa = true
        if (m != null && !marcada(m)) itens += m
    }

    fun alternar(m: Musica) {
        val i = itens.indexOfFirst { it.id == m.id }
        if (i >= 0) itens.removeAt(i) else itens += m
    }

    fun marcada(m: Musica) = itens.any { it.id == m.id }

    val todasMarcadas: Boolean get() = lista.isNotEmpty() && lista.all(::marcada)

    fun todas() {
        if (todasMarcadas) itens.clear() else lista.forEach { if (!marcada(it)) itens += it }
    }

    fun sair() {
        ativa = false
        itens.clear()
    }
}

val LocalSelecao = staticCompositionLocalOf<Selecao?> { null }

/** Informa à seleção quais músicas a tela mostra agora. */
@Composable
fun ListaDaTela(ms: List<Musica>) {
    val s = LocalSelecao.current ?: return
    DisposableEffect(s, ms) {
        s.lista = ms
        onDispose { if (s.lista === ms) s.lista = emptyList() }
    }
}
