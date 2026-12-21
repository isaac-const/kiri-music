package com.isaacconst.kiri.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import com.isaacconst.kiri.R
import kotlinx.coroutines.delay

/**
 * Diálogo do Material com a janela animada pelo app: sobe e cresce ao abrir, desce e encolhe ao fechar.
 * A animação padrão do Android esmaece, e o app evita esmaecer em qualquer transição.
 */
@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = { AnimacaoDaJanela(); confirmButton() },
        dismissButton = dismissButton, icon = icon, title = title, text = text,
    )
}

/** Troca a animação da janela de diálogo em que está (menus e sheets do Material usam as deles). */
@Composable
fun AnimacaoDaJanela() {
    val janela = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect { janela?.setWindowAnimations(R.style.AnimacaoDialogo) }
}

/**
 * Avisos curtos (o que antes era o Snackbar padrão): descem do topo e sobem ao sair, sem esmaecer nem
 * mudar de tamanho. Segue o mesmo contrato de [SnackbarHostState]: um por vez, some sozinho pela duração.
 */
@Composable
fun AvisoHost(estado: SnackbarHostState, modifier: Modifier = Modifier) {
    val atual = estado.currentSnackbarData
    var ultimo by remember { mutableStateOf<SnackbarData?>(null) }
    if (atual != null) ultimo = atual
    LaunchedEffect(atual) {
        if (atual != null) {
            val ms = when (atual.visuals.duration) {
                SnackbarDuration.Short -> 4_000L
                SnackbarDuration.Long -> 10_000L
                SnackbarDuration.Indefinite -> return@LaunchedEffect
            }
            delay(ms)
            atual.dismiss()
        }
    }
    AnimatedVisibility(
        atual != null, modifier,
        enter = slideInVertically(spring(dampingRatio = .8f, stiffness = Spring.StiffnessMediumLow)) { -it },
        exit = slideOutVertically(tween(180)) { -it },
    ) {
        ultimo?.let { Snackbar(it, Modifier.padding(12.dp).semantics { liveRegion = LiveRegionMode.Polite }) }
    }
}
