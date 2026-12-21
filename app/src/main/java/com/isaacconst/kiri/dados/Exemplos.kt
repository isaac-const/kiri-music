package com.isaacconst.kiri.dados

import com.isaacconst.kiri.R

/** Música fictícia, só para as prévias da tela Aparência. Não aparece na biblioteca nem no Início. */
object Exemplos {
    private fun l(seg: Double, kana: String, romaji: String, traducao: String) =
        LinhaLetra((seg * 1000).toLong(), kana, romaji, traducao)

    val umiNoMukou = Musica(
        id = "umi", titulo = "海のむこう", artista = "Nagisa Lab", capa = R.drawable.capa_c11, duracaoMs = 245_000,
        fonteLetra = "Letra de exemplo · romaji automático", tituloRomaji = "umi no mukou",
        letra = listOf(
            l(8.0, "波の音が聞こえる", "nami no oto ga kikoeru", "Ouço o som das ondas"),
            l(16.5, "夏の終わりの午後に", "natsu no owari no gogo ni", "Numa tarde de fim de verão"),
            l(25.0, "君の名前を呼んだ", "kimi no namae o yonda", "Chamei o seu nome"),
            l(33.5, "風がそっと答えた", "kaze ga sotto kotaeta", "O vento respondeu baixinho"),
            l(42.0, "遠くへ行かないで", "tooku e ikanaide", "Não vá para longe"),
            l(50.0, "まだここにいて", "mada koko ni ite", "Fique aqui mais um pouco"),
            l(58.0, "海のむこうまで", "umi no mukou made", "Até o outro lado do mar"),
            l(66.0, "一緒に歩こう", "issho ni arukou", "Vamos caminhar juntos"),
            l(80.0, "波の音が聞こえる", "nami no oto ga kikoeru", "Ouço o som das ondas"),
            l(88.5, "夏の終わりの午後に", "natsu no owari no gogo ni", "Numa tarde de fim de verão"),
            l(97.0, "君の名前を呼んだ", "kimi no namae o yonda", "Chamei o seu nome"),
            l(105.5, "風がそっと答えた", "kaze ga sotto kotaeta", "O vento respondeu baixinho"),
        ),
    )
}
