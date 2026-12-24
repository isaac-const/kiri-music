package com.isaacconst.kiri.letras

import com.isaacconst.kiri.yt.Yt
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

/** Tradução das letras para o idioma do app pelo tradutor público do Google, em blocos de linhas. */
object Tradutor {
    suspend fun traduzir(linhas: List<String>, para: String = com.isaacconst.kiri.idioma.Textos.atual): List<String> = withContext(Dispatchers.IO) {
        val saida = MutableList(linhas.size) { "" }
        var inicio = 0
        while (inicio < linhas.size) {
            // Blocos de até ~1500 caracteres, uma linha da letra por linha do texto.
            var fim = inicio
            var tamanho = 0
            while (fim < linhas.size && tamanho + linhas[fim].length < 1500) { tamanho += linhas[fim].length + 1; fim++ }
            if (fim == inicio) fim++
            val bloco = linhas.subList(inicio, fim)
            val traduzido = pedir(bloco.joinToString("\n"), para).split("\n")
            if (traduzido.size == bloco.size) traduzido.forEachIndexed { j, t -> saida[inicio + j] = t.trim() }
            else bloco.forEachIndexed { j, l -> saida[inicio + j] = runCatching { pedir(l, para).trim() }.getOrDefault("") }
            inicio = fim
        }
        saida
    }

    private suspend fun pedir(texto: String, para: String): String {
        val r = Yt.http.get("https://translate.googleapis.com/translate_a/single") {
            parameter("client", "gtx"); parameter("sl", "auto"); parameter("tl", para); parameter("dt", "t"); parameter("q", texto)
        }
        val raiz = Json.parseToJsonElement(r.bodyAsText()).jsonArray
        return (raiz[0] as JsonArray).joinToString("") { it.jsonArray[0].jsonPrimitive.content }
    }
}
