package com.isaacconst.kiri.letras

import com.atilika.kuromoji.ipadic.Token
import com.atilika.kuromoji.ipadic.Tokenizer

/**
 * Romaji gerado no aparelho, no estilo Hepburn. O Kuromoji separa as palavras e dá a leitura
 * dos kanji; depois cada leitura em katakana vira letras latinas.
 */
object Romaji {
    private val tokenizador by lazy { Tokenizer() }
    private val japones = Regex("[\\u3040-\\u30ff\\u4e00-\\u9fff\\u3400-\\u4dbf]")

    fun temJapones(texto: String) = japones.containsMatchIn(texto)

    private val kana = Regex("[\\u3040-\\u30ff]")

    /** A letra é japonesa quando alguma linha tem kana; só kanji pode ser chinês, que não ganha romaji. */
    fun letraJaponesa(linhas: List<com.isaacconst.kiri.dados.LinhaLetra>) = linhas.any { kana.containsMatchIn(it.kana) }

    /** Carrega o dicionário antes (leva um ou dois segundos na primeira vez). */
    fun aquecer() { tokenizador }

    // O dicionário lê 一人 e 二人 como "ichinin" e "ninin"; na fala (e nas letras) são "hitori" e "futari".
    private val pessoas = Regex("(一人|二人)(?!称)")

    private fun corrigirLeituras(texto: String) = pessoas.replace(texto) { if (it.value == "一人") "ひとり" else "ふたり" }

    fun converter(texto: String): String {
        if (!temJapones(texto)) return ""
        val sb = StringBuilder()
        var anterior: Token? = null
        var dobrar = false // ッ no fim da palavra anterior dobra a consoante desta (tomat + te)
        for (t in tokenizador.tokenize(corrigirLeituras(texto))) {
            var pedaco = romajiDe(t)
            if (dobrar && pedaco.firstOrNull()?.let { it.isLetter() && it !in "aeiou" } == true) {
                pedaco = (if (pedaco.startsWith("ch")) "t" else pedaco.first().toString()) + pedaco
            }
            dobrar = (t.reading ?: "").endsWith("ッ") || t.surface.endsWith("っ") || t.surface.endsWith("ッ")
            if (pedaco.isEmpty()) { anterior = t; continue }
            val p1 = t.partOfSpeechLevel1
            val pontuacao = p1 == "記号"
            // Cola no anterior: conjugação de verbo e adjetivo (tabe+ta, shina+i), "te/de" de ligação e o "n" de "nan desu".
            val colar = pontuacao ||
                (p1 == "助動詞" && anterior?.partOfSpeechLevel1 in setOf("動詞", "形容詞", "助動詞")) ||
                t.partOfSpeechLevel2 == "接尾" ||
                (t.partOfSpeechLevel2 == "接続助詞" && t.surface in setOf("て", "で", "ちゃ", "じゃ")) ||
                (p1 == "名詞" && t.surface == "ん")
            if (sb.isNotEmpty() && !colar && !sb.endsWith(" ")) sb.append(' ')
            sb.append(pedaco)
            if (pontuacao && pedaco in setOf(",", ".", "!", "?")) sb.append(' ')
            anterior = t
        }
        return sb.toString().replace(Regex(" +"), " ").replace(" ,", ",").replace(" .", ".").trim()
    }

    /** Ainda sobrou kanji (palavra fora do dicionário)? */
    fun incompleto(romaji: String) = temJapones(romaji)

    private fun romajiDe(t: Token): String {
        val s = t.surface
        if (t.partOfSpeechLevel1 == "記号" || !temJapones(s)) return pontuacao[s] ?: s
        if (t.partOfSpeechLevel1 == "助詞") when (s) {
            "は" -> return "wa"
            "へ" -> return "e"
            "を" -> return "o"
        }
        val leitura = t.reading?.takeIf { it != "*" } ?: paraKatakana(s)
        return kana(leitura)
    }

    private val pontuacao = mapOf(
        "、" to ",", "。" to ".", "！" to "!", "？" to "?", "「" to "", "」" to "", "『" to "", "』" to "",
        "（" to "(", "）" to ")", "・" to " ", "～" to "~", "…" to "...", "　" to " ",
    )

    fun paraKatakana(s: String) = buildString { s.forEach { c -> append(if (c in 'ぁ'..'ゖ') c + 0x60 else c) } }

    private val duplas = mapOf(
        "キャ" to "kya", "キュ" to "kyu", "キョ" to "kyo", "シャ" to "sha", "シュ" to "shu", "ショ" to "sho", "シェ" to "she",
        "チャ" to "cha", "チュ" to "chu", "チョ" to "cho", "チェ" to "che", "ニャ" to "nya", "ニュ" to "nyu", "ニョ" to "nyo",
        "ヒャ" to "hya", "ヒュ" to "hyu", "ヒョ" to "hyo", "ミャ" to "mya", "ミュ" to "myu", "ミョ" to "myo",
        "リャ" to "rya", "リュ" to "ryu", "リョ" to "ryo", "ギャ" to "gya", "ギュ" to "gyu", "ギョ" to "gyo",
        "ジャ" to "ja", "ジュ" to "ju", "ジョ" to "jo", "ジェ" to "je", "ビャ" to "bya", "ビュ" to "byu", "ビョ" to "byo",
        "ピャ" to "pya", "ピュ" to "pyu", "ピョ" to "pyo", "ヂャ" to "ja", "ヂュ" to "ju", "ヂョ" to "jo",
        "ファ" to "fa", "フィ" to "fi", "フェ" to "fe", "フォ" to "fo", "ティ" to "ti", "ディ" to "di", "トゥ" to "tu", "ドゥ" to "du",
        "ウィ" to "wi", "ウェ" to "we", "ウォ" to "wo", "ヴァ" to "va", "ヴィ" to "vi", "ヴェ" to "ve", "ヴォ" to "vo",
        "ツァ" to "tsa", "ツェ" to "tse", "ツォ" to "tso", "イェ" to "ye",
    )
    private val simples = mapOf(
        'ア' to "a", 'イ' to "i", 'ウ' to "u", 'エ' to "e", 'オ' to "o", 'カ' to "ka", 'キ' to "ki", 'ク' to "ku", 'ケ' to "ke", 'コ' to "ko",
        'サ' to "sa", 'シ' to "shi", 'ス' to "su", 'セ' to "se", 'ソ' to "so", 'タ' to "ta", 'チ' to "chi", 'ツ' to "tsu", 'テ' to "te", 'ト' to "to",
        'ナ' to "na", 'ニ' to "ni", 'ヌ' to "nu", 'ネ' to "ne", 'ノ' to "no", 'ハ' to "ha", 'ヒ' to "hi", 'フ' to "fu", 'ヘ' to "he", 'ホ' to "ho",
        'マ' to "ma", 'ミ' to "mi", 'ム' to "mu", 'メ' to "me", 'モ' to "mo", 'ヤ' to "ya", 'ユ' to "yu", 'ヨ' to "yo",
        'ラ' to "ra", 'リ' to "ri", 'ル' to "ru", 'レ' to "re", 'ロ' to "ro", 'ワ' to "wa", 'ヰ' to "i", 'ヱ' to "e", 'ヲ' to "o", 'ン' to "n",
        'ガ' to "ga", 'ギ' to "gi", 'グ' to "gu", 'ゲ' to "ge", 'ゴ' to "go", 'ザ' to "za", 'ジ' to "ji", 'ズ' to "zu", 'ゼ' to "ze", 'ゾ' to "zo",
        'ダ' to "da", 'ヂ' to "ji", 'ヅ' to "zu", 'デ' to "de", 'ド' to "do", 'バ' to "ba", 'ビ' to "bi", 'ブ' to "bu", 'ベ' to "be", 'ボ' to "bo",
        'パ' to "pa", 'ピ' to "pi", 'プ' to "pu", 'ペ' to "pe", 'ポ' to "po", 'ヴ' to "vu",
        'ァ' to "a", 'ィ' to "i", 'ゥ' to "u", 'ェ' to "e", 'ォ' to "o", 'ャ' to "ya", 'ュ' to "yu", 'ョ' to "yo", 'ヮ' to "wa",
    )

    /** Katakana para romaji: trata os pequenos (ャ), a pausa ッ e o traço de vogal longa ー. */
    fun kana(k: String): String {
        val sb = StringBuilder()
        var dobrar = false
        var i = 0
        while (i < k.length) {
            val c = k[i]
            if (c == 'ッ') { dobrar = true; i++; continue }
            if (c == 'ー') { sb.lastOrNull { it in "aeiou" }?.let(sb::append); i++; continue }
            val par = if (i + 1 < k.length) duplas[k.substring(i, i + 2)] else null
            val som = par ?: simples[c]?.toString() ?: c.toString()
            if (dobrar && som.first().isLetter()) sb.append(if (som.startsWith("ch")) 't' else som.first())
            dobrar = false
            sb.append(som)
            i += if (par != null) 2 else 1
        }
        return sb.toString()
    }
}
