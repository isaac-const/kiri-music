package com.isaacconst.kiri.dados

import android.content.Context
import com.isaacconst.kiri.idioma.Idioma
import com.isaacconst.kiri.idioma.Textos
import com.isaacconst.kiri.idioma.tr
import com.isaacconst.kiri.idioma.txt
import com.isaacconst.kiri.letras.Romaji
import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

/** Cores fixas usadas quando a cor da música está desligada. A semente gera o esquema inteiro. */
enum class CorFixa(private val pt: String, val semente: Color) {
    Azul(txt("Azul"), Color(0xFF3B3D4B)),
    Pessego(txt("Pêssego"), Color(0xFF845B40)),
    Verde(txt("Verde"), Color(0xFF515A4B)),
    Ambar(txt("Âmbar"), Color(0xFFE9992D)),
    /** A cor que a pessoa escolheu ([Ajustes.corPropria]). */
    Propria(txt("Sua cor"), Color(0xFF3B3D4B));

    val rotulo: String get() = tr(pt)
}

enum class Intensidade(private val pt: String, private val ptDetalhe: String) {
    Fiel(txt("Fiel à capa"), txt("A cor da capa como ela é, com fundos e cartões no mesmo tom")),
    Suave(txt("Suave"), txt("Cores calmas e fundos quase neutros")),
    Vibrante(txt("Vibrante"), txt("Cores fortes e bem saturadas")),
    Expressiva(txt("Expressiva"), txt("Mistura de tons para um visual mais ousado"));

    val rotulo: String get() = tr(pt)
    val detalhe: String get() = tr(ptDetalhe)
}
enum class Tema(private val pt: String) {
    Claro(txt("Claro")), Escuro(txt("Escuro")), Sistema(txt("Do sistema"));

    val rotulo: String get() = tr(pt)
}
enum class EstiloMini(private val pt: String) {
    Cartao(txt("Cartão")), Barra(txt("Barra")), Pilula(txt("Pílula")), Expressivo(txt("Expressivo"));

    val rotulo: String get() = tr(pt)
}
enum class FormatoCapa(private val pt: String) {
    Biscoito(txt("Biscoito")), Arco(txt("Arco")), Quadrado(txt("Quadrado")), Redondo(txt("Redondo"));

    val rotulo: String get() = tr(pt)
}
/** Como são os botões de voltar, tocar e avançar do player. */
enum class BotoesPlayer(private val pt: String) {
    Juntos(txt("Juntos")), Circulos(txt("Círculos")), Simples(txt("Simples")), Grandes(txt("Grandes"));

    val rotulo: String get() = tr(pt)
}
/** O desenho da linha de progresso do player. */
enum class LinhaProgresso(private val pt: String) {
    Onda(txt("Onda")), Reta(txt("Reta")), Fina(txt("Fina")), Grossa(txt("Grossa")), Barras(txt("Barras"));

    val rotulo: String get() = tr(pt)
}
enum class ModoLetra(private val pt: String) {
    RomajiGrande("Romaji"), KanaGrande(txt("Original"));

    val rotulo: String get() = tr(pt)
}

/** Como o Kiri completa a fila: o que entra depois das músicas que você escolheu. */
enum class ModoFila(private val pt: String, private val ptDetalhe: String) {
    Padrao(txt("Padrão"), txt("Rádio do YouTube Music")),
    Descobrir(txt("Descobrir"), txt("Músicas que você ainda não ouviu")),
    Artista(txt("Mesmo artista"), txt("Mais músicas de quem está tocando")),
    Favoritas(txt("Favoritas"), txt("O que você marcou com Gostei e mais ouve"));

    val rotulo: String get() = tr(pt)
    val detalhe: String get() = tr(ptDetalhe)
}

/** De onde vem a letra. [Auto] tenta na ordem LrcLib, NetEase, KuGou e YouTube Music. */
enum class FonteLetra(private val pt: String) {
    Auto(txt("Automático")), LrcLib("LrcLib"), NetEase("NetEase"), KuGou("KuGou"), YtMusic("YouTube Music");

    val rotulo: String get() = tr(pt)
}

/** Romaji gerado no aparelho (separado por palavra) ou o que vem pronto da fonte, quando houver. */
enum class OrigemRomaji(private val pt: String) {
    Automatico(txt("Gerado no app")), DaFonte(txt("Da fonte, quando houver"));

    val rotulo: String get() = tr(pt)
}

enum class Qualidade(private val pt: String, private val ptDetalhe: String) {
    Alta(txt("Alta"), txt("Melhor som, usa mais dados")),
    Economia(txt("Economia de dados"), txt("Som mais leve, bom para o 4G"));

    val rotulo: String get() = tr(pt)
    val detalhe: String get() = tr(ptDetalhe)
}

data class Ajustes(
    val corDaMusica: Boolean = true,
    val corFixa: CorFixa = CorFixa.Azul,
    val intensidade: Intensidade = Intensidade.Fiel,
    val tema: Tema = Tema.Sistema,
    val pretoTotal: Boolean = false,
    val altoContraste: Boolean = false,
    val nomesRomaji: Boolean = true,
    val formatoCapa: FormatoCapa = FormatoCapa.Biscoito,
    val estiloMini: EstiloMini = EstiloMini.Cartao,
    val modoLetra: ModoLetra = ModoLetra.RomajiGrande,
    val traducao: Boolean = false,
    val fonteLetra: FonteLetra = FonteLetra.Auto,
    val origemRomaji: OrigemRomaji = OrigemRomaji.Automatico,
    val qualidade: Qualidade = Qualidade.Alta,
    val pularSilencio: Boolean = false,
    val retomarFila: Boolean = true,
    val normalizarVolume: Boolean = true,
    /** Espaço para guardar o áudio já tocado (0 = não guardar). */
    val limiteCacheMb: Int = 1024,
    val radioInfinito: Boolean = true,
    val pularErro: Boolean = true,
    val pararAoFechar: Boolean = false,
    val velocidade: Float = 1f,
    val tom: Float = 1f,
    val eqLigado: Boolean = false,
    /** Ganho de cada banda em milibéis, separado por vírgula (vazio = tudo em 0). */
    val eqBandas: String = "",
    val eqPredefinicao: String = txt("Plano"),
    /** Reforço de grave, 0 a 1000. */
    val eqGrave: Int = 0,
    val historicoPausado: Boolean = false,
    val timerSuave: Boolean = true,
    /** Biblioteca: músicas em duas colunas (grade) ou em lista. */
    val bibliotecaGrade: Boolean = true,
    /** Ao criar uma playlist com a conta conectada: criar no YouTube Music (e não só no app). */
    val playlistNoYt: Boolean = false,
    /** Só baixa músicas em Wi-Fi (rede sem cobrança por dados). Começa desligado. */
    val baixarSoWifi: Boolean = false,
    /** Trecho do clipe em loop no fundo do player. Começa desligado: toma a tela toda. */
    val canvas: Boolean = false,
    /** Baixa sozinho as músicas curtidas da conta. Começa desligado: ocupa espaço. */
    val baixarCurtidas: Boolean = false,
    /** Não mostra músicas marcadas como explícitas vindas do YouTube Music. Começa desligado. */
    val esconderExplicitas: Boolean = false,
    /** A próxima música entra enquanto a atual termina. Começa desligado. */
    val crossfade: Boolean = false,
    /** Duração da mistura, em segundos. */
    val crossfadeSegundos: Int = 5,
    /** Fila automática: de onde vêm as músicas que entram quando a fila acaba. */
    val modoFila: ModoFila = ModoFila.Padrao,
    /** Descobrir, menos conhecidos: views máximas que uma música do artista pode ter. */
    val tetoViews: Int = 5_000_000,
    /** A cor escolhida em "Sua cor", em ARGB. */
    val corPropria: Int = 0xFF7E57C2.toInt(),
    val botoesPlayer: BotoesPlayer = BotoesPlayer.Juntos,
    val linhaProgresso: LinhaProgresso = LinhaProgresso.Onda,
    /** Modo de brincadeira: todas as capas viram fotos do Manoel Gomes. */
    val capasManoel: Boolean = false,
    val idioma: Idioma = Idioma.Sistema,
)

private val Context.loja by preferencesDataStore("ajustes")

class RepositorioAjustes(private val contexto: Context) {
    private object K {
        val corDaMusica = booleanPreferencesKey("cor_da_musica")
        val corFixa = stringPreferencesKey("cor_fixa")
        val intensidade = stringPreferencesKey("estilo_da_cor") // chave nova: quem já tinha escolhido outro estilo passa a ver o Fiel até escolher de novo
        val tema = stringPreferencesKey("tema")
        val pretoTotal = booleanPreferencesKey("preto_total")
        val altoContraste = booleanPreferencesKey("alto_contraste")
        val nomesRomaji = booleanPreferencesKey("nomes_romaji")
        val formatoCapa = stringPreferencesKey("formato_capa")
        val estiloMini = stringPreferencesKey("estilo_mini")
        val modoLetra = stringPreferencesKey("modo_letra")
        val traducao = booleanPreferencesKey("traducao")
        val fonteLetra = stringPreferencesKey("fonte_letra")
        val origemRomaji = stringPreferencesKey("origem_romaji")
        val qualidade = stringPreferencesKey("qualidade")
        val pularSilencio = booleanPreferencesKey("pular_silencio")
        val retomarFila = booleanPreferencesKey("retomar_fila")
        val normalizarVolume = booleanPreferencesKey("normalizar_volume")
        val limiteCacheMb = intPreferencesKey("limite_cache_mb")
        val radioInfinito = booleanPreferencesKey("radio_infinito")
        val pularErro = booleanPreferencesKey("pular_erro")
        val pararAoFechar = booleanPreferencesKey("parar_ao_fechar")
        val velocidade = floatPreferencesKey("velocidade")
        val tom = floatPreferencesKey("tom")
        val eqLigado = booleanPreferencesKey("eq_ligado")
        val eqBandas = stringPreferencesKey("eq_bandas")
        val eqPredefinicao = stringPreferencesKey("eq_predefinicao")
        val eqGrave = intPreferencesKey("eq_grave")
        val historicoPausado = booleanPreferencesKey("historico_pausado")
        val timerSuave = booleanPreferencesKey("timer_suave")
        val bibliotecaGrade = booleanPreferencesKey("biblioteca_grade")
        val playlistNoYt = booleanPreferencesKey("playlist_no_yt")
        val baixarSoWifi = booleanPreferencesKey("baixar_so_wifi")
        val canvas = booleanPreferencesKey("canvas_ligado")
        val baixarCurtidas = booleanPreferencesKey("baixar_curtidas")
        val esconderExplicitas = booleanPreferencesKey("esconder_explicitas")
        val crossfade = booleanPreferencesKey("crossfade")
        val crossfadeSegundos = intPreferencesKey("crossfade_s")
        val modoFila = stringPreferencesKey("modo_fila")
        val tetoViews = intPreferencesKey("descobrir_teto_views")
        val corPropria = intPreferencesKey("cor_propria")
        val botoesPlayer = stringPreferencesKey("botoes_player")
        val linhaProgresso = stringPreferencesKey("linha_progresso")
        val capasManoel = booleanPreferencesKey("capas_manoel")
        val idioma = stringPreferencesKey("idioma")
    }

    private inline fun <reified E : Enum<E>> Preferences.enum(k: Preferences.Key<String>, padrao: E): E =
        this[k]?.let { v -> enumValues<E>().firstOrNull { it.name == v } } ?: padrao

    val ajustes: Flow<Ajustes> = contexto.loja.data.map { p ->
        val d = Ajustes()
        Ajustes(
            corDaMusica = p[K.corDaMusica] ?: d.corDaMusica,
            corFixa = p.enum(K.corFixa, d.corFixa),
            intensidade = p.enum(K.intensidade, d.intensidade),
            tema = p.enum(K.tema, d.tema),
            pretoTotal = p[K.pretoTotal] ?: d.pretoTotal,
            altoContraste = p[K.altoContraste] ?: d.altoContraste,
            nomesRomaji = p[K.nomesRomaji] ?: d.nomesRomaji,
            formatoCapa = p.enum(K.formatoCapa, d.formatoCapa),
            estiloMini = p.enum(K.estiloMini, d.estiloMini),
            modoLetra = p.enum(K.modoLetra, d.modoLetra),
            traducao = p[K.traducao] ?: d.traducao,
            fonteLetra = p.enum(K.fonteLetra, d.fonteLetra),
            origemRomaji = p.enum(K.origemRomaji, d.origemRomaji),
            qualidade = p.enum(K.qualidade, d.qualidade),
            pularSilencio = p[K.pularSilencio] ?: d.pularSilencio,
            retomarFila = p[K.retomarFila] ?: d.retomarFila,
            normalizarVolume = p[K.normalizarVolume] ?: d.normalizarVolume,
            limiteCacheMb = p[K.limiteCacheMb] ?: d.limiteCacheMb,
            radioInfinito = p[K.radioInfinito] ?: d.radioInfinito,
            pularErro = p[K.pularErro] ?: d.pularErro,
            pararAoFechar = p[K.pararAoFechar] ?: d.pararAoFechar,
            velocidade = p[K.velocidade] ?: d.velocidade,
            tom = p[K.tom] ?: d.tom,
            eqLigado = p[K.eqLigado] ?: d.eqLigado,
            eqBandas = p[K.eqBandas] ?: d.eqBandas,
            eqPredefinicao = p[K.eqPredefinicao] ?: d.eqPredefinicao,
            eqGrave = p[K.eqGrave] ?: d.eqGrave,
            historicoPausado = p[K.historicoPausado] ?: d.historicoPausado,
            timerSuave = p[K.timerSuave] ?: d.timerSuave,
            bibliotecaGrade = p[K.bibliotecaGrade] ?: d.bibliotecaGrade,
            playlistNoYt = p[K.playlistNoYt] ?: d.playlistNoYt,
            baixarSoWifi = p[K.baixarSoWifi] ?: d.baixarSoWifi,
            canvas = p[K.canvas] ?: d.canvas,
            baixarCurtidas = p[K.baixarCurtidas] ?: d.baixarCurtidas,
            esconderExplicitas = p[K.esconderExplicitas] ?: d.esconderExplicitas,
            crossfade = p[K.crossfade] ?: d.crossfade,
            crossfadeSegundos = (p[K.crossfadeSegundos] ?: d.crossfadeSegundos).coerceIn(2, 12),
            modoFila = p.enum(K.modoFila, d.modoFila),
            tetoViews = p[K.tetoViews] ?: d.tetoViews,
            corPropria = p[K.corPropria] ?: d.corPropria,
            botoesPlayer = p.enum(K.botoesPlayer, d.botoesPlayer),
            linhaProgresso = p.enum(K.linhaProgresso, d.linhaProgresso),
            capasManoel = p[K.capasManoel] ?: d.capasManoel,
            idioma = p.enum(K.idioma, d.idioma),
        )
    }.onEach { Textos.escolher(it.idioma); Romaji.nosNomes = it.nomesRomaji }

    suspend fun salvar(novo: Ajustes) {
        contexto.loja.edit { p ->
            p[K.corDaMusica] = novo.corDaMusica
            p[K.corFixa] = novo.corFixa.name
            p[K.intensidade] = novo.intensidade.name
            p[K.tema] = novo.tema.name
            p[K.pretoTotal] = novo.pretoTotal
            p[K.altoContraste] = novo.altoContraste
            p[K.nomesRomaji] = novo.nomesRomaji
            p[K.formatoCapa] = novo.formatoCapa.name
            p[K.estiloMini] = novo.estiloMini.name
            p[K.modoLetra] = novo.modoLetra.name
            p[K.traducao] = novo.traducao
            p[K.qualidade] = novo.qualidade.name
            p[K.pularSilencio] = novo.pularSilencio
            p[K.retomarFila] = novo.retomarFila
            p[K.normalizarVolume] = novo.normalizarVolume
            p[K.limiteCacheMb] = novo.limiteCacheMb
            p[K.radioInfinito] = novo.radioInfinito
            p[K.pularErro] = novo.pularErro
            p[K.pararAoFechar] = novo.pararAoFechar
            p[K.velocidade] = novo.velocidade
            p[K.tom] = novo.tom
            p[K.eqLigado] = novo.eqLigado
            p[K.eqBandas] = novo.eqBandas
            p[K.eqPredefinicao] = novo.eqPredefinicao
            p[K.eqGrave] = novo.eqGrave
            p[K.historicoPausado] = novo.historicoPausado
            p[K.timerSuave] = novo.timerSuave
            p[K.bibliotecaGrade] = novo.bibliotecaGrade
            p[K.playlistNoYt] = novo.playlistNoYt
            p[K.baixarSoWifi] = novo.baixarSoWifi
            p[K.canvas] = novo.canvas
            p[K.baixarCurtidas] = novo.baixarCurtidas
            p[K.esconderExplicitas] = novo.esconderExplicitas
            p[K.crossfade] = novo.crossfade
            p[K.crossfadeSegundos] = novo.crossfadeSegundos.coerceIn(2, 12)
            p[K.modoFila] = novo.modoFila.name
            p[K.tetoViews] = novo.tetoViews
            p[K.corPropria] = novo.corPropria
            p[K.botoesPlayer] = novo.botoesPlayer.name
            p[K.linhaProgresso] = novo.linhaProgresso.name
            p[K.capasManoel] = novo.capasManoel
            p[K.idioma] = novo.idioma.name
            p[K.fonteLetra] = novo.fonteLetra.name
            p[K.origemRomaji] = novo.origemRomaji.name
        }
    }

    /** Todos os ajustes com o tipo de cada um, para o backup. */
    suspend fun exportar(): JSONObject {
        val o = JSONObject()
        contexto.loja.data.first().asMap().forEach { (k, v) ->
            val t = when (v) { is Boolean -> "b"; is Int -> "i"; is Float -> "f"; is String -> "s"; else -> null } ?: return@forEach
            o.put(k.name, JSONObject().put("t", t).put("v", v))
        }
        return o
    }

    suspend fun importar(o: JSONObject) {
        contexto.loja.edit { p ->
            o.keys().forEach { k ->
                val x = o.optJSONObject(k) ?: return@forEach
                runCatching {
                    when (x.getString("t")) {
                        "b" -> p[booleanPreferencesKey(k)] = x.getBoolean("v")
                        "i" -> p[intPreferencesKey(k)] = x.getInt("v")
                        "f" -> p[floatPreferencesKey(k)] = x.getDouble("v").toFloat()
                        "s" -> p[stringPreferencesKey(k)] = x.getString("v")
                    }
                }
            }
        }
    }
}
