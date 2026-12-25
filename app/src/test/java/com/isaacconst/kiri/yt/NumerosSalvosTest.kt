package com.isaacconst.kiri.yt

import org.junit.Assert.assertEquals
import org.junit.Test

class NumerosSalvosTest {
    @Test
    fun oQueEGravadoVoltaIgual() {
        val numeros = mapOf("abc" to (EstatVideo(1_849_831_979, 17_000_000) to 5L), "def" to (EstatVideo(null, 3) to 7L))
        assertEquals(numeros, Estatisticas.deTexto(Estatisticas.paraTexto(numeros)))
    }
}
