package com.isaacconst.kiri.tocador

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
import java.util.concurrent.ConcurrentHashMap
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

    // O extrator guarda na memória quais clientes do YouTube andam falhando. Depois de algumas falhas ele
    // passa a recusar tudo ("This track is unavailable") até o app reiniciar; por isso, ao falhar de novo
    // em seguida, o app começa com um extrator novo em vez de pular a fila inteira.
    @Volatile private var extrator = criarExtrator()
    private val falhasSeguidas = java.util.concurrent.atomic.AtomicInteger(0)

    // Só endereço direto: o Media3 toca sem precisar do protocolo SABR nem de HLS.
    private val dicas = ContentHints().withStreamCapabilities(allowHls = false, allowSabr = false, allowBoundedRange = true)

    @OptIn(ExperimentalTime::class)
    suspend fun resolver(videoId: String): ExtractedStream {
        guardados[videoId]?.let { s ->
            val vence = s.expiresAt?.toEpochMilliseconds() ?: Long.MAX_VALUE
            if (vence - System.currentTimeMillis() > 5 * 60_000) return s
        }
        val s = extrair(videoId) ?: error("Nenhum áudio disponível para esta música")
        check(s.sabrBootstrap == null && s.audioUrl.isNotBlank()) { "Formato de áudio não suportado" }
        guardados[videoId] = s
        s.loudnessDb?.let { volumes[videoId] = it; CacheAudio.guardarVolume(videoId, it) }
        return s
    }

    private suspend fun extrair(videoId: String): ExtractedStream? = try {
        extrator.extract(videoId, dicas, audioQuality = qualidade).also { falhasSeguidas.set(0) }
    } catch (e: StreamResolveException) {
        if (falhasSeguidas.getAndIncrement() < 1) throw e
        android.util.Log.w("Kiri", "Extrator reiniciado depois de falhas seguidas: ${e.message}")
        extrator = criarExtrator()
        extrator.extract(videoId, dicas, audioQuality = qualidade).also { falhasSeguidas.set(0) }
    }

    fun esquecer(videoId: String) {
        guardados.remove(videoId)
    }
}
