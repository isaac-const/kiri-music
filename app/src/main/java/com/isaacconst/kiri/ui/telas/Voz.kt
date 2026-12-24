package com.isaacconst.kiri.ui.telas

import com.isaacconst.kiri.idioma.txt
import com.isaacconst.kiri.idioma.tr
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private enum class Fase { Ouvindo, Pensando, Parado }

/** Idiomas que o reconhecimento de voz aceita para o que a pessoa canta. */
private val idiomas = listOf(txt("Automático") to null, "Português" to "pt-BR", "English" to "en-US", "日本語" to "ja-JP", "Español" to "es-ES")

/**
 * Achar música pela letra: o reconhecimento de fala do próprio Android transforma o que a pessoa canta ou diz em texto,
 * que vira a busca. Cantarolar só a melodia não dá: nenhum serviço que testei reconhece sem chave paga.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolhaVoz(aoTexto: (String) -> Unit, aoFechar: () -> Unit) {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    val escopo = rememberCoroutineScope()
    var fase by remember { mutableStateOf(Fase.Parado) }
    var parcial by remember { mutableStateOf("") }
    var aviso by remember { mutableStateOf<String?>(null) }
    var idioma by rememberSaveable { mutableStateOf<String?>(null) }
    var nivelBruto by remember { mutableFloatStateOf(0f) }
    val disponivel = remember { SpeechRecognizer.isRecognitionAvailable(ctx) }
    val reconhecedor = remember { if (disponivel) SpeechRecognizer.createSpeechRecognizer(ctx) else null }
    var escuta by remember { mutableStateOf<Job?>(null) }
    DisposableEffect(Unit) { onDispose { reconhecedor?.destroy(); escuta?.cancel() } }

    fun parar() {
        escuta?.cancel(); escuta = null
        reconhecedor?.cancel()
        nivelBruto = 0f; fase = Fase.Parado
    }

    fun comecar() {
        val r = reconhecedor ?: return
        parar()
        aviso = null; parcial = ""; fase = Fase.Ouvindo
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rms: Float) { nivelBruto = ((rms + 2f) / 12f).coerceIn(0f, 1f) }
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() { fase = Fase.Pensando; nivelBruto = 0f }
            override fun onEvent(t: Int, p: Bundle?) {}
            override fun onPartialResults(b: Bundle?) {
                b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { parcial = it }
            }
            override fun onResults(b: Bundle?) {
                val texto = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
                if (texto.isBlank()) { fase = Fase.Parado; aviso = SEM_PALAVRAS; return }
                aoTexto(texto); aoFechar()
            }
            override fun onError(erro: Int) {
                nivelBruto = 0f; fase = Fase.Parado
                aviso = when (erro) {
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> SEM_PALAVRAS
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_SERVER -> tr("Sem conexão para reconhecer a voz.")
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> tr("Permita o microfone para achar músicas pela voz.")
                    else -> tr("Não deu para reconhecer agora. Tente de novo.")
                }
            }
        })
        val pedido = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        idioma?.let { pedido.putExtra(RecognizerIntent.EXTRA_LANGUAGE, it) }
        r.startListening(pedido)
    }

    val permissao = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) comecar() else aviso = tr("Permita o microfone para achar músicas pela voz.")
    }
    fun iniciar() {
        if (ContextCompatPermitido(ctx)) comecar() else permissao.launch(Manifest.permission.RECORD_AUDIO)
    }
    LaunchedEffect(Unit) { if (disponivel) iniciar() }

    // O círculo respira enquanto ouve e incha com o volume.
    val nivel by animateFloatAsState(nivelBruto, tween(120), label = "nivel")
    val respiro by rememberInfiniteTransition(label = "respiro").animateFloat(
        1f, 1.1f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "r",
    )
    val ouvindo = fase == Fase.Ouvindo
    val semServico = !disponivel

    ModalBottomSheet(onDismissRequest = { parar(); aoFechar() }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(tr("Achar música"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(200.dp).graphicsLayer { val k = if (ouvindo) respiro + nivel * .35f else 1f; scaleX = k * .86f; scaleY = k * .86f; alpha = if (ouvindo) .16f else .08f }.clip(CircleShape).background(c.primary))
                Box(Modifier.size(150.dp).graphicsLayer { val k = if (ouvindo) respiro + nivel * .22f else 1f; scaleX = k; scaleY = k; alpha = if (ouvindo) .28f else .12f }.clip(CircleShape).background(c.primary))
                FilledIconButton(
                    onClick = {
                        when {
                            ouvindo -> { reconhecedor?.stopListening(); fase = Fase.Pensando }
                            fase == Fase.Parado && !semServico -> iniciar()
                        }
                    },
                    Modifier.size(96.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = c.primary, contentColor = c.onPrimary),
                ) { Icon(if (ouvindo) Icons.Rounded.Stop else Icons.Rounded.Mic, if (ouvindo) tr("Parar de ouvir") else tr("Começar a ouvir"), Modifier.size(40.dp)) }
            }
            Text(
                when {
                    semServico -> tr("Este aparelho não tem reconhecimento de voz instalado.")
                    aviso != null -> aviso!!
                    fase == Fase.Pensando -> tr("Procurando")
                    parcial.isNotBlank() -> parcial
                    ouvindo -> tr("Cante um trecho da letra ou diga o nome da música")
                    else -> tr("Toque no microfone para começar")
                },
                Modifier.heightIn(min = 48.dp), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
                color = if (aviso != null || semServico) c.onSurfaceVariant else c.onSurface,
            )
            if (aviso != null && !semServico) TextButton(onClick = { iniciar() }, Modifier.heightIn(min = 48.dp)) { Text(tr("Tentar de novo")) }
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    idiomas.forEach { (nome, tag) ->
                        FilterChip(
                            selected = idioma == tag, onClick = { if (idioma != tag) { idioma = tag; parar() } },
                            label = { Text(tr(nome), maxLines = 1, softWrap = false) }, modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = c.secondaryContainer, selectedLabelColor = c.onSecondaryContainer),
                        )
                    }
                }
            }
        }
    }
}

private const val SEM_PALAVRAS = "Não ouvi palavras. Cantarolar só a melodia ainda não dá para reconhecer: cante um trecho da letra."

private fun ContextCompatPermitido(ctx: android.content.Context) =
    androidx.core.content.ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
