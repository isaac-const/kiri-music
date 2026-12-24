package com.isaacconst.kiri.meme

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.isaacconst.kiri.yt.Yt
import com.metrolist.innertubex.pages.SearchFilter
import kotlin.random.Random

/**
 * Modo meme, para sair numa próxima versão: troca todas as capas por fotos do Manoel Gomes.
 * Para tirar: apagar este arquivo e as linhas que chamam ManoelGomes (e o ajuste capasManoel).
 * Nenhuma foto vai no app: são as capas e miniaturas dele no próprio YouTube Music, buscadas na hora.
 */
object ManoelGomes {
    var ligado by mutableStateOf(false)
        private set
    private var fotos by mutableStateOf<List<String>>(emptyList())

    /** Muda a cada abertura do app, para o sorteio não repetir sempre igual. */
    private val sorteio = Random.nextInt()

    suspend fun ajustar(contexto: Context, ligar: Boolean) {
        ligado = ligar
        if (!ligar) return
        val guardadas = contexto.getSharedPreferences("manoel", Context.MODE_PRIVATE)
        if (fotos.isEmpty()) fotos = guardadas.getStringSet("fotos", null)?.toList().orEmpty()
        val novas = runCatching { buscar() }.getOrDefault(emptyList())
        if (novas.isNotEmpty()) {
            fotos = novas
            guardadas.edit { putStringSet("fotos", novas.toSet()) }
        }
    }

    private suspend fun buscar(): List<String> = listOf(SearchFilter.SONGS, SearchFilter.VIDEOS, SearchFilter.ALBUMS)
        .flatMap { filtro -> runCatching { Yt.buscarPagina("Manoel Gomes", filtro).first }.getOrDefault(emptyList()) }
        .filter { it.subtitulo.lowercase().startsWith("manoel gomes") }
        .mapNotNull { it.capaUrl }
        .distinct()

    /** A foto que fica no lugar de [capa]; a mesma capa recebe sempre a mesma foto enquanto o app está aberto. */
    fun foto(capa: Any?): String? {
        val lista = fotos
        return if (!ligado || lista.isEmpty()) null else lista[(capa.toString().hashCode() xor sorteio).mod(lista.size)]
    }

    fun foto(uri: Uri): Uri = foto(uri.toString())?.let(Uri::parse) ?: uri
}
