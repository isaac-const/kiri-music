package com.isaacconst.kiri.yt

import com.isaacconst.kiri.yt.Clipes.Candidato
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipesTest {
    private fun clipe(id: String, titulo: String, artista: String, dur: Int?, oficial: Boolean = true) =
        Candidato(id, titulo, listOf(artista), dur, oficial)

    @Test fun achaOClipeComOTituloIgual() {
        val r = Clipes.escolher("インフェルノ - Inferno", listOf("Mrs. GREEN APPLE"), 249, "abc", listOf(clipe("wf", "インフェルノ", "Mrs. GREEN APPLE", 252)))
        assertEquals("wf", r)
    }

    @Test fun achaQuandoOTituloDoVideoTemOArtistaEMarcas() {
        val r = Clipes.escolher("晴る - Sunny", listOf("Yorushika"), 250, null, listOf(clipe("Ck", "ヨルシカ - 晴る (OFFICIAL VIDEO)", "Yorushika", 255)))
        assertEquals("Ck", r)
    }

    @Test fun recusaOutraMusicaDoMesmoArtista() {
        val r = Clipes.escolher("IRIS OUT", listOf("Kenshi Yonezu"), 140, null, listOf(clipe("jd", "JANE DOE", "Kenshi Yonezu", 190)))
        assertNull(r)
    }

    @Test fun recusaVideoQueNaoEOClipeOficial() {
        val r = Clipes.escolher("シルエット", listOf("KANA-BOON"), 240, null, listOf(clipe("x", "シルエット", "KANA-BOON", 240, oficial = false)))
        assertNull(r)
    }

    @Test fun recusaArtistaDiferente() {
        val r = Clipes.escolher("Hello", listOf("Adele"), 295, null, listOf(clipe("x", "Hello", "Lionel Richie", 295)))
        assertNull(r)
    }

    @Test fun recusaDuracaoMuitoDiferente() {
        val r = Clipes.escolher("Song", listOf("Band"), 200, null, listOf(clipe("x", "Song", "Band", 420)))
        assertNull(r)
    }

    @Test fun recusaGravacaoAoVivoEOutrasVersoes() {
        val ao = clipe("ft", "ダーリン (From THE FIRST TAKE) - Darling (From THE FIRST TAKE)", "Keina Suda", 149)
        assertNull(Clipes.escolher("ダーリン - Darling", listOf("Keina Suda"), 148, null, listOf(ao)))
        assertNull(Clipes.escolher("Song", listOf("Band"), 200, null, listOf(clipe("a", "Song (Live at Budokan)", "Band", 200))))
        assertNull(Clipes.escolher("Song", listOf("Band"), 200, null, listOf(clipe("a", "Song [Official Lyric Video]", "Band", 200))))
        assertNull(Clipes.escolher("Song", listOf("Band"), 200, null, listOf(clipe("a", "Song - Remix", "Band", 200))))
        assertNull(Clipes.escolher("Song", listOf("Band"), 200, null, listOf(clipe("a", "Song / Cover", "Band", 200))))
    }

    @Test fun aceitaMarcaQueJaEstaNoTituloDaMusica() {
        assertEquals("a", Clipes.escolher("Live Forever", listOf("Oasis"), 276, null, listOf(clipe("a", "Live Forever (Official Video)", "Oasis", 276))))
        assertFalse(Clipes.outraVersao("Cover Me", "Cover Me (Official Video)"))
        assertTrue(Clipes.outraVersao("Song", "Song (Live)"))
    }

    @Test fun duracaoDesconhecidaNaoImpede() {
        assertTrue(Clipes.duracaoBate(null, 200))
        assertTrue(Clipes.duracaoBate(0, 200))
        assertTrue(Clipes.duracaoBate(200, 215))
        assertFalse(Clipes.duracaoBate(200, 330))
    }

    @Test fun preferOProprioVideoDaMusicaQuandoEleJaEOClipe() {
        val r = Clipes.escolher(
            "Song", listOf("Band"), 200, "meu",
            listOf(clipe("outro", "Song", "Band", 201), clipe("meu", "Song", "Band", 200)),
        )
        assertEquals("meu", r)
    }

    @Test fun pegaOPrimeiroBomEPulaOsRuins() {
        val r = Clipes.escolher(
            "Song", listOf("Band"), 200, null,
            listOf(clipe("ruim", "Outra", "Band", 200), clipe("bom", "Song (MV)", "Band", 205), clipe("bom2", "Song", "Band", 200)),
        )
        assertEquals("bom", r)
    }

    @Test fun palavraInteiraNaoPedaco() {
        assertFalse(Clipes.tituloBate("Of", "Office Hours"))
        assertTrue(Clipes.tituloBate("Office", "Office Hours"))
    }

    @Test fun separaArtistasEIgnoraAcentoDeMarcas() {
        assertEquals(listOf("A", "B", "C"), Clipes.separarArtistas("A, B & C"))
        assertEquals("song", Clipes.normalizar("Song [Official Video]"))
        assertEquals("song", Clipes.normalizar("Song \u3010MV\u3011"))
        assertTrue(Clipes.artistaBate(listOf("Yorushika"), listOf("ヨルシカ", "Yorushika")))
        assertTrue(Clipes.artistaBate(emptyList(), listOf("Qualquer")))
    }
}
