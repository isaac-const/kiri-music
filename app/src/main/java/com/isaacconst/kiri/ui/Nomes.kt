package com.isaacconst.kiri.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.letras.Romaji
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Ajuste "nomes em romaji", para qualquer tela sem passar parâmetro. */
val LocalNomesRomaji = compositionLocalOf { false }

/** O nome a mostrar: em romaji quando está em japonês e o ajuste está ligado. */
@Composable
fun nomeDaMusica(titulo: String, artista: String): String {
    if (!LocalNomesRomaji.current || !Romaji.temJapones(titulo)) return titulo
    if (Romaji.pronto()) return remember(titulo, artista) { Romaji.nome(titulo, artista) }
    // O dicionário ainda está carregando: aparece o original e troca quando ficar pronto, sem travar a tela.
    val lido by produceState(titulo, titulo, artista) { value = withContext(Dispatchers.Default) { Romaji.nome(titulo, artista) } }
    return lido
}

@Composable
fun nomeDaMusica(m: Musica): String = nomeDaMusica(m.titulo, m.artista)
