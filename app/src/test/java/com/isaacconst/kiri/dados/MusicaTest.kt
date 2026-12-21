package com.isaacconst.kiri.dados

import org.junit.Assert.assertEquals
import org.junit.Test

class MusicaTest {
    private fun m(artista: String, refs: List<ArtistaRef> = emptyList()) =
        Musica("x", "Título", artista, 0, 0, artistas = refs)

    @Test
    fun comIdsUsaOsArtistasDoYouTubeMusic() {
        val refs = listOf(ArtistaRef("Tyler, The Creator", "UC1"), ArtistaRef("Kali Uchis", "UC2"))
        assertEquals(refs, m("Tyler, The Creator, Kali Uchis", refs).artistasParaAbrir)
    }

    @Test
    fun semIdsSeparaOsNomesDoTexto() {
        assertEquals(
            listOf("Post Malone", "Swae Lee", "Drake"),
            m("Post Malone, Swae Lee & Drake").artistasParaAbrir.map { it.nome },
        )
        assertEquals(null, m("YOASOBI").artistasParaAbrir.single().id)
    }

    @Test
    fun artistaVazioNaoTemPaginaParaAbrir() {
        assertEquals(emptyList<ArtistaRef>(), m("").artistasParaAbrir)
    }
}
