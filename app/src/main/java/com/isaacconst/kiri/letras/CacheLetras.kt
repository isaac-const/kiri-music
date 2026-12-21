package com.isaacconst.kiri.letras

import android.content.Context
import com.isaacconst.kiri.dados.FonteLetra
import com.isaacconst.kiri.dados.LinhaLetra
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Guarda as letras achadas (de todas as fontes) em arquivos, uma por música. Assim a letra abre na hora
 * da segunda vez e também sem internet, como nas músicas baixadas. Romaji gerado e tradução não entram:
 * dependem dos ajustes e são refeitos.
 */
object CacheLetras {
    private lateinit var pasta: File
    private const val MAXIMO = 400

    fun iniciar(context: Context) {
        pasta = File(context.filesDir, "letras").apply { mkdirs() }
    }

    private fun arquivo(id: String) = File(pasta, id.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".json")

    suspend fun ler(id: String): Map<FonteLetra, List<LinhaLetra>>? = withContext(Dispatchers.IO) {
        if (!::pasta.isInitialized) return@withContext null
        val f = arquivo(id).takeIf { it.exists() } ?: return@withContext null
        runCatching {
            val o = JSONObject(f.readText())
            f.setLastModified(System.currentTimeMillis())
            o.keys().asSequence().mapNotNull { k ->
                val fonte = runCatching { FonteLetra.valueOf(k) }.getOrNull() ?: return@mapNotNull null
                val a = o.getJSONArray(k)
                fonte to (0 until a.length()).map { i ->
                    val l = a.getJSONObject(i)
                    LinhaLetra(l.getLong("t"), l.getString("k"), l.optString("r"), "")
                }
            }.toMap().takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    suspend fun salvar(id: String, achadas: Map<FonteLetra, List<LinhaLetra>>) = withContext(Dispatchers.IO) {
        if (!::pasta.isInitialized || achadas.isEmpty()) return@withContext
        val o = JSONObject()
        achadas.forEach { (f, ls) -> o.put(f.name, JSONArray(ls.map { JSONObject().put("t", it.inicioMs).put("k", it.kana).put("r", it.romaji) })) }
        runCatching { arquivo(id).writeText(o.toString()) }
        // Limite simples: apaga as menos usadas quando passa de MAXIMO.
        val arquivos = pasta.listFiles() ?: return@withContext
        if (arquivos.size > MAXIMO) arquivos.sortedBy { it.lastModified() }.take(arquivos.size - MAXIMO).forEach { it.delete() }
    }

    fun tamanhoBytes(): Long = if (::pasta.isInitialized) pasta.listFiles()?.sumOf { it.length() } ?: 0 else 0

    fun limpar() { if (::pasta.isInitialized) pasta.listFiles()?.forEach { it.delete() } }
}
