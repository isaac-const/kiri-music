package com.isaacconst.kiri.tocador

import com.isaacconst.kiri.idioma.tr
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import com.isaacconst.kiri.meme.ManoelGomes
import coil3.request.allowHardware
import coil3.toBitmap
import com.isaacconst.kiri.MainActivity
import com.isaacconst.kiri.R
import com.isaacconst.kiri.dados.RepositorioAjustes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** O que o widget da tela inicial mostra. Sem música ([ativo] falso), ele convida a abrir o app. */
data class EstadoWidget(
    val ativo: Boolean = false,
    val titulo: String = "",
    val artista: String = "",
    val capaUrl: String? = null,
    val tocando: Boolean = false,
    val curtida: Boolean = false,
    /** O app está vivo para guardar a curtida; sem ele o coração não aparece. */
    val curtivel: Boolean = false,
)

/**
 * Widget da tela inicial, com as cores tiradas da capa. Tem três formas conforme o tamanho que a pessoa der a ele:
 * grande (4x2: capa, textos e controles com coração), uma linha (4x1) e quadrado (2x2: a capa é o widget).
 */
class WidgetKiri : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        // O Android pede a primeira imagem e as seguintes (rotação, redimensionar) por aqui. O processo pode
        // ter acabado de nascer (atualização, celular reiniciado): ler os ajustes antes aplica o idioma escolhido.
        val espera = goAsync()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                RepositorioAjustes(context.applicationContext).ajustes.first()
                WidgetTocador.desenhar(context, manager, ids)
            } finally {
                espera.finish()
            }
        }
        // Um widget recém-colocado ainda não tem a capa: só o serviço sabe pedir.
        if (Ponte.servicoAtivo) Ponte.comandoWidget.tryEmit(WidgetTocador.REDESENHAR)
    }
}

/** O fundo e o destaque do widget. */
private data class CoresWidget(val fundo: Int, val destaque: Int)

private val CORES_DO_APP = CoresWidget(0xFF262B4A.toInt(), 0xFFBEC4EE.toInt())

/** Recebe os toques nos botões do widget e entrega ao serviço do tocador. */
class ReceptorWidget : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val acao = intent.action ?: return
        if (acao !in WidgetTocador.ACOES) return
        // Sem serviço rodando (o Android encerrou o app), não há fila para controlar: o widget volta ao estado vazio.
        if (!Ponte.servicoAtivo) WidgetTocador.limpar(context) else Ponte.comandoWidget.tryEmit(acao)
    }
}

object WidgetTocador {
    const val ANTERIOR = "com.isaacconst.kiri.widget.ANTERIOR"
    const val TOCAR_PAUSAR = "com.isaacconst.kiri.widget.TOCAR_PAUSAR"
    const val PROXIMA = "com.isaacconst.kiri.widget.PROXIMA"
    const val CURTIR = "com.isaacconst.kiri.widget.CURTIR"
    /** Pedido interno, não vem de botão. */
    const val REDESENHAR = "com.isaacconst.kiri.widget.REDESENHAR"
    val ACOES = setOf(ANTERIOR, TOCAR_PAUSAR, PROXIMA, CURTIR)
    private const val LADO = 384

    private var estado = EstadoWidget()
    private var capa: Bitmap? = null
    private var capaDe: String? = null
    private var pedindo: String? = null
    private var coresDaCapa = CORES_DO_APP

    private fun idsDoWidget(ctx: Context): IntArray = AppWidgetManager.getInstance(ctx).getAppWidgetIds(ComponentName(ctx, WidgetKiri::class.java))

    /** Mostra [novo]. Não faz nada se não há widget na tela, para não baixar capa à toa. */
    fun atualizar(ctx: Context, escopo: CoroutineScope, novo: EstadoWidget) {
        val app = ctx.applicationContext
        estado = novo
        if (idsDoWidget(app).isEmpty()) return
        desenhar(app)
        val url = novo.capaUrl ?: return
        if (url == capaDe || url == pedindo) return
        pedindo = url
        escopo.launch {
            val bmp = withContext(Dispatchers.IO) { baixarCapa(app, url) }
            if (pedindo == url) pedindo = null
            // Só vale se a música ainda é a mesma quando a capa chega.
            if (bmp != null && estado.capaUrl == url) { capa = bmp; coresDaCapa = cores(bmp); capaDe = url; desenhar(app) }
        }
    }

    /** Volta ao estado vazio (o serviço parou). */
    fun limpar(ctx: Context) {
        estado = EstadoWidget(); capa = null; capaDe = null; pedindo = null
        desenhar(ctx.applicationContext)
    }

    fun desenhar(ctx: Context, manager: AppWidgetManager = AppWidgetManager.getInstance(ctx), ids: IntArray = idsDoWidget(ctx)) {
        if (ids.isEmpty()) return
        val grande = vista(ctx, R.layout.widget_tocador)
        val views = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) grande else {
            // O Android escolhe o maior formato que cabe no tamanho atual do widget.
            RemoteViews(
                mapOf(
                    SizeF(110f, 40f) to vista(ctx, R.layout.widget_linha, comProxima = false),
                    SizeF(250f, 40f) to vista(ctx, R.layout.widget_linha),
                    SizeF(110f, 130f) to vista(ctx, R.layout.widget_quadrado),
                    SizeF(250f, 110f) to grande,
                ),
            )
        }
        manager.updateAppWidget(ids, views)
    }

    private fun vista(ctx: Context, layout: Int, comProxima: Boolean = true): RemoteViews {
        val e = estado
        val v = RemoteViews(ctx.packageName, layout)
        v.setTextViewText(R.id.widget_titulo, if (e.ativo) e.titulo else tr("Nada tocando"))
        v.setTextViewText(R.id.widget_artista, if (e.ativo) e.artista else tr("Toque para ouvir"))
        val c = capa.takeIf { e.ativo && capaDe == e.capaUrl }
        if (c != null) v.setImageViewBitmap(R.id.widget_capa, c) else v.setImageViewResource(R.id.widget_capa, R.drawable.ic_mascote)
        val cores = if (c != null) coresDaCapa else CORES_DO_APP
        v.setInt(R.id.widget_fundo, "setColorFilter", cores.fundo)
        v.setInt(R.id.widget_tocar_fundo, "setColorFilter", cores.destaque)
        v.setInt(R.id.widget_tocar, "setColorFilter", cores.fundo)
        v.setViewVisibility(R.id.widget_controles, if (e.ativo) View.VISIBLE else View.GONE)
        v.setImageViewResource(R.id.widget_tocar, if (e.tocando) R.drawable.ic_widget_pausar else R.drawable.ic_widget_tocar)
        v.setContentDescription(R.id.widget_tocar, if (e.tocando) tr("Pausar") else tr("Tocar"))
        v.setOnClickPendingIntent(R.id.widget_tocar, comando(ctx, TOCAR_PAUSAR))
        v.setContentDescription(R.id.widget_proxima, tr("Próxima música"))
        if (comProxima) v.setOnClickPendingIntent(R.id.widget_proxima, comando(ctx, PROXIMA)) else v.setViewVisibility(R.id.widget_proxima, View.GONE)
        if (layout == R.layout.widget_tocador) {
            v.setOnClickPendingIntent(R.id.widget_anterior, comando(ctx, ANTERIOR))
            v.setContentDescription(R.id.widget_anterior, tr("Música anterior"))
            v.setViewVisibility(R.id.widget_curtir, if (e.curtivel) View.VISIBLE else View.GONE)
            v.setImageViewResource(R.id.widget_curtir, if (e.curtida) R.drawable.ic_widget_curtida else R.drawable.ic_widget_curtir)
            v.setInt(R.id.widget_curtir, "setColorFilter", if (e.curtida) cores.destaque else Color.WHITE)
            v.setContentDescription(R.id.widget_curtir, if (e.curtida) tr("Tirar das curtidas") else tr("Curtir"))
            v.setOnClickPendingIntent(R.id.widget_curtir, comando(ctx, CURTIR))
            for (id in intArrayOf(R.id.widget_anterior, R.id.widget_proxima)) v.setInt(id, "setColorFilter", Color.WHITE)
        } else v.setInt(R.id.widget_proxima, "setColorFilter", Color.WHITE)
        // Tocar na capa ou no texto abre o app.
        val abrir = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        v.setOnClickPendingIntent(R.id.widget_raiz, abrir)
        return v
    }

    private fun comando(ctx: Context, acao: String): PendingIntent = PendingIntent.getBroadcast(
        ctx, acao.hashCode(), Intent(ctx, ReceptorWidget::class.java).setAction(acao),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Fundo escuro no tom da capa e um destaque claro do mesmo tom: o texto branco fica legível em qualquer capa. */
    private fun cores(capa: Bitmap): CoresWidget {
        val pequena = Bitmap.createScaledBitmap(capa, 24, 24, true)
        val hsv = FloatArray(3)
        // O matiz que mais pesa, contando mais os pontos vivos; capa em preto e branco cai nas cores do app.
        val pesos = FloatArray(12)
        val matizes = FloatArray(12)
        val saturacoes = FloatArray(12)
        for (x in 0 until 24) for (y in 0 until 24) {
            val p = pequena.getPixel(x, y)
            if (Color.alpha(p) < 200) continue
            Color.colorToHSV(p, hsv)
            val peso = hsv[1] * hsv[2]
            if (peso < .12f) continue
            val i = (hsv[0] / 30f).toInt().coerceIn(0, 11)
            pesos[i] += peso; matizes[i] += hsv[0] * peso; saturacoes[i] += hsv[1] * peso
        }
        val i = pesos.indices.maxBy { pesos[it] }
        if (pesos[i] < 3f) return CORES_DO_APP
        val h = matizes[i] / pesos[i]
        val s = saturacoes[i] / pesos[i]
        return CoresWidget(Color.HSVToColor(floatArrayOf(h, s.coerceIn(.3f, .6f), .2f)), Color.HSVToColor(floatArrayOf(h, s.coerceIn(.2f, .42f), .96f)))
    }

    /** Capa quadrada com cantos arredondados, pequena o bastante para caber no limite de imagem do widget. */
    private suspend fun baixarCapa(ctx: Context, url: String): Bitmap? = runCatching {
        val pedido = ImageRequest.Builder(ctx).data(ManoelGomes.foto(url) ?: url).size(LADO).allowHardware(false).build()
        val origem = SingletonImageLoader.get(ctx).execute(pedido).image?.toBitmap() ?: return@runCatching null
        val lado = minOf(origem.width, origem.height)
        val saida = Bitmap.createBitmap(LADO, LADO, Bitmap.Config.ARGB_8888)
        val pintura = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val tela = Canvas(saida)
        val raio = LADO * 0.1f
        tela.drawRoundRect(RectF(0f, 0f, LADO.toFloat(), LADO.toFloat()), raio, raio, pintura)
        pintura.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN)
        val recorte = android.graphics.Rect((origem.width - lado) / 2, (origem.height - lado) / 2, (origem.width + lado) / 2, (origem.height + lado) / 2)
        tela.drawBitmap(origem, recorte, RectF(0f, 0f, LADO.toFloat(), LADO.toFloat()), pintura)
        saida
    }.getOrNull()
}
