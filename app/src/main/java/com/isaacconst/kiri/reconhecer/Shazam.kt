package com.isaacconst.kiri.reconhecer

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

/** Música que o Shazam achou. */
data class FaixaReconhecida(val titulo: String, val artista: String, val capaUrl: String?)

sealed interface RespostaShazam {
    data class Achou(val faixa: FaixaReconhecida) : RespostaShazam
    data object NaoAchou : RespostaShazam
    /** Falha de rede, bloqueio ou excesso de pedidos; [mensagem] serve para mostrar à pessoa. */
    data class Falhou(val mensagem: String) : RespostaShazam
}

/**
 * Pergunta ao Shazam que música tem a [Assinatura]. Usa o mesmo endereço que o aplicativo do Shazam
 * e o SongRec, que não é uma API pública: pode mudar ou passar a recusar pedidos a qualquer momento.
 *
 * Só vão a impressão digital do som e valores fixos de local e fuso (nada do aparelho nem da pessoa).
 */
object Shazam {
    /** Última resposta crua, só para diagnóstico em testes. */
    @Volatile internal var ultimaResposta: String = ""

    private const val AGENTE = "Dalvik/2.1.0 (Linux; U; Android 13; SM-G991B Build/TP1A.220624.014)"

    fun corpo(assinatura: Assinatura.Resultado, agoraMs: Long = System.currentTimeMillis()): String = buildJsonObject {
        put("geolocation", buildJsonObject { put("altitude", 300); put("latitude", 45); put("longitude", 2) })
        put("signature", buildJsonObject {
            put("samplems", (assinatura.amostras.toLong() * 1000 / Assinatura.TAXA_HZ).toInt())
            put("timestamp", agoraMs)
            put("uri", assinatura.uri())
        })
        put("timestamp", agoraMs)
        put("timezone", "Europe/Paris")
    }.toString()

    /**
     * Faz o pedido (bloqueia a thread: chame fora da principal). Quando o Shazam pede calma (429), erra
     * (5xx) ou a rede falha por um instante, espera um pouco e tenta de novo, até [tentativas] vezes.
     */
    fun reconhecer(assinatura: Assinatura.Resultado, endereco: String? = null, tentativas: Int = 3, pausaMs: Long = 2_000): RespostaShazam {
        if (assinatura.total == 0) return RespostaShazam.NaoAchou
        val corpo = corpo(assinatura)
        var ultima: RespostaShazam = RespostaShazam.Falhou("Sem conexão com o Shazam.")
        for (n in 1..tentativas) {
            ultima = pedir(corpo, endereco)
            val repetir = ultima is RespostaShazam.Falhou && n < tentativas
            if (!repetir) return ultima
            Thread.sleep(pausaMs * n)
        }
        return ultima
    }

    private fun pedir(corpo: String, endereco: String?): RespostaShazam {
        val url = endereco ?: ("https://amp.shazam.com/discovery/v5/en/US/android/-/tag/" +
            "${UUID.randomUUID().toString().uppercase(Locale.ROOT)}/${UUID.randomUUID()}" +
            "?sync=true&webv3=true&sampling=true&connected=&shazamapiversion=v3&sharehub=true&hubv5minorversion=v5.1&hidelb=true&video=v3")
        val c = (URL(url).openConnection() as HttpURLConnection)
        return try {
            c.requestMethod = "POST"
            c.connectTimeout = 10_000; c.readTimeout = 15_000
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.setRequestProperty("Content-Language", "en_US")
            c.setRequestProperty("User-Agent", AGENTE)
            c.outputStream.use { it.write(corpo.toByteArray()) }
            when (val codigo = c.responseCode) {
                200 -> c.inputStream.bufferedReader().readText().also { ultimaResposta = it }.let(::interpretar)
                429 -> RespostaShazam.Falhou("O Shazam recusou por excesso de pedidos. Tente de novo daqui a pouco.")
                else -> RespostaShazam.Falhou("O Shazam respondeu com erro ($codigo).")
            }
        } catch (e: IOException) {
            RespostaShazam.Falhou("Sem conexão com o Shazam.")
        } finally {
            c.disconnect()
        }
    }

    fun interpretar(json: String): RespostaShazam {
        val raiz = runCatching { Json.parseToJsonElement(json).jsonObject }.getOrNull() ?: return RespostaShazam.Falhou("Resposta inesperada do Shazam.")
        if (raiz["matches"]?.jsonArray.isNullOrEmpty()) return RespostaShazam.NaoAchou
        val faixa = raiz["track"] as? JsonObject ?: return RespostaShazam.NaoAchou
        fun texto(o: JsonObject?, k: String) = (o?.get(k) as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        val titulo = texto(faixa, "title") ?: return RespostaShazam.NaoAchou
        val imagens = faixa["images"] as? JsonObject
        return RespostaShazam.Achou(FaixaReconhecida(titulo, texto(faixa, "subtitle").orEmpty(), texto(imagens, "coverarthq") ?: texto(imagens, "coverart")))
    }
}
