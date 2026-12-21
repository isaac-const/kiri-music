package com.isaacconst.kiri.tocador

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import android.widget.RemoteViews
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.isaacconst.kiri.MainActivity
import com.isaacconst.kiri.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** O que o widget da tela inicial mostra. Sem música ([ativo] falso), ele convida a abrir o app. */
data class EstadoWidget(
    val ativo: Boolean = false,
    val titulo: String = "",
    val artista: String = "",
    val capaUrl: String? = null,
    val tocando: Boolean = false,
)

/** Widget da tela inicial: capa, título, artista e os botões de anterior, tocar/pausar e próxima. */
class WidgetKiri : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        // O Android pede a primeira imagem e as seguintes (rotação, redimensionar) por aqui.
        WidgetTocador.desenhar(context, manager, ids)
    }
}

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
    val ACOES = setOf(ANTERIOR, TOCAR_PAUSAR, PROXIMA)

    private var estado = EstadoWidget()
    private var capa: Bitmap? = null
    private var capaDe: String? = null
    private var pedindo: String? = null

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
            if (bmp != null && estado.capaUrl == url) { capa = bmp; capaDe = url; desenhar(app) }
        }
    }

    /** Volta ao estado vazio (o serviço parou). */
    fun limpar(ctx: Context) {
        estado = EstadoWidget(); capa = null; capaDe = null; pedindo = null
        desenhar(ctx.applicationContext)
    }

    fun desenhar(ctx: Context, manager: AppWidgetManager = AppWidgetManager.getInstance(ctx), ids: IntArray = idsDoWidget(ctx)) {
        if (ids.isEmpty()) return
        val e = estado
        val v = RemoteViews(ctx.packageName, R.layout.widget_tocador)
        v.setTextViewText(R.id.widget_titulo, if (e.ativo) e.titulo else ctx.getString(R.string.widget_nada))
        v.setTextViewText(R.id.widget_artista, if (e.ativo) e.artista else ctx.getString(R.string.widget_dica))
        val c = capa.takeIf { e.ativo && capaDe == e.capaUrl }
        if (c != null) v.setImageViewBitmap(R.id.widget_capa, c) else v.setImageViewResource(R.id.widget_capa, R.drawable.ic_mascote)
        v.setViewVisibility(R.id.widget_controles, if (e.ativo) View.VISIBLE else View.GONE)
        v.setImageViewResource(R.id.widget_tocar, if (e.tocando) R.drawable.ic_widget_pausar else R.drawable.ic_widget_tocar)
        v.setContentDescription(R.id.widget_tocar, ctx.getString(if (e.tocando) R.string.widget_pausar else R.string.widget_tocar))
        v.setOnClickPendingIntent(R.id.widget_anterior, comando(ctx, ANTERIOR))
        v.setOnClickPendingIntent(R.id.widget_tocar, comando(ctx, TOCAR_PAUSAR))
        v.setOnClickPendingIntent(R.id.widget_proxima, comando(ctx, PROXIMA))
        // Tocar na capa ou no texto abre o app.
        val abrir = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        v.setOnClickPendingIntent(R.id.widget_raiz, abrir)
        manager.updateAppWidget(ids, v)
    }

    private fun comando(ctx: Context, acao: String): PendingIntent = PendingIntent.getBroadcast(
        ctx, acao.hashCode(), Intent(ctx, ReceptorWidget::class.java).setAction(acao),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Capa quadrada com cantos arredondados, pequena o bastante para caber no limite de imagem do widget. */
    private suspend fun baixarCapa(ctx: Context, url: String): Bitmap? = runCatching {
        val pedido = ImageRequest.Builder(ctx).data(url).size(256).allowHardware(false).build()
        val origem = SingletonImageLoader.get(ctx).execute(pedido).image?.toBitmap() ?: return@runCatching null
        val lado = minOf(origem.width, origem.height)
        val saida = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val pintura = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val tela = Canvas(saida)
        val raio = 256 * 0.14f
        tela.drawRoundRect(RectF(0f, 0f, 256f, 256f), raio, raio, pintura)
        pintura.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN)
        val recorte = android.graphics.Rect((origem.width - lado) / 2, (origem.height - lado) / 2, (origem.width + lado) / 2, (origem.height + lado) / 2)
        tela.drawBitmap(origem, recorte, RectF(0f, 0f, 256f, 256f), pintura)
        saida
    }.getOrNull()
}
