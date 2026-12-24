package com.isaacconst.kiri.yt

import org.junit.Assert.assertEquals
import org.junit.Test

class ContagensTest {
    private fun video(id: String, vararg textos: String) = """{"lockupViewModel":{"contentId":"$id","metadata":{"lockupMetadataViewModel":{"metadata":{"metadataRows":[{"metadataParts":[""" +
        textos.joinToString(",") { """{"text":{"content":"$it"}}""" } + "]}]}}}}}"

    private fun linha(id: String, vararg textos: String) = """{"musicResponsiveListItemRenderer":{"playlistItemData":{"videoId":"$id"},"flexColumns":[""" +
        textos.joinToString(",") { """{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"$it"}]}}}""" } + "]}}"

    @Test
    fun leAsViewsDeCadaVideoDaLista() {
        val lista = """{"contents":[${video("aaa", "NAKIGOTO", "39K views", "8 months ago")},${video("bbb", "X", "1.2M views")},${video("ccc", "Y", "No views")},${video("ddd", "Z", "523 views")}]}"""
        assertEquals(mapOf("aaa" to 39_000L, "bbb" to 1_200_000L, "ddd" to 523L), Contagens.lerViews(lista))
    }

    @Test
    fun leAsReproducoesDaPagina() {
        val pagina = """{"contents":[${linha("aaa", "i", "POP ART TOWN", "412K plays")},${linha("bbb", "Plays", "Banda")},${linha("ccc", "Nova", "Alguém", "1 play")}]}"""
        assertEquals(mapOf("aaa" to 412_000L, "ccc" to 1L), Contagens.lerReproducoes(pagina))
    }
}
