package com.isaacconst.kiri.yt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EstatisticasTest {
    /** Só o que importa da página real: a contagem de visualizações, o botão de curtir (duas vezes). */
    private fun pagina(curtir: String) = """
        {"contents":{"twoColumnWatchNextResults":{"results":{"results":{"contents":[{"videoPrimaryInfoRenderer":{
          "viewCount":{"videoViewCountRenderer":{"viewCount":{"simpleText":"17,452,530 views"},"shortViewCount":{"simpleText":"17M views"}}},
          "videoActions":{"menuRenderer":{"topLevelButtons":[{"segmentedLikeDislikeButtonViewModel":{"likeButtonViewModel":{"likeButtonViewModel":{
            "toggleButtonViewModel":{"toggleButtonViewModel":{"defaultButtonViewModel":{"buttonViewModel":$curtir}}}}}}}]}},
          "trackingParams":"x"}}]}}}},
         "playerOverlays":{"quickActions":{"likeButtonViewModel":{"toggleButtonViewModel":{"title":"Like"}}}}}
    """.trimIndent()

    @Test fun leVisualizacoesECurtidas() {
        val e = Estatisticas.ler(pagina("""{"title":"84K","accessibilityText":"like this video along with 84,506 other people"}"""))!!
        assertEquals(17_452_530L, e.visualizacoes)
        assertEquals(84_506L, e.curtidas)
    }

    @Test fun semTextoDeAcessibilidadeUsaOResumoDoBotao() {
        val e = Estatisticas.ler(pagina("""{"title":"84K"}"""))!!
        assertEquals(84_000L, e.curtidas)
    }

    @Test fun paginaSemNadaDevolveNulo() {
        assertNull(Estatisticas.ler("{}"))
        assertNull(Estatisticas.ler("isto não é json"))
    }

    @Test fun numerosCurtos() {
        assertEquals(1_200_000L, Estatisticas.numeroCurto("1.2M"))
        assertEquals(523L, Estatisticas.numeroCurto("523"))
        assertEquals(2_000_000_000L, Estatisticas.numeroCurto("2B"))
        assertNull(Estatisticas.numeroCurto("Like"))
    }

    @Test fun numeroCurtoAoLadoDoIcone() {
        assertEquals("523", EstatVideo.curto(523))
        assertEquals("12 mil", EstatVideo.curto(12_000))
        assertEquals("84,5 mil", EstatVideo.curto(84_506))
        assertEquals("1 mi", EstatVideo.curto(999_900))
        assertEquals("17,5 mi", EstatVideo.curto(17_452_530))
        assertEquals("1,8 bi", EstatVideo.curto(1_849_059_596))
    }
}
