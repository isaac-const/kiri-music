package com.isaacconst.kiri.letras

import android.util.Base64
import com.isaacconst.kiri.dados.LinhaLetra
import com.isaacconst.kiri.yt.Yt
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.util.zip.Inflater
import kotlin.math.abs

/**
 * Letras do KuGou no formato KRC (cifrado com uma chave fixa e comprimido). Algumas trazem
 * romaji e tradução numa marca `[language:...]`.
 */
object KuGou {
    private val chave = intArrayOf(64, 71, 97, 119, 94, 50, 116, 71, 81, 54, 49, 45, 206, 210, 110, 105)
    private val linha = Regex("""^\[(\d+),(\d+)](.*)$""")
    private val silaba = Regex("""<\d+,\d+,\d+>""")

    suspend fun buscar(titulo: String, artista: String, duracaoMs: Long): List<LinhaLetra> = withContext(Dispatchers.IO) {
        val busca = json(
            Yt.http.get("https://krcs.kugou.com/search") {
                parameter("ver", "1"); parameter("man", "yes"); parameter("client", "mobi")
                parameter("keyword", "${Lrc.primeiroArtista(artista)} ${Lrc.limparTitulo(titulo)}")
                parameter("duration", duracaoMs.toString()); parameter("hash", "")
            }.bodyAsText(),
        )
        val c = (busca["candidates"] as? JsonArray)?.map { it.jsonObject }
            ?.minByOrNull { abs((it["duration"]?.jsonPrimitive?.longOrNull ?: 0) - duracaoMs) }
            ?.takeIf { duracaoMs <= 0 || abs((it["duration"]?.jsonPrimitive?.longOrNull ?: 0) - duracaoMs) < 15_000 }
            ?: return@withContext emptyList()
        val baixado = json(
            Yt.http.get("https://lyrics.kugou.com/download") {
                parameter("ver", "1"); parameter("client", "pc"); parameter("fmt", "krc"); parameter("charset", "utf8")
                parameter("id", c["id"]!!.jsonPrimitive.content); parameter("accesskey", c["accesskey"]!!.jsonPrimitive.content)
            }.bodyAsText(),
        )
        val conteudo = baixado["content"]?.jsonPrimitive?.content ?: return@withContext emptyList()
        ler(decifrar(Base64.decode(conteudo, Base64.DEFAULT)))
    }

    private fun json(t: String) = Json.parseToJsonElement(t).jsonObject

    private fun decifrar(dados: ByteArray): String {
        val corpo = ByteArray(dados.size - 4) { i -> (dados[i + 4].toInt() xor chave[i % 16]).toByte() }
        val inf = Inflater().apply { setInput(corpo) }
        val saida = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (!inf.finished()) {
            val n = inf.inflate(buf)
            if (n == 0 && (inf.needsInput() || inf.needsDictionary())) break
            saida.write(buf, 0, n)
        }
        inf.end()
        return saida.toString("UTF-8")
    }

    private fun ler(krc: String): List<LinhaLetra> {
        val linhas = krc.lines().mapNotNull { l ->
            linha.find(l.trim())?.let { m -> LinhaLetra(m.groupValues[1].toLong(), m.groupValues[3].replace(silaba, "").trim(), "", "") }
        }.filter { it.kana.isNotBlank() }
        // Romaji (tipo 0) e tradução (tipo 1), uma entrada por linha da letra.
        val idioma = Regex("""\[language:([^\]]*)]""").find(krc)?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
        val romaji = runCatching {
            val j = json(String(Base64.decode(idioma!!, Base64.DEFAULT)))
            j["content"]!!.jsonArray.map { it.jsonObject }.firstOrNull { it["type"]?.jsonPrimitive?.intOrNull == 0 }
                ?.get("lyricContent")?.jsonArray?.map { l -> l.jsonArray.joinToString("") { it.jsonPrimitive.content }.trim() }
        }.getOrNull()
        return linhas.mapIndexed { i, l -> l.copy(romaji = romaji?.getOrNull(i).orEmpty()) }
    }
}
