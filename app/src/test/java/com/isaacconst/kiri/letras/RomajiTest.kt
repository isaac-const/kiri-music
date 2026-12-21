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
}
