package com.isaacconst.kiri.ui

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.isaacconst.kiri.idioma.tr
import kotlinx.coroutines.delay

/**
 * Enquanto carrega: o mascote animado. Só aparece depois de um instante, para uma espera curta não piscar na tela,
 * mas o lugar dele fica reservado desde o começo.
 */
@Composable
fun Esperando(modifier: Modifier = Modifier, texto: String? = null, humor: HumorMascote = HumorMascote.Carregando) {
    var mostrar by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(180L); mostrar = true }
    val alfa by animateFloatAsState(if (mostrar) 1f else 0f, tween(180), label = "esperando")
    Column(
        modifier.fillMaxWidth().padding(vertical = 24.dp).graphicsLayer { alpha = alfa }
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Mascote(humor, Modifier.width(132.dp))
        Text(texto ?: tr("Carregando"), Modifier.padding(top = 10.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

/** Sem rede o mascote mostra o cabo solto; com rede, o erro é outro. */
@Composable
fun humorDoErro(): HumorMascote {
    val contexto = LocalContext.current
    return remember {
        val rede = contexto.getSystemService(ConnectivityManager::class.java)
        val ligada = rede?.getNetworkCapabilities(rede.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        if (ligada) HumorMascote.Erro else HumorMascote.SemConexao
    }
}

/** Uma tela que não carregou: o que aconteceu e, quando dá, o botão de tentar de novo. */
@Composable
fun Falhou(mensagem: String, modifier: Modifier = Modifier, aoTentar: (() -> Unit)? = null) {
    Column(modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Mascote(humorDoErro(), Modifier.width(144.dp))
        Text(mensagem, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (aoTentar != null) TextButton(onClick = aoTentar, Modifier.padding(top = 4.dp).heightIn(min = 48.dp)) { Text(tr("Tentar de novo")) }
    }
}
