package com.isaacconst.kiri.descobrir

import com.isaacconst.kiri.dados.Armazem
import com.isaacconst.kiri.dados.Musica
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DescobrirTest {
    private val dia = 86_400_000L
    private val agora = 1_800_000_000_000L

    private fun m(id: String, artista: String) = Musica(id, "Música $id", artista, 0, 0, videoId = id)
    private fun a(musica: Musica, haDias: Int) = Armazem.Audicao(musica, agora - haDias * dia, 0)

    @Test
    fun audienciaLePortuguesEIngles() {
        assertEquals(7_500_000L, Descobrir.audiencia("7,5\u00a0mi"))
        assertEquals(195_000L, Descobrir.audiencia("195 mil"))
        assertEquals(1_010_000L, Descobrir.audiencia("1,01 mi"))
        assertEquals(1_200_000L, Descobrir.audiencia("1.2M"))
        assertEquals(34_000_000L, Descobrir.audiencia("Artista • 34 mi ouvintes"))
        assertEquals(523L, Descobrir.audiencia("523"))
        assertNull(Descobrir.audiencia("sem número"))
        assertNull(Descobrir.audiencia(null))
    }

    @Test
    fun intercalarPegaUmaDeCadaListaPorVez() {
        assertEquals(listOf(1, 4, 5, 2, 6, 3), Descobrir.intercalar(listOf(listOf(1, 2, 3), listOf(4), listOf(5, 6))))
    }

    @Test
    fun favoritosPesamMaisAsOuvidasHaPouco() {
        val g = Gosto(
            historico = listOf(a(m("1", "Recente"), 1), a(m("2", "Antigo"), 400), a(m("3", "Antigo"), 400), a(m("4", "Antigo"), 400)),
            curtidas = emptyList(), agora = agora,
        )
        // Três audições de 400 dias atrás (~0,05 cada) pesam menos que uma de ontem (~1).
        assertEquals(listOf("recente", "antigo"), g.favoritos(2))
    }

    @Test
    fun curtidaDaPesoEOArtistaFicaConhecido() {
        val g = Gosto(listOf(a(m("1", "A"), 2)), listOf(m("9", "Post Malone, Swae Lee")), agora)
        assertTrue("post malone" in g.conhecidos)
        assertTrue("swae lee" in g.conhecidos)
        assertFalse("outro" in g.conhecidos)
        assertEquals("post malone", g.favoritos(1).first())
    }

    @Test
    fun esquecidasSaoAsCurtidasQueNaoTocamHaMuitoTempo() {
        val recente = m("1", "A")
        val antiga = m("2", "B")
        val nunca = m("3", "C")
        val g = Gosto(listOf(a(recente, 3), a(antiga, 100)), listOf(recente, antiga, nunca), agora)
        // Poucas curtidas esquecidas: completa com as ouvidas faz tempo.
        assertEquals(setOf("2", "3"), g.esquecidas(45).map { it.id }.toSet())
    }

    @Test
    fun poucoHistoricoNaoBastaParaSugerir() {
        assertFalse(Gosto(listOf(a(m("1", "A"), 1)), emptyList(), agora).suficiente)
        assertTrue(Gosto((1..5).map { a(m("$it", "A"), it) }, emptyList(), agora).suficiente)
    }

    @Test
    fun umSucessoTiraOArtistaDosMenosConhecidos() = runBlocking {
        val views = mapOf("1" to 300_000L, "2" to 40_700_000L, "3" to 90_000L)
        val musicas = listOf(m("1", "A"), m("2", "A"), m("3", "A"))
        assertNull(Descobrir.poucoTocadas(musicas, views::get))
        // Sem o sucesso ele entra, e a música sem número fica de fora.
        assertEquals(listOf("1", "3"), Descobrir.poucoTocadas(listOf(m("1", "A"), m("3", "A"), m("4", "A")), views::get)?.map { it.id })
        assertEquals(emptyList<String>(), Descobrir.poucoTocadas(listOf(m("4", "A")), views::get)?.map { it.id })
    }

    @Test
    fun comLimiteDeCemMilOArtistaPequenoEntraSoComAsMenores() = runBlocking {
        val views = mapOf("1" to 300_000L, "2" to 1_500_000L, "3" to 90_000L)
        assertEquals(listOf("3"), Descobrir.poucoTocadas(listOf(m("1", "A"), m("3", "A")), views::get, 100_000L)?.map { it.id })
        assertNull(Descobrir.poucoTocadas(listOf(m("2", "A"), m("3", "A")), views::get, 100_000L))
    }
}
