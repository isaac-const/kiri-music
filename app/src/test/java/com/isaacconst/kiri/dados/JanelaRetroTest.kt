package com.isaacconst.kiri.dados

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar

class JanelaRetroTest {
    private fun dia(ano: Int, mes: Int, d: Int) = GregorianCalendar(ano, mes, d)

    @Test fun dezembroInteiro() {
        assertTrue(naJanelaDaRetro(dia(2026, Calendar.DECEMBER, 1)))
        assertTrue(naJanelaDaRetro(dia(2026, Calendar.DECEMBER, 15)))
        assertTrue(naJanelaDaRetro(dia(2026, Calendar.DECEMBER, 31)))
    }

    @Test fun ultimosDezDiasDeMesDe30() {
        assertFalse(naJanelaDaRetro(dia(2026, Calendar.NOVEMBER, 20)))
        assertTrue(naJanelaDaRetro(dia(2026, Calendar.NOVEMBER, 21)))
        assertTrue(naJanelaDaRetro(dia(2026, Calendar.NOVEMBER, 30)))
    }

    @Test fun ultimosDezDiasDeFevereiro() {
        assertFalse(naJanelaDaRetro(dia(2027, Calendar.FEBRUARY, 18)))
        assertTrue(naJanelaDaRetro(dia(2027, Calendar.FEBRUARY, 19)))
        assertFalse(naJanelaDaRetro(dia(2028, Calendar.FEBRUARY, 19)))
        assertTrue(naJanelaDaRetro(dia(2028, Calendar.FEBRUARY, 20)))
    }

    @Test fun inicioDoMesFica() {
        assertFalse(naJanelaDaRetro(dia(2026, Calendar.JANUARY, 1)))
        assertFalse(naJanelaDaRetro(dia(2026, Calendar.JULY, 15)))
        assertTrue(naJanelaDaRetro(dia(2026, Calendar.JULY, 22)))
    }
}
