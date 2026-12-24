package com.isaacconst.kiri.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.isaacconst.kiri.idioma.tr

private fun hsv(h: Float, s: Float, v: Float) = Color.hsv(h.coerceIn(0f, 359.9f), s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))

private fun hex(c: Color) = "#%06X".format(c.toArgb() and 0xFFFFFF)

/** "#7E57C2" ou "7e57c2"; nulo enquanto não tiver os seis dígitos. */
fun lerHex(texto: String): Color? {
    val t = texto.trim().removePrefix("#")
    if (t.length != 6 || t.any { it.digitToIntOrNull(16) == null }) return null
    return Color(0xFF000000.toInt() or t.toInt(16))
}

/** Escolhe qualquer cor por matiz, saturação e brilho, ou pelo código. [aoEscolher] vem quando o dedo solta. */
@Composable
fun EscolhaCor(atual: Color, aoEscolher: (Color) -> Unit) {
    val inicial = remember(atual) { FloatArray(3).also { android.graphics.Color.colorToHSV(atual.toArgb(), it) } }
    var h by remember(atual) { mutableStateOf(inicial[0]) }
    var s by remember(atual) { mutableStateOf(inicial[1]) }
    var v by remember(atual) { mutableStateOf(inicial[2]) }
    var texto by remember(atual) { mutableStateOf(hex(atual)) }
    val cor = hsv(h, s, v)
    val soltar = { texto = hex(hsv(h, s, v)); aoEscolher(hsv(h, s, v)) }
    val foco = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Faixa(tr("Matiz"), h / 360f, List(7) { hsv(it * 60f, 1f, 1f) }, { h = it * 359.9f }, soltar)
        Faixa(tr("Saturação"), s, listOf(hsv(h, 0f, v), hsv(h, 1f, v)), { s = it }, soltar)
        Faixa(tr("Brilho"), v, listOf(hsv(h, s, 0f), hsv(h, s, 1f)), { v = it }, soltar)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(cor))
            OutlinedTextField(
                texto, { novo ->
                    texto = novo.take(7)
                    lerHex(novo)?.let(aoEscolher)
                },
                Modifier.weight(1f), singleLine = true, label = { Text(tr("Código da cor")) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { foco.clearFocus() }),
            )
        }
    }
}

@Composable
private fun Faixa(nome: String, valor: Float, cores: List<Color>, aoMudar: (Float) -> Unit, aoSoltar: () -> Unit) {
    val mudar by rememberUpdatedState(aoMudar)
    val soltar by rememberUpdatedState(aoSoltar)
    val contorno = MaterialTheme.colorScheme.onSurface
    Column {
        Text(nome, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Canvas(
            Modifier.fillMaxWidth().padding(top = 4.dp).height(44.dp)
                .semantics {
                    contentDescription = nome
                    progressBarRangeInfo = ProgressBarRangeInfo(valor, 0f..1f)
                    setProgress { alvo -> mudar(alvo.coerceIn(0f, 1f)); soltar(); true }
                }
                .pointerInput(Unit) { detectTapGestures { mudar((it.x / size.width).coerceIn(0f, 1f)); soltar() } }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { mudar((it.x / size.width).coerceIn(0f, 1f)) },
                        onDragEnd = { soltar() }, onDragCancel = { soltar() },
                    ) { toque, _ -> mudar((toque.position.x / size.width).coerceIn(0f, 1f)) }
                },
        ) {
            val e = 20.dp.toPx()
            val r = 14.dp.toPx()
            drawRoundRect(Brush.horizontalGradient(cores), Offset(0f, center.y - e / 2), androidx.compose.ui.geometry.Size(size.width, e), CornerRadius(e / 2))
            val x = (valor * size.width).coerceIn(r, size.width - r)
            drawCircle(Color.White, r, Offset(x, center.y))
            drawCircle(contorno, r, Offset(x, center.y), style = Stroke(2.dp.toPx()))
        }
    }
}
