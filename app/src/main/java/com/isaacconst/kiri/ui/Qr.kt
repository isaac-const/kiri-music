package com.isaacconst.kiri.ui

import com.isaacconst.kiri.idioma.tr
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/** Monta o código QR de um texto; devolve nulo se o texto não couber num código. */
fun gerarQr(texto: String): BitMatrix? = runCatching {
    QRCodeWriter().encode(
        texto, BarcodeFormat.QR_CODE, 0, 0,
        mapOf(EncodeHintType.MARGIN to 0, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.CHARACTER_SET to "UTF-8"),
    )
}.getOrNull()

/**
 * Código QR de uma playlist para outra pessoa apontar a câmera. O código é sempre preto sobre branco,
 * em qualquer tema, porque assim as câmeras leem melhor.
 */
@Composable
fun DialogoQr(titulo: String, link: String, nota: String, aoFechar: () -> Unit) {
    val ctx = LocalContext.current
    val matriz = remember(link) { gerarQr(link) }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(titulo, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (matriz != null) {
                    Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White).padding(12.dp)) {
                        Canvas(Modifier.size(220.dp).semantics { contentDescription = tr("Código QR da playlist") }) {
                            val n = matriz.width
                            val m = size.width / n
                            for (y in 0 until matriz.height) for (x in 0 until n) {
                                if (matriz[x, y]) drawRect(Color.Black, Offset(x * m, y * m), Size(m + .5f, m + .5f))
                            }
                        }
                    }
                } else {
                    Text(tr("Esta playlist é grande demais para caber num código QR. Compartilhe o link."), textAlign = TextAlign.Center)
                }
                Text(nota, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val envio = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "$titulo\n$link")
                ctx.startActivity(Intent.createChooser(envio, tr("Compartilhar playlist")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }) { Text(tr("Compartilhar o link")) }
        },
        dismissButton = { TextButton(onClick = aoFechar) { Text(tr("Fechar")) } },
    )
}
