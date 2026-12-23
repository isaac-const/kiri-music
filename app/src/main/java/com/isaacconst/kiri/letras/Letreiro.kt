package com.isaacconst.kiri.letras

import com.isaacconst.kiri.dados.FonteLetra
import com.isaacconst.kiri.dados.LinhaLetra
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.dados.OrigemRomaji
import com.isaacconst.kiri.yt.Yt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Junta as fontes de letra: busca em todas ao mesmo tempo e escolhe pela preferência. */
object Letreiro {
    val ordemAuto = listOf(FonteLetra.LrcLib, FonteLetra.NetEase, FonteLetra.KuGou, FonteLetra.YtMusic)

    /** Busca em todas as fontes; devolve só as que acharam letra sincronizada. */
    suspend fun buscarTodas(m: Musica): Map<FonteLetra, List<LinhaLetra>> = coroutineScope {
        ordemAuto.map { f ->
            async {
                f to (withTimeoutOrNull(12_000) { runCatching { buscar(f, m) }.getOrNull() } ?: emptyList())
            }
        }.awaitAll().filter { it.second.size >= 3 }.toMap()
    }

    private suspend fun buscar(f: FonteLetra, m: Musica): List<LinhaLetra> = when (f) {
        FonteLetra.LrcLib -> LrcLib.buscar(m.titulo, m.artista, m.duracaoMs)
        FonteLetra.NetEase -> NetEase.buscar(m.titulo, m.artista, m.duracaoMs)
        FonteLetra.KuGou -> KuGou.buscar(m.titulo, m.artista, m.duracaoMs)
        FonteLetra.YtMusic -> m.videoId?.let { Yt.letra(it) }.orEmpty()
        FonteLetra.Auto -> emptyList()
    }

    fun escolher(achadas: Map<FonteLetra, List<LinhaLetra>>, preferida: FonteLetra): FonteLetra? =
        if (preferida != FonteLetra.Auto && preferida in achadas) preferida else ordemAuto.firstOrNull { it in achadas }

    /**
     * Preenche o romaji de cada linha: o da fonte (se pedido e existir) ou o gerado no app.
     * [outras] são as letras das outras fontes: se uma delas tem a mesma linha com romaji, ele serve de reserva.
     */
    suspend fun comRomaji(linhas: List<LinhaLetra>, origem: OrigemRomaji, outras: Collection<List<LinhaLetra>> = emptyList()): List<LinhaLetra> =
        withContext(Dispatchers.Default) {
            val japonesa = Romaji.letraJaponesa(linhas)
            val reserva = outras.flatten().filter { it.romaji.isNotBlank() }.associate { normal(it.kana) to it.romaji }
            linhas.map { l ->
                val daFonte = l.romaji.ifBlank { reserva[normal(l.kana)].orEmpty() }
                when {
                    origem == OrigemRomaji.DaFonte && daFonte.isNotBlank() -> l.copy(romaji = emPalavras(daFonte, l.kana))
                    japonesa && Romaji.temJapones(l.kana) -> {
                        val gerado = runCatching { Romaji.converter(l.kana) }.getOrDefault("")
                        // Palavra fora do dicionário deixa kanji no meio: aí vale o romaji de uma fonte, se houver.
                        l.copy(romaji = if (Romaji.incompleto(gerado) && daFonte.isNotBlank()) Romaji.juntarPorPalavra(daFonte, gerado) else gerado)
                    }
                    else -> l.copy(romaji = "")
                }
            }
        }

    /** O romaji da fonte, com as sílabas juntadas em palavras quando a linha é japonesa. */
    private fun emPalavras(daFonte: String, japones: String): String =
        if (!Romaji.temJapones(japones) || !Romaji.porSilabas(daFonte)) daFonte
        else runCatching { Romaji.juntarPorPalavra(daFonte, Romaji.converter(japones)) }.getOrDefault(daFonte)

    private fun normal(s: String) = s.filterNot { it.isWhitespace() || it in "「」『』、。,.!?！？" }
}
