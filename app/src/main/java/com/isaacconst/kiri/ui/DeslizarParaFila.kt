package com.isaacconst.kiri.ui

import com.isaacconst.kiri.idioma.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.isaacconst.kiri.dados.Musica
import kotlinx.coroutines.launch

/** Põe uma música na fila; null onde o gesto não vale. */
val LocalPorNaFila = staticCompositionLocalOf<((Musica) -> Unit)?> { null }

/** Arrastar a linha de uma música para a direita adiciona ela à fila e a linha volta para o lugar. */
@Composable
fun DeslizarParaFila(m: Musica, ligado: Boolean = true, conteudo: @Composable () -> Unit) {
    val por = LocalPorNaFila.current
    if (por == null || !m.tocavel) { conteudo(); return }
    val estado = rememberSwipeToDismissBoxState()
    val escopo = rememberCoroutineScope()
    SwipeToDismissBox(
        state = estado,
        enableDismissFromEndToStart = false,
        gesturesEnabled = ligado,
        onDismiss = { por(m); escopo.launch { estado.reset() } },
        backgroundContent = {
            // Só aparece durante o gesto, para não vazar pelos cantos arredondados da linha.
            if (estado.dismissDirection == SwipeToDismissBoxValue.StartToEnd) Box(
                Modifier.fillMaxSize().padding(horizontal = 4.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterStart,
            ) { Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, tr("Adicionar ao fim da fila"), tint = MaterialTheme.colorScheme.onPrimaryContainer) }
        },
    ) { conteudo() }
}
