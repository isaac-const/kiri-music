package com.isaacconst.kiri.ui

import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.isaacconst.kiri.dados.Ajustes
import com.isaacconst.kiri.dados.Intensidade
import com.isaacconst.kiri.dados.Tema
import com.materialkolor.DynamicMaterialExpressiveTheme
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec

fun Intensidade.estilo(): PaletteStyle = when (this) {
    Intensidade.Suave -> PaletteStyle.TonalSpot
    Intensidade.Vibrante -> PaletteStyle.Vibrant
    Intensidade.Expressiva -> PaletteStyle.Expressive
}

@Composable
fun Ajustes.escuro(): Boolean = when (tema) {
    Tema.Claro -> false
    Tema.Escuro -> true
    Tema.Sistema -> isSystemInDarkTheme()
}

/** Tema do app: gera o esquema Material You inteiro a partir de uma cor semente (capa tocando ou cor fixa). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KiriTema(ajustes: Ajustes, semente: Color, conteudo: @Composable () -> Unit) {
    DynamicMaterialExpressiveTheme(
        seedColor = semente,
        isDark = ajustes.escuro(),
        isAmoled = ajustes.pretoTotal,
        style = ajustes.intensidade.estilo(),
        specVersion = ColorSpec.SpecVersion.SPEC_2021,
        animate = true,
        animationSpec = tween(600),
        content = conteudo,
    )
}
