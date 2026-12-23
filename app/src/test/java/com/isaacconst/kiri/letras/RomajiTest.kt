package com.isaacconst.kiri.letras

import org.junit.Assert.assertEquals
import org.junit.Test

class RomajiTest {
    @Test
    fun duasPessoasSeLeFutariENaoNinin() {
        assertEquals("futari dake no sora ga hirogaru yoru ni", Romaji.converter("二人だけの空が広がる夜に"))
    }

    @Test
    fun umaPessoaSeLeHitori() {
        assertEquals("hitori de aruku", Romaji.converter("一人で歩く"))
    }

    @Test
    fun primeiraPessoaGramaticalContinuaComALeituraDoDicionario() {
        assertEquals("ichininshou", Romaji.converter("一人称"))
    }

    @Test
    fun romajiDaFontePorSilabasViraPalavras() {
        fun junto(fonte: String, japones: String) = Romaji.juntarPorPalavra(fonte, Romaji.converter(japones))
        assertEquals("ai, aishiteru aishiteru", junto("a i、a i shi te ru a i shi te ru", "愛、愛してる 愛してる"))
        assertEquals("ridoo maku wa orita no da", junto("ri doo ma ku wa o ri ta no da", "リドー 幕は下りたのだ"))
        assertEquals("furikaerazu ni kiite kure", junto("fu ri ka e ra zu ni ki i te ku re", "振り返らずに聞いてくれ"))
    }

    @Test
    fun romajiJaSeparadoPorPalavraNaoMuda() {
        assertEquals("kimi no namae wo yonda", Romaji.juntarPorPalavra("kimi no namae wo yonda", "kimi no namae o yonda"))
    }
}
