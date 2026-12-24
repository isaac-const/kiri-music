package com.isaacconst.kiri

import com.isaacconst.kiri.idioma.Textos
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Todo texto marcado com tr() ou txt() no código precisa ter inglês e espanhol, com os mesmos {0}, {1}. */
class TraducoesTest {
    private val chamada = Regex("""(?<![\w.])(?:tr|txt)\(\s*"((?:[^"\\$]|\\.|\$(?![A-Za-z_{]))*)"""")
    private val marca = Regex("""\{\d}""")

    private fun valor(literal: String) = literal.replace("\\n", "\n").replace("\\\"", "\"").replace("\\'", "'").replace("\\$", "$")

    private val textos: List<String> = File("src/main/java").walk()
        .filter { it.extension == "kt" && it.name != "Textos.kt" }
        .flatMap { f -> chamada.findAll(f.readText()).map { valor(it.groupValues[1]) } }
        .distinct().toList()

    @Test
    fun todoTextoTemTraducao() {
        assertTrue("o código não foi encontrado", textos.size > 500)
        val faltando = textos.filter { it !in Textos.tabela }
        assertTrue("Sem tradução em traducoes.tsv:\n" + faltando.joinToString("\n"), faltando.isEmpty())
    }

    @Test
    fun traducoesGuardamOsMesmosValores() {
        fun marcas(t: String) = marca.findAll(t).map { it.value }.sorted().toList()
        val erradas = Textos.tabela.filter { (pt, t) -> marcas(pt) != marcas(t.first) || marcas(pt) != marcas(t.second) || t.first.isBlank() || t.second.isBlank() }.keys
        assertTrue("Valores diferentes entre os idiomas:\n" + erradas.joinToString("\n"), erradas.isEmpty())
    }
}
