package com.isaacconst.kiri.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.isaacconst.kiri.Repetir
import com.isaacconst.kiri.dados.BotoesPlayer
import com.isaacconst.kiri.idioma.tr

/** Um botão dos controles: muda a curvatura quando é apertado, como pede o Material 3 Expressive. */
@Composable
private fun Botao(
    icone: ImageVector, descricao: String, largura: Dp, altura: Dp, raio: Dp, fundo: Color, cor: Color, tamanhoIcone: Dp, aoClicar: (() -> Unit)?,
) {
    val toque = remember { MutableInteractionSource() }
    val apertado by toque.collectIsPressedAsState()
    val r by animateDpAsState(if (apertado) raio / 2 else raio, label = "raio")
    val forma = RoundedCornerShape(r)
    val tamanho = Modifier.size(largura, altura)
    val conteudo: @Composable () -> Unit = {
        Box(contentAlignment = Alignment.Center) {
            // O ícone novo cresce com mola e o antigo encolhe rápido (play vira pausa sem esmaecer).
            AnimatedContent(
                icone, label = "icone",
                transitionSpec = { (scaleIn(spring(dampingRatio = .6f, stiffness = 600f), .5f)) togetherWith scaleOut(tween(90), .5f) },
            ) { Icon(it, descricao, Modifier.size(tamanhoIcone)) }
        }
    }
    if (aoClicar == null) Surface(shape = forma, color = fundo, contentColor = cor, modifier = tamanho) { conteudo() }
    else Surface(onClick = aoClicar, interactionSource = toque, shape = forma, color = fundo, contentColor = cor, modifier = tamanho, content = conteudo)
}

/** O que os botões do player fazem. Sem ações, é só uma prévia (na Aparência). */
class AcoesControles(val aleatorio: () -> Unit, val anterior: () -> Unit, val tocarPausar: () -> Unit, val proxima: () -> Unit, val repetir: () -> Unit)

/**
 * Aleatório, anterior, tocar, próxima e repetir no desenho escolhido. Em telas estreitas os cinco encolhem
 * juntos, para o aleatório e o repetir nunca saírem da tela.
 */
@Composable
fun ControlesPlayer(estilo: BotoesPlayer, tocando: Boolean, aleatorio: Boolean, repetir: Repetir, modifier: Modifier = Modifier, acoes: AcoesControles? = null) {
    val c = MaterialTheme.colorScheme
    val tocarIcone = if (tocando) Icons.Rounded.Pause else Icons.Rounded.PlayArrow
    val tocarTexto = if (tocando) tr("Pausar") else tr("Tocar")
    val rep = repetir != Repetir.Nao
    val repIcone = if (repetir == Repetir.Uma) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
    val repTexto = when (repetir) { Repetir.Nao -> tr("Repetir a fila"); Repetir.Tudo -> tr("Repetir só esta música"); Repetir.Uma -> tr("Desligar repetir") }
    val aleTexto = if (aleatorio) tr("Desligar aleatório") else tr("Ligar aleatório")
    val anterior = tr("Música anterior")
    val proxima = tr("Próxima música")
    // Largura de cada desenho em tamanho cheio.
    val cheia = when (estilo) { BotoesPlayer.Juntos -> 384.dp; BotoesPlayer.Circulos -> 372.dp; BotoesPlayer.Simples -> 352.dp; BotoesPlayer.Grandes -> 384.dp }
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val k = (maxWidth / cheia).coerceAtMost(1f)
        /** Aleatório e repetir: com um fundo quando ligados, para não depender só da cor. */
        @Composable
        fun Lado(icone: ImageVector, texto: String, ligado: Boolean, largura: Dp, altura: Dp, raio: Dp, desligado: Color, aoClicar: (() -> Unit)?) =
            Botao(icone, texto, largura * k, altura * k, raio * k, if (ligado) c.secondaryContainer else desligado, if (ligado) c.onSecondaryContainer else c.onSurfaceVariant, 24.dp * k, aoClicar)
        Row(
            horizontalArrangement = Arrangement.spacedBy((if (estilo == BotoesPlayer.Circulos) 12.dp else if (estilo == BotoesPlayer.Grandes) 8.dp else 6.dp) * k),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (estilo) {
                BotoesPlayer.Juntos -> {
                    Lado(Icons.Rounded.Shuffle, aleTexto, aleatorio, 52.dp, 64.dp, 20.dp, c.surfaceContainerHigh, acoes?.aleatorio)
                    Botao(Icons.Rounded.SkipPrevious, anterior, 72.dp * k, 80.dp * k, 24.dp * k, c.surfaceContainerHighest, c.onSurface, 32.dp * k, acoes?.anterior)
                    Botao(tocarIcone, tocarTexto, 112.dp * k, 96.dp * k, 32.dp * k, c.primary, c.onPrimary, 44.dp * k, acoes?.tocarPausar)
                    Botao(Icons.Rounded.SkipNext, proxima, 72.dp * k, 80.dp * k, 24.dp * k, c.surfaceContainerHighest, c.onSurface, 32.dp * k, acoes?.proxima)
                    Lado(repIcone, repTexto, rep, 52.dp, 64.dp, 20.dp, c.surfaceContainerHigh, acoes?.repetir)
                }
                BotoesPlayer.Circulos -> {
                    Lado(Icons.Rounded.Shuffle, aleTexto, aleatorio, 48.dp, 48.dp, 24.dp, Color.Transparent, acoes?.aleatorio)
                    Botao(Icons.Rounded.SkipPrevious, anterior, 68.dp * k, 68.dp * k, 34.dp * k, c.surfaceContainerHighest, c.onSurface, 32.dp * k, acoes?.anterior)
                    Botao(tocarIcone, tocarTexto, 92.dp * k, 92.dp * k, 46.dp * k, c.primary, c.onPrimary, 44.dp * k, acoes?.tocarPausar)
                    Botao(Icons.Rounded.SkipNext, proxima, 68.dp * k, 68.dp * k, 34.dp * k, c.surfaceContainerHighest, c.onSurface, 32.dp * k, acoes?.proxima)
                    Lado(repIcone, repTexto, rep, 48.dp, 48.dp, 24.dp, Color.Transparent, acoes?.repetir)
                }
                BotoesPlayer.Simples -> {
                    Lado(Icons.Rounded.Shuffle, aleTexto, aleatorio, 48.dp, 48.dp, 24.dp, Color.Transparent, acoes?.aleatorio)
                    Botao(Icons.Rounded.SkipPrevious, anterior, 72.dp * k, 80.dp * k, 36.dp * k, Color.Transparent, c.onSurface, 44.dp * k, acoes?.anterior)
                    Botao(tocarIcone, tocarTexto, 88.dp * k, 88.dp * k, 44.dp * k, Color.Transparent, c.onSurface, 68.dp * k, acoes?.tocarPausar)
                    Botao(Icons.Rounded.SkipNext, proxima, 72.dp * k, 80.dp * k, 36.dp * k, Color.Transparent, c.onSurface, 44.dp * k, acoes?.proxima)
                    Lado(repIcone, repTexto, rep, 48.dp, 48.dp, 24.dp, Color.Transparent, acoes?.repetir)
                }
                BotoesPlayer.Grandes -> {
                    Lado(Icons.Rounded.Shuffle, aleTexto, aleatorio, 44.dp, 44.dp, 22.dp, Color.Transparent, acoes?.aleatorio)
                    Botao(Icons.Rounded.SkipPrevious, anterior, 68.dp * k, 88.dp * k, 34.dp * k, c.secondaryContainer, c.onSecondaryContainer, 34.dp * k, acoes?.anterior)
                    Botao(tocarIcone, tocarTexto, 128.dp * k, 88.dp * k, 44.dp * k, c.primary, c.onPrimary, 48.dp * k, acoes?.tocarPausar)
                    Botao(Icons.Rounded.SkipNext, proxima, 68.dp * k, 88.dp * k, 34.dp * k, c.secondaryContainer, c.onSecondaryContainer, 34.dp * k, acoes?.proxima)
                    Lado(repIcone, repTexto, rep, 44.dp, 44.dp, 22.dp, Color.Transparent, acoes?.repetir)
                }
            }
        }
    }
}
