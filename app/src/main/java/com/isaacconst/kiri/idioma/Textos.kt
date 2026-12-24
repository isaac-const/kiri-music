package com.isaacconst.kiri.idioma

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/** O idioma do app. [codigo] nulo segue o do aparelho (inglês quando não é português nem espanhol). */
enum class Idioma(val codigo: String?, private val pt: String) {
    Sistema(null, txt("Do sistema")), Portugues("pt", "Português"), Ingles("en", "English"), Espanhol("es", "Español");

    val rotulo: String get() = if (this == Sistema) tr(pt) else pt
}

/**
 * Os textos do app. O português é o que está escrito no código; inglês e espanhol ficam em
 * `resources/traducoes.tsv`, uma frase por linha: português, inglês e espanhol separados por tabulação.
 */
object Textos {
    /** "pt", "en" ou "es". É estado do Compose: a tela que mostra um texto se redesenha quando muda. */
    var atual by mutableStateOf(doAparelho())
        private set

    private val ouvintes = ArrayList<() -> Unit>()

    /** Quem guarda textos ou pede coisas no idioma (o YouTube Music, por exemplo) fica sabendo da troca. */
    fun aoMudar(ouvinte: () -> Unit) = synchronized(ouvintes) { ouvintes.add(ouvinte) }

    fun escolher(idioma: Idioma) {
        val novo = idioma.codigo ?: doAparelho()
        if (novo == atual) return
        atual = novo
        synchronized(ouvintes) { ouvintes.toList() }.forEach { it() }
    }

    fun doAparelho(): String = when (Locale.getDefault().language) { "pt" -> "pt"; "es" -> "es"; else -> "en" }

    /** Para datas e números no idioma escolhido. */
    val locale: Locale get() = when (atual) { "en" -> Locale.US; "es" -> Locale.forLanguageTag("es-ES"); else -> Locale.forLanguageTag("pt-BR") }

    /** O texto em português é a chave; o valor, (inglês, espanhol). */
    val tabela: Map<String, Pair<String, String>> by lazy {
        val fluxo = Textos::class.java.getResourceAsStream("/traducoes.tsv") ?: return@lazy emptyMap()
        fluxo.bufferedReader(Charsets.UTF_8).useLines { linhas ->
            linhas.mapNotNull { ler(it) }.toMap()
        }
    }

    internal fun ler(linha: String): Pair<String, Pair<String, String>>? {
        if (linha.isBlank() || linha.startsWith("#")) return null
        val c = linha.split('\t').map { it.replace("\\n", "\n") }
        return if (c.size == 3) c[0] to (c[1] to c[2]) else null
    }

    private val MARCA = Regex("""\{(\d)\}""")

    internal fun montar(texto: String, args: Array<out Any?>): String =
        if (args.isEmpty()) texto else MARCA.replace(texto) { m -> args.getOrNull(m.groupValues[1].toInt())?.toString() ?: m.value }
}

/** Traduz [pt] para o idioma do app; {0}, {1}... recebem os [args]. Sem tradução, fica o português. */
fun tr(pt: String, vararg args: Any?): String {
    val idioma = Textos.atual
    val texto = if (idioma == "pt") pt else Textos.tabela[pt]?.let { if (idioma == "en") it.first else it.second } ?: pt
    return Textos.montar(texto, args)
}

/** Só marca um texto guardado agora e traduzido depois com [tr], para o teste das traduções o encontrar. */
fun txt(pt: String): String = pt
