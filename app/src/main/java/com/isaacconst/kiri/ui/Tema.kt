package com.isaacconst.kiri.ui

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.isaacconst.kiri.dados.Ajustes
import com.isaacconst.kiri.dados.CorFixa
import com.isaacconst.kiri.dados.Intensidade
import com.isaacconst.kiri.dados.Tema
import com.materialkolor.DynamicMaterialExpressiveTheme
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import com.materialkolor.dynamiccolor.ColorSpec
import kotlin.math.floor

fun Intensidade.estilo(): PaletteStyle = when (this) {
    Intensidade.Fiel -> PaletteStyle.Content
    Intensidade.Suave -> PaletteStyle.TonalSpot
    Intensidade.Vibrante -> PaletteStyle.Vibrant
    Intensidade.Expressiva -> PaletteStyle.Expressive
}

/**
 * A cor do app muda em poucos degraus, não a cada quadro: cada degrau refaz as cores de tudo o que está na tela,
 * e fazer isso uns 36 vezes (600 ms a 60 quadros por segundo) a cada troca de música travava a interface.
 */
private val EtapasDeCor = Easing { f -> floor(f * 4f) / 4f }

/**
 * As cores que a capa dá ao app: a principal e um acento de outro matiz (o que dá o toque diferente,
 * como o coração e os destaques). As demais funções saem da principal, para tudo combinar.
 */
data class Paleta(val principal: Color, val acento: Color? = null) {
    companion object {
        /** Do que o extrator devolve (já em ordem de importância): o acento é a primeira cor viva de outro matiz. */
        fun deCores(cores: List<Color>): Paleta? {
            val base = cores.firstOrNull() ?: return null
            fun hsv(c: Color) = FloatArray(3).also { android.graphics.Color.colorToHSV(c.toArgb(), it) }
            fun longe(a: Color, b: Color): Boolean { val d = kotlin.math.abs(hsv(a)[0] - hsv(b)[0]); return minOf(d, 360f - d) >= 35f }
            val acento = cores.drop(1).firstOrNull { c -> hsv(c).let { it[1] >= .25f && it[2] >= .25f } && longe(c, base) }
            return Paleta(base, acento)
        }
    }
}

/**
 * Cor só para tingir os fundos: o matiz da principal com pouca saturação. Os esquemas Material You deixam
 * fundos e cartões quase cinza; assim eles ficam com o tom da capa e o app todo muda com ela, não só os botões.
 */
private fun Color.neutra(forca: Float): Color {
    val maior = maxOf(red, green, blue)
    val menor = minOf(red, green, blue)
    val d = maior - menor
    val matiz = when {
        d == 0f -> 0f
        maior == red -> 60f * (((green - blue) / d + 6f) % 6f)
        maior == green -> 60f * ((blue - red) / d + 2f)
        else -> 60f * ((red - green) / d + 4f)
    }
    val saturacao = if (maior == 0f) 0f else d / maior
    return Color.hsv(matiz.coerceIn(0f, 359.9f), minOf(saturacao, .45f) * forca, .5f)
}

/** Neutros tingidos só no estilo Fiel; os outros estilos mantêm os fundos discretos do Material You. */
fun Paleta.neutro(ajustes: Ajustes): Color? = if (ajustes.intensidade == Intensidade.Fiel) principal.neutra(.8f) else null
fun Paleta.neutroVariante(ajustes: Ajustes): Color? = if (ajustes.intensidade == Intensidade.Fiel) principal.neutra(.6f) else null

@Composable
fun Paleta.esquema(ajustes: Ajustes, escuro: Boolean = ajustes.escuro()): ColorScheme = esquemaDe(ajustes, escuro)

/** O mesmo esquema, fora do Compose: o teste de contraste mede as cores que o app usa de verdade. */
fun Paleta.esquemaDe(ajustes: Ajustes, escuro: Boolean): ColorScheme = dynamicColorScheme(
    seedColor = principal, isDark = escuro, tertiary = acento,
    neutral = neutro(ajustes), neutralVariant = neutroVariante(ajustes), contrastLevel = ajustes.contraste(),
    style = ajustes.intensidade.estilo(), specVersion = ColorSpec.SpecVersion.SPEC_2021,
)

/** Razão de contraste do WCAG entre duas cores opacas (de 1 a 21). */
fun contraste(a: Color, b: Color): Float {
    val x = a.luminance()
    val y = b.luminance()
    return (maxOf(x, y) + .05f) / (minOf(x, y) + .05f)
}

/**
 * Cor de botão ou progresso sobre um fundo colorido, com o par que vai em cima dela. No alto contraste o fundo
 * pode ficar tão forte quanto o destaque; aí valem as cores de texto do próprio fundo.
 */
fun ColorScheme.destaqueSobre(fundo: Color, sobre: Color): Pair<Color, Color> =
    if (contraste(primary, fundo) >= 3f) primary to onPrimary else sobre to fundo

/** Tom do topo do player: o mais forte possível que ainda deixa o texto de apoio legível sobre ele. */
fun ColorScheme.topoTingido(): Color {
    var alfa = .55f
    while (alfa > 0f) {
        val cor = primaryContainer.copy(alpha = alfa).compositeOver(surface)
        if (contraste(onSurfaceVariant, cor) >= 4.6f && contraste(onSurface, cor) >= 4.6f) return cor
        alfa -= .05f
    }
    return surface
}

/** O estilo Fiel escolhe cores de texto no limite de 4,5:1; um pouco mais de contraste deixa tudo legível sem apagar o tom. */
fun Ajustes.contraste(): Double = when {
    altoContraste -> 1.0
    intensidade == Intensidade.Fiel -> 0.35
    else -> 0.0
}

/** A cor usada quando a da música está desligada: uma das prontas ou a que a pessoa escolheu. */
fun Ajustes.sementeFixa(): Color = if (corFixa == CorFixa.Propria) Color(corPropria) else corFixa.semente

@Composable
fun Ajustes.escuro(): Boolean = when (tema) {
    Tema.Claro -> false
    Tema.Escuro -> true
    Tema.Sistema -> isSystemInDarkTheme()
}

/** Tema do app: gera o esquema Material You inteiro a partir de uma cor semente (capa tocando ou cor fixa). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KiriTema(ajustes: Ajustes, paleta: Paleta, conteudo: @Composable () -> Unit) {
    DynamicMaterialExpressiveTheme(
        seedColor = paleta.principal,
        tertiary = paleta.acento,
        neutral = paleta.neutro(ajustes),
        neutralVariant = paleta.neutroVariante(ajustes),
        contrastLevel = ajustes.contraste(),
        isDark = ajustes.escuro(),
        isAmoled = ajustes.pretoTotal,
        style = ajustes.intensidade.estilo(),
        specVersion = ColorSpec.SpecVersion.SPEC_2021,
        animate = true,
        animationSpec = tween(280, easing = EtapasDeCor),
        content = conteudo,
    )
}
