package com.isaacconst.kiri.tocador

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheEvictor
import androidx.media3.datasource.cache.CacheSpan
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.ContentMetadataMutations
import androidx.media3.datasource.cache.SimpleCache
import java.io.File
import java.util.TreeSet

/**
 * Guarda o áudio do YouTube Music que já tocou. Tocar de novo não baixa outra vez, gasta menos
 * dados e funciona sem internet quando a música inteira ficou guardada.
 */
@OptIn(UnstableApi::class)
object CacheAudio {
    private const val CHAVE_VOLUME = "kiri_loudness_db"
    private var cache: SimpleCache? = null
    private val despejo = Despejo(1024L shl 20)

    /** Limite em MB; 0 desliga. Ao diminuir, apaga as mais antigas na hora. */
    @Volatile
    var limiteMb: Int = 1024
        set(v) {
            field = v
            despejo.maxBytes = v.toLong().coerceAtLeast(0) shl 20
            cache?.let { c -> Thread { runCatching { despejo.encolher(c) } }.start() }
        }

    @Synchronized
    fun obter(ctx: Context): SimpleCache =
        cache ?: SimpleCache(File(ctx.applicationContext.filesDir, "cache_audio"), despejo, StandaloneDatabaseProvider(ctx.applicationContext))
            .also { cache = it }

    /** Fonte que lê do cache e, no que falta, pede ao YouTube (pela [FonteYt]). */
    fun fabrica(ctx: Context): DataSource.Factory {
        val app = ctx.applicationContext
        val comCache = CacheDataSource.Factory()
            .setCache(obter(app))
            .setUpstreamDataSourceFactory(FonteYt.Fabrica())
            .setCacheKeyFactory { it.uri.host ?: it.key ?: it.uri.toString() }
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        return DataSource.Factory { if (limiteMb <= 0) FonteYt() else comCache.createDataSource() }
    }

    fun tamanhoBytes(ctx: Context): Long = runCatching { obter(ctx).cacheSpace }.getOrDefault(0)

    /** A música inteira está guardada (dá para tocar sem internet). */
    fun completa(ctx: Context, videoId: String): Boolean = runCatching {
        val c = obter(ctx)
        val total = ContentMetadata.getContentLength(c.getContentMetadata(videoId))
        total > 0 && c.getCachedBytes(videoId, 0, total) >= total
    }.getOrDefault(false)

    fun guardadas(ctx: Context): Set<String> = runCatching { obter(ctx).keys.filter { completa(ctx, it) }.toSet() }.getOrDefault(emptySet())

    fun limpar(ctx: Context) {
        val c = obter(ctx)
        c.keys.toList().forEach { runCatching { c.removeResource(it) } }
    }

    /** O volume medido pelo YouTube fica junto do áudio, para igualar mesmo tocando do cache. */
    fun guardarVolume(videoId: String, db: Double) {
        val c = cache ?: return
        runCatching { c.applyContentMetadataMutations(videoId, ContentMetadataMutations().set(CHAVE_VOLUME, db.toString())) }
    }

    fun volume(videoId: String): Double? = runCatching {
        cache?.getContentMetadata(videoId)?.get(CHAVE_VOLUME, null as String?)?.toDoubleOrNull()
    }.getOrNull()

    /** Apaga as partes usadas há mais tempo quando passa do limite. */
    private class Despejo(@Volatile var maxBytes: Long) : CacheEvictor {
        private val partes = TreeSet<CacheSpan> { a, b ->
            when {
                a.lastTouchTimestamp < b.lastTouchTimestamp -> -1
                a.lastTouchTimestamp > b.lastTouchTimestamp -> 1
                else -> a.compareTo(b)
            }
        }
        private var tamanho = 0L

        override fun requiresCacheSpanTouches() = true
        override fun onCacheInitialized() = Unit
        override fun onStartFile(cache: Cache, key: String, position: Long, length: Long) {
            if (length != -1L) liberar(cache, length)
        }

        override fun onSpanAdded(cache: Cache, span: CacheSpan) {
            partes.add(span); tamanho += span.length
            liberar(cache, 0)
        }

        override fun onSpanRemoved(cache: Cache, span: CacheSpan) {
            partes.remove(span); tamanho -= span.length
        }

        override fun onSpanTouched(cache: Cache, oldSpan: CacheSpan, newSpan: CacheSpan) {
            onSpanRemoved(cache, oldSpan)
            onSpanAdded(cache, newSpan)
        }

        fun encolher(cache: Cache) = synchronized(cache) { liberar(cache, 0) }

        private fun liberar(cache: Cache, novo: Long) {
            while (tamanho + novo > maxBytes && partes.isNotEmpty()) cache.removeSpan(partes.first())
        }
    }
}
