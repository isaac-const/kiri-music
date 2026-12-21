package com.isaacconst.kiri.ui

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.isaacconst.kiri.dados.Ajustes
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
    val h = FloatArray(3)
    android.graphics.Color.colorToHSV(toArgb(), h)
    return Color.hsv(h[0], minOf(h[1], .45f) * forca, .5f)
}

/** Neutros tingidos só no estilo Fiel; os outros estilos mantêm os fundos discretos do Material You. */
fun Paleta.neutro(ajustes: Ajustes): Color? = if (ajustes.intensidade == Intensidade.Fiel) principal.neutra(.8f) else null
fun Paleta.neutroVariante(ajustes: Ajustes): Color? = if (ajustes.intensidade == Intensidade.Fiel) principal.neutra(.6f) else null

@Composable
fun Paleta.esquema(ajustes: Ajustes, escuro: Boolean = ajustes.escuro()): ColorScheme = dynamicColorScheme(
    seedColor = principal, isDark = escuro, tertiary = acento,
    neutral = neutro(ajustes), neutralVariant = neutroVariante(ajustes), contrastLevel = ajustes.intensidade.contraste(),
    style = ajustes.intensidade.estilo(), specVersion = ColorSpec.SpecVersion.SPEC_2021,
)

/** O estilo Fiel escolhe cores de texto no limite de 4,5:1; um pouco mais de contraste deixa tudo legível sem apagar o tom. */
fun Intensidade.contraste(): Double = if (this == Intensidade.Fiel) 0.35 else 0.0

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
        contrastLevel = ajustes.intensidade.contraste(),
        isDark = ajustes.escuro(),
        isAmoled = ajustes.pretoTotal,
        style = ajustes.intensidade.estilo(),
        specVersion = ColorSpec.SpecVersion.SPEC_2021,
        animate = true,
        animationSpec = tween(280, easing = EtapasDeCor),
        content = conteudo,
    )
}
