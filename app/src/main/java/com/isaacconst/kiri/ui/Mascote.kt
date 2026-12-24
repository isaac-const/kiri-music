package com.isaacconst.kiri.ui

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

/** O que o mascote está sentindo; cada um é uma animação em laço. */
enum class HumorMascote { Carregando, Procurando, Erro, SemConexao, Dormindo, Confuso, Feliz }

/*
 * O mascote é desenhado em camadas (nuvem, fone, olhos, boca e objetos), num palco de 120 x 112,
 * com os mesmos traços e cores do ícone. Cada quadro depende só do tempo `t`, em segundos.
 */
private val CONTORNO = Color(0xFF7279B0)
private val CORPO = Color(0xFFF3F3FF)
private val FONE = Color(0xFFBEC4EE)
private val TINTA = Color(0xFF1C1F3A)
private val BOCHECHA = Color(0xFFE7C6F4)
private val LINGUA = Color(0xFFF29CC2)
private val AGUA = Color(0xFF64A8EC)
private val CHUVA = Color(0xFF8489B4)
private val FAISCA = Color(0xFFF2B63D)
private val CORACAO = Color(0xFFE8609B)

/** Velocidade das animações: os períodos abaixo são escritos em tempo normal. */
private const val RITMO = 1.5f

/** Com as animações desligadas no Android, o mascote fica parado numa pose que já conta o que houve. */
@Composable
fun Mascote(humor: HumorMascote, modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    val animar = remember { Settings.Global.getFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f }
    var t by remember { mutableFloatStateOf(0.9f) }
    LaunchedEffect(animar, humor) {
        if (!animar) return@LaunchedEffect
        val inicio = withFrameNanos { it }
        while (true) withFrameNanos { t = (it - inicio) / 1e9f * RITMO }
    }
    val destaque = MaterialTheme.colorScheme.primary
    val apagado = MaterialTheme.colorScheme.onSurfaceVariant
    // Desenho de enfeite: o texto ao lado já diz o que está acontecendo.
    Canvas(modifier.aspectRatio(120f / 112f).clearAndSetSemantics {}) {
        scale(size.width / 120f, pivot = Offset.Zero) {
            when (humor) {
                HumorMascote.Carregando -> carregando(t, destaque)
                HumorMascote.Procurando -> procurando(t, destaque)
                HumorMascote.Erro -> erro(t)
                HumorMascote.SemConexao -> semConexao(t, apagado)
                HumorMascote.Dormindo -> dormindo(t, destaque)
                HumorMascote.Confuso -> confuso(t, destaque)
                HumorMascote.Feliz -> feliz(t)
            }
        }
    }
}

// ---------- tempo ----------

private fun seno(t: Float, periodo: Float) = sin(2f * PI.toFloat() * t / periodo)

/** De 0 a 1 e de volta a cada [periodo], começando em 0: o ritmo de uma respiração. */
private fun folego(t: Float, periodo: Float) = (1f - cos(2f * PI.toFloat() * t / periodo)) / 2f

private fun suave(x: Float) = x.coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }

/** Quanto o olho está fechado (0 a 1): uma piscada rápida a cada [cada] segundos. */
private fun piscada(t: Float, cada: Float): Float {
    val d = abs((t % cada) - (cada - .12f))
    return if (d < .09f) suave(1f - d / .09f) else 0f
}

// ---------- o personagem ----------

private class Pose(
    val dx: Float = 0f, val dy: Float = 0f, val giro: Float = 0f, val sx: Float = 1f, val sy: Float = 1f,
    val copos: Float = 1f, val copoDireitoGiro: Float = 0f, val copoDireitoQueda: Float = 0f,
)

private fun DrawScope.personagem(p: Pose, rosto: DrawScope.() -> Unit) {
    val alto = (-p.dy).coerceIn(0f, 14f)
    drawOval(Color.Black.copy(alpha = .16f - alto * .007f), Offset(34f + p.dx + alto, 96.5f), Size(52f - 2f * alto, 6f))
    withTransform({
        translate(p.dx + 6f, p.dy + 10f)
        rotate(p.giro, Offset(54f, 80f))
        scale(p.sx, p.sy, Offset(54f, 83.5f))
    }) {
        nuvem()
        val arco = Path().apply { moveTo(24f, 64f); cubicTo(24f, 12f, 84f, 12f, 84f, 64f) }
        drawPath(arco, CONTORNO, style = Stroke(9f, cap = StrokeCap.Round))
        drawPath(arco, FONE, style = Stroke(4f, cap = StrokeCap.Round))
        copo(24.5f, 0f, 0f, p.copos)
        copo(83.5f, p.copoDireitoGiro, p.copoDireitoQueda, p.copos)
        rosto()
    }
}

private fun DrawScope.nuvem() {
    drawCircle(CONTORNO, 17.5f, Offset(38f, 62f))
    drawCircle(CONTORNO, 22.5f, Offset(54f, 52f))
    drawCircle(CONTORNO, 17.5f, Offset(70f, 62f))
    drawRoundRect(CONTORNO, Offset(24.5f, 56.5f), Size(59f, 27f), CornerRadius(13.5f))
    drawCircle(CORPO, 14f, Offset(38f, 62f))
    drawCircle(CORPO, 19f, Offset(54f, 52f))
    drawCircle(CORPO, 14f, Offset(70f, 62f))
    drawRoundRect(CORPO, Offset(28f, 60f), Size(52f, 20f), CornerRadius(10f))
}

private fun DrawScope.copo(x: Float, giro: Float, queda: Float, escala: Float) {
    withTransform({
        translate(0f, queda)
        rotate(giro, Offset(x, 58f))
        scale(escala, escala, Offset(x, 64.5f))
    }) {
        drawRoundRect(CONTORNO, Offset(x - 7.25f, 53.25f), Size(14.5f, 22.5f), CornerRadius(7.25f))
        drawRoundRect(FONE, Offset(x - 3.75f, 56.75f), Size(7.5f, 15.5f), CornerRadius(3.75f))
    }
}

private fun DrawScope.bochechas(forca: Float = 1f) {
    drawOval(BOCHECHA.copy(alpha = forca.coerceIn(0f, 1f)), Offset(37.2f, 67.7f), Size(7.6f, 4.6f))
    drawOval(BOCHECHA.copy(alpha = forca.coerceIn(0f, 1f)), Offset(63.2f, 67.7f), Size(7.6f, 4.6f))
}

private fun DrawScope.curva(x0: Float, y0: Float, cx: Float, cy: Float, x1: Float, y1: Float, cor: Color = TINTA, grossura: Float = 2.8f) {
    drawPath(Path().apply { moveTo(x0, y0); quadraticTo(cx, cy, x1, y1) }, cor, style = Stroke(grossura, cap = StrokeCap.Round))
}

private fun DrawScope.olhosFelizes() {
    curva(43.5f, 65.5f, 47f, 61f, 50.5f, 65.5f, grossura = 3f)
    curva(57.5f, 65.5f, 61f, 61f, 64.5f, 65.5f, grossura = 3f)
}

private fun DrawScope.olhosDormindo() {
    curva(43.5f, 63.5f, 47f, 67f, 50.5f, 63.5f)
    curva(57.5f, 63.5f, 61f, 67f, 64.5f, 63.5f)
}

private fun DrawScope.olho(x: Float, y: Float, raio: Float, fechado: Float) {
    if (fechado > .8f) {
        drawLine(TINTA, Offset(x - raio, y), Offset(x + raio, y), 2.4f, StrokeCap.Round)
        return
    }
    val ry = raio * 1.22f * (1f - fechado)
    drawOval(TINTA, Offset(x - raio, y - ry), Size(raio * 2f, ry * 2f))
    if (fechado < .4f) {
        drawCircle(Color.White, raio * .36f, Offset(x + raio * .32f, y - ry * .38f))
        drawCircle(Color.White.copy(alpha = .8f), raio * .17f, Offset(x - raio * .34f, y + ry * .34f))
    }
}

private fun DrawScope.olhosAbertos(olharX: Float = 0f, olharY: Float = 0f, fechado: Float = 0f, esquerdo: Float = 3.1f, direito: Float = 3.1f) {
    olho(47f + olharX, 64f + olharY, esquerdo, fechado)
    olho(61f + olharX, 64f + olharY, direito, fechado)
}

/** Sobrancelhas com a ponta de dentro levantada: preocupação. */
private fun DrawScope.sobrancelhas(sobe: Float = 0f) {
    drawLine(TINTA, Offset(42.8f, 58.6f - sobe), Offset(49.4f, 55.8f - sobe), 1.8f, StrokeCap.Round)
    drawLine(TINTA, Offset(58.6f, 55.8f - sobe), Offset(65.2f, 58.6f - sobe), 1.8f, StrokeCap.Round)
}

private fun DrawScope.sorriso() = curva(51f, 70f, 54f, 73.4f, 57f, 70f, grossura = 2.6f)

private fun DrawScope.bocaCantando(abertura: Float) {
    val h = 3f + 4.4f * abertura.coerceIn(0f, 1f)
    val w = 6.4f - 1.2f * abertura.coerceIn(0f, 1f)
    val caixa = Rect(Offset(54f - w / 2f, 69.6f), Size(w, h))
    drawOval(TINTA, caixa.topLeft, caixa.size)
    if (abertura > .35f) clipPath(Path().apply { addOval(caixa) }) {
        drawOval(LINGUA, Offset(54f - 2.4f, caixa.bottom - 2.2f), Size(4.8f, 4f))
    }
}

private fun DrawScope.bocaAberta() {
    val boca = Path().apply { moveTo(49.6f, 69.6f); quadraticTo(54f, 70.6f, 58.4f, 69.6f); quadraticTo(57.6f, 77f, 54f, 77f); quadraticTo(50.4f, 77f, 49.6f, 69.6f); close() }
    drawPath(boca, TINTA)
    clipPath(boca) { drawOval(LINGUA, Offset(50.8f, 74f), Size(6.4f, 5f)) }
}

private fun DrawScope.bocaTriste(treme: Float = 0f) = curva(50.6f + treme, 73.6f, 54f - treme, 69.2f, 57.4f + treme, 73.6f, grossura = 2.6f)

private fun DrawScope.bocaOndulada(fase: Float) {
    val d = 1.5f * sin(fase)
    drawPath(
        Path().apply { moveTo(49f, 72f); quadraticTo(51.5f, 70f - d, 54f, 72f); quadraticTo(56.5f, 74f + d, 59f, 72f) },
        TINTA, style = Stroke(2.3f, cap = StrokeCap.Round),
    )
}

// ---------- objetos ----------

private fun DrawScope.nota(x: Float, y: Float, escala: Float, cor: Color, dupla: Boolean) {
    withTransform({ translate(x, y); scale(escala, escala, Offset.Zero) }) {
        fun cabeca(cx: Float, cy: Float) = withTransform({ rotate(-22f, Offset(cx, cy)) }) { drawOval(cor, Offset(cx - 3f, cy - 2.2f), Size(6f, 4.4f)) }
        cabeca(0f, 0f)
        drawLine(cor, Offset(2.6f, -.5f), Offset(2.6f, -11f), 1.6f, StrokeCap.Round)
        if (dupla) {
            cabeca(9f, -2f)
            drawLine(cor, Offset(11.6f, -2.5f), Offset(11.6f, -13f), 1.6f, StrokeCap.Round)
            drawLine(cor, Offset(2.6f, -11f), Offset(11.6f, -13f), 2.8f, StrokeCap.Round)
        } else curva(2.6f, -11f, 8f, -9f, 7f, -4f, cor, 1.8f)
    }
}

private fun DrawScope.letraZ(x: Float, y: Float, lado: Float, cor: Color) {
    val z = Path().apply { moveTo(x, y); lineTo(x + lado, y); lineTo(x, y + lado); lineTo(x + lado, y + lado) }
    drawPath(z, cor, style = Stroke(1.2f + lado * .12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.interrogacao(x: Float, y: Float, escala: Float, cor: Color) {
    withTransform({ translate(x, y); scale(escala, escala, Offset.Zero) }) {
        val gancho = Path().apply { moveTo(-4.5f, -6f); cubicTo(-4.5f, -13f, 5.5f, -13f, 5f, -6.5f); cubicTo(4.8f, -3f, 0f, -3f, 0f, 1.5f) }
        drawPath(gancho, cor, style = Stroke(2.8f, cap = StrokeCap.Round))
        drawCircle(cor, 1.8f, Offset(0f, 7f))
    }
}

private fun DrawScope.coracao(x: Float, y: Float, escala: Float, cor: Color) {
    withTransform({ translate(x, y); scale(escala, escala, Offset.Zero) }) {
        drawPath(Path().apply {
            moveTo(0f, 4.5f)
            cubicTo(-9f, -1f, -5f, -8f, 0f, -3.5f)
            cubicTo(5f, -8f, 9f, -1f, 0f, 4.5f)
            close()
        }, cor)
    }
}

private fun DrawScope.gota(x: Float, y: Float, escala: Float, cor: Color) {
    withTransform({ translate(x, y); scale(escala, escala, Offset.Zero) }) {
        drawPath(Path().apply { moveTo(0f, -4f); cubicTo(1f, -1.5f, 2.6f, 0f, 2.6f, 1.6f); cubicTo(2.6f, 5f, -2.6f, 5f, -2.6f, 1.6f); cubicTo(-2.6f, 0f, -1f, -1.5f, 0f, -4f); close() }, cor)
    }
}

// ---------- humores ----------

/** Ouvindo música enquanto espera: balança no ritmo, canta e solta notas. */
private fun DrawScope.carregando(t: Float, destaque: Color) {
    val batida = .6f
    val fase = (t % batida) / batida
    val salto = sin(PI.toFloat() * fase)
    val perto = minOf(fase, 1f - fase) * batida
    val amassa = exp(-(perto / .075f) * (perto / .075f))
    val olhando = (t % 4.8f) in 3.2f..4.6f
    personagem(Pose(dy = -3.4f * salto, giro = 4.5f * seno(t, batida * 4f), sx = 1f + .035f * amassa - .012f * salto, sy = 1f - .045f * amassa + .016f * salto, copos = 1f + .08f * amassa)) {
        if (olhando) {
            val lado = if (((t / 4.8f).toInt()) % 2 == 0) -1f else 1f
            olhosAbertos(olharX = 1.6f * lado, olharY = -1.2f, fechado = piscada(t - 3.2f, .9f))
        } else olhosFelizes()
        bochechas()
        if (olhando) sorriso() else bocaCantando(folego(t, batida))
    }
    for (k in 0..2) {
        val volta = t / 1.8f + k / 3f
        val p = volta - floor(volta)
        val lado = if ((floor(volta).toInt() + k) % 2 == 0) -1f else 1f
        val some = minOf(1f, p * 6f, (1f - p) * 2.6f)
        nota(60f + lado * (38f + 8f * p) + 3f * sin(p * 7f) - 4f, 62f - 44f * p, .65f + .35f * p, (if (k == 1) CONTORNO else destaque).copy(alpha = some), dupla = k == 2)
    }
}

/** Passeia uma lupa na frente do rosto; o olho que fica atrás dela aparece aumentado. */
private fun DrawScope.procurando(t: Float, destaque: Color) {
    val periodo = 4f
    val anda = seno(t, periodo)
    val lupaX = 64f + 22f * anda
    val lupaY = 75f + 5f * seno(t, periodo / 2f)
    val giro = 5f * anda
    val fechado = piscada(t, 3.1f)
    personagem(Pose(dy = .9f * seno(t, 1.6f), giro = giro)) {
        olhosAbertos(olharX = 1.8f * anda, olharY = .9f * seno(t, periodo / 2f), fechado = fechado)
        bochechas()
        drawCircle(TINTA, 2f, Offset(54f, 72.4f))
    }
    val centro = Offset(lupaX, lupaY)
    val vidro = Path().apply { addOval(Rect(centro, 11f)) }
    clipPath(vidro) {
        drawRect(CORPO, Offset(centro.x - 11f, centro.y - 11f), Size(22f, 22f))
        for (x in floatArrayOf(53f, 67f)) {
            val olhoNoPalco = Offset(x + 1.8f * anda + giro * .28f, 74f + .9f * seno(t, periodo / 2f))
            val longe = hypot(olhoNoPalco.x - centro.x, olhoNoPalco.y - centro.y)
            if (longe < 13f) olho(centro.x + (olhoNoPalco.x - centro.x) * .8f, centro.y + (olhoNoPalco.y - centro.y) * .8f, 4.8f, fechado)
        }
        drawRect(AGUA.copy(alpha = .12f), Offset(centro.x - 11f, centro.y - 11f), Size(22f, 22f))
    }
    drawLine(CONTORNO, Offset(centro.x + 8.4f, centro.y + 8.4f), Offset(centro.x + 16f, centro.y + 16f), 5f, StrokeCap.Round)
    drawCircle(TINTA, 11f, centro, style = Stroke(2.6f))
    drawArc(Color.White, 195f, 70f, false, Offset(centro.x - 8f, centro.y - 8f), Size(16f, 16f), style = Stroke(1.6f, cap = StrokeCap.Round))
    for (k in 0..2) {
        val sobe = maxOf(0f, sin(2f * PI.toFloat() * (t / 1.2f - k * .16f)))
        drawCircle(destaque.copy(alpha = .45f + .55f * sobe), 3f, Offset(48f + 12f * k, 20f - 5f * sobe))
    }
}

/** Deu errado: murcho, com o fone caindo, uma lágrima e uma nuvem de chuva só para ele. */
private fun DrawScope.erro(t: Float) {
    val ar = folego(t, 3.6f)
    val ciclo = (t % 3.6f) / 3.6f
    val treme = if (ciclo in .28f..(.42f)) .7f * seno(t, .12f) else 0f
    val nuvemX = 3f * seno(t, 5f)
    personagem(Pose(sx = 1.035f - .025f * ar, sy = .945f + .035f * ar, copoDireitoGiro = -24f + 2f * seno(t, 1.8f), copoDireitoQueda = 5f)) {
        olhosAbertos(olharY = .9f, fechado = piscada(t, 2.8f), esquerdo = 3f, direito = 3f)
        sobrancelhas()
        bochechas(.55f)
        bocaTriste(treme)
        if (ciclo in .45f..(.9f)) {
            val p = (ciclo - .45f) / .45f
            gota(44f, 68.5f + 11f * p * p, .5f + .4f * minOf(1f, p * 3f), AGUA.copy(alpha = minOf(1f, (1f - p) * 3f)))
        }
    }
    for (k in 0..4) {
        val volta = t / .8f + k * .37f
        val p = volta - floor(volta)
        val x = 47f + 6.5f * k + nuvemX - 2.5f * p
        val y = 18f + 13f * p
        drawLine(AGUA.copy(alpha = minOf(1f, p * 6f, (1f - p) * 4f)), Offset(x, y), Offset(x - 1.4f, y + 5f), 2.4f, StrokeCap.Round)
    }
    withTransform({ translate(nuvemX, -2f) }) {
        drawCircle(CHUVA, 7f, Offset(50f, 14f))
        drawCircle(CHUVA, 9.5f, Offset(61f, 11f))
        drawCircle(CHUVA, 6.5f, Offset(71f, 15f))
        drawRoundRect(CHUVA, Offset(43f, 13f), Size(35f, 9f), CornerRadius(4.5f))
    }
}

/** Sem conexão: o cabo do fone desplugado balançando, e ele sem entender. */
private fun DrawScope.semConexao(t: Float, apagado: Color) {
    val ciclo = t % 5f
    // Olha para o plugue, depois para quem está vendo.
    val paraOPlugue = suave(ciclo * 3f) - suave((ciclo - 2.8f) * 3f)
    val balanco = .32f * seno(t, 1.9f)
    personagem(Pose(giro = 3.5f * paraOPlugue, sy = .985f + .02f * folego(t, 3f), sx = 1f)) {
        olhosAbertos(olharX = 2f * paraOPlugue, olharY = 1.2f * paraOPlugue, fechado = piscada(t, 2.6f))
        sobrancelhas(sobe = .8f * (1f - paraOPlugue))
        bochechas(.7f)
        bocaOndulada(t * 4f)
    }
    val saida = Offset(89.5f, 84f)
    val ponta = Offset(saida.x + 15f * sin(balanco) + 6f, saida.y + 12f * cos(balanco))
    drawPath(
        Path().apply { moveTo(saida.x, saida.y); cubicTo(saida.x, saida.y + 14f, ponta.x - 1f, ponta.y - 12f, ponta.x, ponta.y - 4f) },
        CONTORNO, style = Stroke(2.2f, cap = StrokeCap.Round),
    )
    withTransform({ rotate(-balanco * 40f, Offset(ponta.x, ponta.y - 4f)) }) {
        drawRoundRect(CONTORNO, Offset(ponta.x - 3.5f, ponta.y - 5f), Size(7f, 8f), CornerRadius(2f))
        drawRect(FAISCA, Offset(ponta.x - 1.3f, ponta.y + 3f), Size(2.6f, 5f))
    }
    val faisca = (t % 1.9f)
    if (faisca < .32f) {
        val abre = 2.5f + 14f * faisca
        for ((ax, ay) in listOf(-1f to .5f, 1f to .5f, -.6f to 1f, .6f to 1f)) {
            drawLine(FAISCA.copy(alpha = 1f - faisca / .32f), Offset(ponta.x + ax * abre, ponta.y + 6f + ay * abre), Offset(ponta.x + ax * (abre + 3f), ponta.y + 6f + ay * (abre + 3f)), 1.4f, StrokeCap.Round)
        }
    }
    val pisca = apagado.copy(alpha = .35f + .65f * folego(t, 1.6f))
    for (k in 1..3) drawArc(pisca, 225f, 90f, false, Offset(60f - 6f * k, 24f - 6f * k), Size(12f * k, 12f * k), style = Stroke(2.6f, cap = StrokeCap.Round))
    drawCircle(pisca, 2f, Offset(60f, 23f))
    drawLine(pisca, Offset(49f, 6f), Offset(71f, 24f), 2.6f, StrokeCap.Round)
}

/** Nada por aqui ainda: cochila, respirando fundo, com bolhinha e zzz. */
private fun DrawScope.dormindo(t: Float, destaque: Color) {
    val ar = folego(t, 3.8f)
    personagem(Pose(giro = -6f + 1.2f * seno(t, 3.8f), sx = 1.045f - .045f * ar, sy = .935f + .065f * ar)) {
        olhosDormindo()
        bochechas()
        drawCircle(TINTA, 1.3f + 1.2f * ar, Offset(54f, 72.6f))
        val raio = 1.6f + 4.6f * ar
        val centro = Offset(57.5f + raio * .75f, 71.5f + raio * .45f)
        drawCircle(AGUA.copy(alpha = .28f), raio, centro)
        drawCircle(AGUA, raio, centro, style = Stroke(.9f))
        drawCircle(Color.White, raio * .2f, Offset(centro.x - raio * .35f, centro.y - raio * .35f))
    }
    for (k in 0..2) {
        val volta = t / 3.3f + k / 3f
        val p = volta - floor(volta)
        val some = minOf(1f, p * 5f, (1f - p) * 2.5f)
        letraZ(80f + 22f * p + 3f * sin(p * 9f), 38f - 32f * p, 3.5f + 5.5f * p, destaque.copy(alpha = some))
    }
}

/** A busca não achou: inclina a cabeça, olha para os lados e pergunta. */
private fun DrawScope.confuso(t: Float, destaque: Color) {
    val lado = seno(t, 3.2f)
    personagem(Pose(giro = 8f * lado, dy = -1.2f * folego(t, 1.6f))) {
        olhosAbertos(olharX = 2f * seno(t, 2.3f), olharY = -.6f, fechado = piscada(t, 2.9f), esquerdo = 3.6f, direito = 2.7f)
        drawLine(TINTA, Offset(43f, 57f), Offset(50.5f, 55.6f), 1.8f, StrokeCap.Round)
        drawLine(TINTA, Offset(58.5f, 57.8f), Offset(65f, 58.6f), 1.8f, StrokeCap.Round)
        bochechas(.8f)
        curva(50.5f, 73f, 54f, 71f, 58f, 71.6f, grossura = 2.4f)
    }
    for ((k, ponto) in listOf(Offset(98f, 28f), Offset(20f, 34f)).withIndex()) {
        val p = ((t + k * 1.2f) % 2.4f) / 2.4f
        val nasce = suave(p / .18f)
        val some = 1f - suave((p - .72f) / .2f)
        if (some > 0f) interrogacao(ponto.x, ponto.y - 5f * p, (if (k == 0) 1.15f else .85f) * (.5f + .5f * nasce), destaque.copy(alpha = nasce * some))
    }
}

/** Deu certo: pula, ri e solta corações. */
private fun DrawScope.feliz(t: Float) {
    val p = (t % 1.3f) / 1.3f
    val alto = if (p < .6f) sin(PI.toFloat() * p / .6f) else 0f
    val chao = if (p >= .6f) sin(PI.toFloat() * (p - .6f) / .4f) else 0f
    personagem(Pose(dy = -12f * alto, sx = 1f - .03f * alto + .07f * chao, sy = 1f + .045f * alto - .085f * chao)) {
        olhosFelizes()
        bochechas()
        bocaAberta()
    }
    for (k in 0..3) {
        val volta = t / 2.2f + k / 4f
        val q = volta - floor(volta)
        val lado = if (k % 2 == 0) -1f else 1f
        val some = minOf(1f, q * 6f, (1f - q) * 2.4f)
        coracao(60f + lado * (38f + 7f * sin(q * 5f + k)), 66f - 46f * q, .55f + .5f * q, CORACAO.copy(alpha = some))
    }
}
