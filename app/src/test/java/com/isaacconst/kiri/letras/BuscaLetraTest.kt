package com.isaacconst.kiri.letras

import org.junit.Assert.assertEquals
import org.junit.Test

class BuscaLetraTest {
    private fun primeira(titulo: String, artista: String) = Lrc.buscas(titulo, artista).first().titulo

    @Test
    fun tituloDeVideoViraSoONomeDaMusica() {
        assertEquals("花に亡霊", primeira("ヨルシカ「花に亡霊」(OFFICIAL VIDEO)", "Yorushika"))
        assertEquals("アイドル", primeira("YOASOBI「アイドル」 Official Music Video", "YOASOBI"))
        assertEquals("堕天", primeira("【MV】Creepy Nuts - 堕天(DATEN)", "Creepy Nuts"))
        assertEquals("No.1", primeira("DISH// - No.1 [Official Video] (TVアニメ「僕のヒーローアカデミア」第5期OPテーマ)", "DISH//"))
        assertEquals("KICK BACK", primeira("米津玄師  Kenshi Yonezu - KICK BACK", "Kenshi Yonezu"))
        assertEquals("SPECIALZ", primeira("King Gnu - SPECIALZ / TVアニメ「呪術廻戦」OP", "King Gnu"))
    }

    @Test
    fun tituloComumFicaComoEstaESobraATentativaSoPeloTitulo() {
        assertEquals(listOf(BuscaLetra("Sesame", "Kroi"), BuscaLetra("Sesame", "")), Lrc.buscas("Sesame", "Kroi, Outro"))
    }

    @Test
    fun videoDeOutroCanalAchaOArtistaNoTitulo() {
        val t = "[Lyrics video] Nakitai Watashi wa Neko wo Kaburu OST | Yorushika - Ghost In A Flower"
        assertEquals(BuscaLetra("Ghost In A Flower", "Yorushika"), Lrc.buscas(t, "Yuna kun")[1])
        assertEquals("SPECIALZ", primeira("SPECIALZ / King Gnu - cover 【とら】", "とら / tora"))
    }

    @Test
    fun resultadoDeOutraMusicaNaoServe() {
        // Busca ruim: mesma duração não basta.
        assertEquals(0, Lrc.nota(BuscaLetra("Yorushika", "Yuna kun"), "unravel", "ヨルシカ", 1_000))
        assertEquals(0, Lrc.nota(BuscaLetra("Ghost In A Flower", "Yorushika"), "Ghost In A Flower", "Will Stetson", 1_000))
        assertEquals(3, Lrc.nota(BuscaLetra("SPECIALZ", "King Gnu"), "SPECIALZ (Live)", "King Gnu", 9_000))
        assertEquals(2, Lrc.nota(BuscaLetra("花に亡霊", "Yorushika"), "花に亡霊", "ヨルシカ", 4_000))
        assertEquals(1, Lrc.nota(BuscaLetra("Idol", "YOASOBI"), "アイドル", "YOASOBI", 0))
        assertEquals(0, Lrc.nota(BuscaLetra("Idol", "YOASOBI"), "群青", "YOASOBI", 30_000))
    }

    @Test
    fun canalQueNaoEOArtistaTentaOsDoisLados() {
        assertEquals(
            listOf(BuscaLetra("Ado", "Canal"), BuscaLetra("唱", "Ado"), BuscaLetra("Ado", "")),
            Lrc.buscas("Ado - 唱", "Canal"),
        )
    }
}
