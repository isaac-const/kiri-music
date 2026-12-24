package com.isaacconst.kiri.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.isaacconst.kiri.dados.Ajustes
import com.isaacconst.kiri.dados.CorFixa
import com.isaacconst.kiri.dados.Intensidade
import org.junit.Assert.assertTrue
import org.junit.Test

/** Mede, com muitas cores de partida, se cada texto do app se lê sobre o fundo em que aparece. */
class ContrasteTest {
    private val sementes: List<Color> = CorFixa.entries.map { it.semente } +
        (0 until 360 step 30).flatMap { h -> listOf(Color.hsv(h.toFloat(), 1f, 1f), Color.hsv(h.toFloat(), .55f, .6f), Color.hsv(h.toFloat(), .9f, .2f)) } +
        listOf(Color.Black, Color.White, Color.Gray)

    private fun pares(c: ColorScheme): List<Triple<String, Color, Color>> {
        val topoPlayer = c.topoTingido()
        return listOf(
            Triple("texto", c.onSurface, c.surface),
            Triple("texto no cartão", c.onSurface, c.surfaceContainerHighest),
            Triple("apoio", c.onSurfaceVariant, c.surface),
            Triple("apoio no cartão", c.onSurfaceVariant, c.surfaceContainerHighest),
            Triple("texto no topo do player", c.onSurface, topoPlayer),
            Triple("apoio no topo do player", c.onSurfaceVariant, topoPlayer),
            Triple("destaque", c.primary, c.surface),
            Triple("destaque no cartão", c.primary, c.surfaceContainer),
            Triple("botão principal", c.onPrimary, c.primary),
            Triple("cartão da música", c.onPrimaryContainer, c.primaryContainer),
            Triple("botão secundário", c.onSecondaryContainer, c.secondaryContainer),
            Triple("coração", c.onTertiaryContainer, c.tertiaryContainer),
        )
    }

    @Test
    fun todoTextoTemContrasteDeLeitura() {
        val falhas = mutableMapOf<String, Float>()
        for (alto in listOf(false, true)) for (intensidade in Intensidade.entries) for (escuro in listOf(false, true)) for (semente in sementes) {
            val c = Paleta(semente).esquemaDe(Ajustes(intensidade = intensidade, altoContraste = alto), escuro)
            for ((nome, frente, fundo) in pares(c)) {
                val r = contraste(frente, fundo)
                val chave = "${if (alto) "alto " else ""}$intensidade ${if (escuro) "escuro" else "claro"} $nome"
                if (r < 4.5f) falhas[chave] = minOf(r, falhas[chave] ?: 99f)
            }
        }
        assertTrue(falhas.entries.joinToString("\n") { "%s: %.2f".format(it.key, it.value) }, falhas.isEmpty())
    }
}
