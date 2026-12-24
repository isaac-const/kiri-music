package com.isaacconst.kiri.tocador

import com.isaacconst.kiri.idioma.tr
import com.isaacconst.kiri.yt.Yt
import com.metrolist.innertubex.cipher.PlayerConfigRepository
import com.metrolist.innertubex.cipher.RemotePlayerConfigStore
import com.metrolist.innertubex.cipher.YouTubeCipherService
import com.metrolist.innertubex.extraction.AudioQuality
import com.metrolist.innertubex.extraction.ContentHints
import com.metrolist.innertubex.extraction.ExtractedStream
import com.metrolist.innertubex.extraction.InnerTubeExtractor
import com.metrolist.innertubex.extraction.StreamResolveException
import com.metrolist.innertubex.extraction.YtConfigParserImpl
import com.metrolist.innertubex.sabr.SabrBootstrap
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.ExperimentalTime

/**
 * Descobre o endereço do áudio de uma música do YouTube Music. Cada endereço vale por algumas
 * horas, então fica guardado até perto de vencer.
 */
object Extrator {
    private val guardados = ConcurrentHashMap<String, ExtractedStream>()

    /** Volume medido pelo YouTube de cada música (dB acima da referência), para igualar o volume. */
    val volumes = ConcurrentHashMap<String, Double>()

    /** Muda nos ajustes de Reprodução; vale para as próximas músicas. */
    @Volatile var qualidade: AudioQuality = AudioQuality.HIGH
        set(v) { if (field != v) { field = v; guardados.clear() } }

    private fun criarExtrator(): InnerTubeExtractor {
        val config = RemotePlayerConfigStore(Yt.http, PlayerConfigRepository.disabled())
        val cifra = YouTubeCipherService(Yt.http, config)
        return InnerTubeExtractor(
            configParser = YtConfigParserImpl(Yt.http, Yt.innerTube, config, cipherService = cifra),
            cipherService = cifra,
            innerTube = Yt.innerTube,
        )
    }

    @Volatile private var extrator = criarExtrator()
    private var renovadoEm: Long? = null

    /**
     * O extrator e a sessão guardam na memória o que andou falhando, e depois podem recusar tudo até o app ser
     * fechado à força. Isto joga fora endereços, extrator, conexão e sessão. No máximo uma vez a cada 30 s;
     * devolve se vale tentar de novo (renovou agora, ou outro pedido já renovou depois de [usado]).
     */
    @Synchronized
    fun renovar(usado: InnerTubeExtractor? = null): Boolean {
        if (usado != null && usado !== extrator) return true
        val agora = android.os.SystemClock.elapsedRealtime()
        renovadoEm?.let { if (agora - it < 30_000) return false }
        renovadoEm = agora
        Yt.renovar()
        extrator = criarExtrator()
        guardados.clear()
        guardadosVideo.clear()
        return true
    }

    // Só endereço direto: o Media3 toca sem precisar do protocolo SABR nem de HLS.
    private val dicas = ContentHints().withStreamCapabilities(allowHls = false, allowSabr = false, allowBoundedRange = true)

    @OptIn(ExperimentalTime::class)
    suspend fun resolver(videoId: String): ExtractedStream {
        guardados[videoId]?.let { s ->
            val vence = s.expiresAt?.toEpochMilliseconds() ?: Long.MAX_VALUE
            if (vence - System.currentTimeMillis() > 5 * 60_000) return s
        }
        val s = extrair(videoId) ?: error(tr("Nenhum áudio disponível para esta música"))
        guardados[videoId] = s
        s.loudnessDb?.let { volumes[videoId] = it; CacheAudio.guardarVolume(videoId, it) }
        return s
    }

    /** Se falhar, renova tudo ([renovar]) e tenta mais uma vez. */
    private suspend fun extrair(videoId: String): ExtractedStream? {
        val usado = extrator
        val primeira = tentar(usado, videoId)
        primeira.getOrNull()?.let { return it }
        if (!renovar(usado)) return primeira.getOrThrow()
        android.util.Log.w("Kiri", "Conexão renovada depois de uma falha", primeira.exceptionOrNull())
        return tentar(extrator, videoId).getOrThrow()
    }

    /** Nulo também quando o que veio não toca: sem endereço direto. */
    private suspend fun tentar(com: InnerTubeExtractor, videoId: String): Result<ExtractedStream?> = try {
        Result.success(com.extract(videoId, dicas, audioQuality = qualidade)?.takeIf { it.sabrBootstrap == null && it.audioUrl.isNotBlank() })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun esquecer(videoId: String) {
        guardados.remove(videoId)
        guardadosVideo.remove(videoId)
    }

    // ---------- Vídeo (clipe) ----------

    /** Esquece só o fluxo de vídeo de [videoId], para o próximo [resolverVideo] pedir uma sessão nova ao YouTube. */
    fun esquecerVideo(videoId: String) { guardadosVideo.remove(videoId) }

    private val guardadosVideo = ConcurrentHashMap<String, ExtractedStream>()

    /** Altura máxima do clipe: o app baixa para 360 quando está em dados móveis. */
    @Volatile var alturaVideo = 720

    /**
     * O YouTube só entrega vídeo pelo SABR (o protocolo novo dele, por pedaços de cerca de 5 segundos) quando não há
     * login nem PO token: os endereços diretos de vídeo exigem um dos dois. O áudio segue pelo endereço direto.
     */
    private fun dicasVideo(variante: Int): ContentHints {
        val h = ContentHints(wantVideo = true, maxVideoHeight = alturaVideo)
        return if (variante == 0) h.withStreamCapabilities(allowHls = false, allowSabr = true, allowBoundedRange = true, allowProgressive = false, allowWebmVideo = true)
        else h.withStreamCapabilities(allowHls = true, allowSabr = true, allowBoundedRange = true, allowProgressive = true, allowWebmVideo = true)
    }

    /** O fluxo SABR de vídeo do clipe [videoId]; o som vem do áudio do mesmo vídeo, que o tocador já toca. */
    @OptIn(ExperimentalTime::class)
    suspend fun resolverVideo(videoId: String): ExtractedStream {
        guardadosVideo[videoId]?.let { s ->
            val vence = s.expiresAt?.toEpochMilliseconds() ?: Long.MAX_VALUE
            if (vence - System.currentTimeMillis() > 5 * 60_000) return s
        }
        var ultimo: Exception? = null
        for (variante in 0..1) {
            try {
                val s = extrator.extract(videoId, dicasVideo(variante), audioQuality = qualidade)
                if (s?.sabrVideoBootstrap != null) { guardadosVideo[videoId] = s; return s }
            } catch (e: StreamResolveException) {
                ultimo = e
            }
        }
        throw ultimo ?: IllegalStateException(tr("Este clipe não tem um vídeo que o app toque"))
    }

    /**
     * O vídeo da maior altura que cabe em [teto] (ou a menor, se nenhuma couber). Nessa altura, MP4 com H.264 de
     * preferência, porque quase todo aparelho decodifica por hardware; senão o que houver (WebM com VP9, por exemplo).
     */
    fun escolherQualidade(b: SabrBootstrap, teto: Int = alturaVideo): SabrBootstrap {
        val cabem = b.videoVariants.filter { it.height <= teto }.ifEmpty { listOfNotNull(b.videoVariants.minByOrNull { it.height }) }
        val altura = cabem.maxOfOrNull { it.height } ?: return b
        val daAltura = cabem.filter { it.height == altura }
        val v = daAltura.firstOrNull { it.mimeType.contains("avc1", ignoreCase = true) }
            ?: daAltura.firstOrNull { it.mimeType.contains("mp4", ignoreCase = true) && !it.mimeType.contains("av01", ignoreCase = true) }
            ?: daAltura.first()
        return b.withVideoVariant(v)
    }

    /** O vídeo escolhido para [videoId] vem em MP4 (senão, em WebM)? Só vale depois de [resolverVideo]. */
    fun videoEmMp4(videoId: String): Boolean {
        val b = guardadosVideo[videoId]?.sabrVideoBootstrap ?: return false
        return escolherQualidade(b).selectedVideoMimeType?.contains("mp4", ignoreCase = true) == true
    }
}
