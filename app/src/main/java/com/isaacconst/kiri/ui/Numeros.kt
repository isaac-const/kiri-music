package com.isaacconst.kiri.ui

import com.isaacconst.kiri.idioma.tr
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.isaacconst.kiri.yt.EstatVideo
import com.isaacconst.kiri.yt.Estatisticas
import kotlinx.coroutines.delay

/**
 * Visualizações e curtidas da música só com ícone e número (olho 1,8 bi, coração 19 mi). A linha já ocupa o seu
 * espaço enquanto o número não chega, para a lista não pular. Músicas sem vídeo (do aparelho) não têm linha.
 */
@Composable
fun NumerosDaMusica(videoId: String?, modifier: Modifier = Modifier, tamanho: TextUnit = 12.sp, cor: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    if (videoId == null) return
    val e = Estatisticas.vistas[videoId]
    // A espera evita pedir números de linhas que só passaram numa rolagem rápida.
    LaunchedEffect(videoId) {
        delay(350)
        Estatisticas.buscar(videoId)
        // Se o YouTube recusou agora há pouco, a linha que continua na tela tenta de novo depois.
        while (Estatisticas.emPausa && Estatisticas.vistas[videoId] == null) { delay(60_000); Estatisticas.buscar(videoId) }
    }
    val alto = with(LocalDensity.current) { (tamanho.value * 1.5f).sp.toDp() }
    val falado = listOfNotNull(e?.visualizacoes?.let { tr("{0} visualizações", EstatVideo.curto(it)) }, e?.curtidas?.let { tr("{0} curtidas", EstatVideo.curto(it)) }).joinToString(", ")
    Row(
        modifier.defaultMinSize(minHeight = alto).clearAndSetSemantics { contentDescription = falado },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        e?.visualizacoes?.let { Numero(Icons.Rounded.Visibility, it, tamanho, cor) }
        e?.curtidas?.let { Numero(Icons.Rounded.FavoriteBorder, it, tamanho, cor) }
    }
}

@Composable
private fun Numero(icone: ImageVector, n: Long, tamanho: TextUnit, cor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icone, null, Modifier.size(with(LocalDensity.current) { (tamanho.value * 1.15f).sp.toDp() }), tint = cor)
        Text(EstatVideo.curto(n), fontSize = tamanho, color = cor, maxLines = 1)
    }
}
