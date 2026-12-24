package com.isaacconst.kiri.descobrir

import com.isaacconst.kiri.idioma.txt
import com.isaacconst.kiri.idioma.tr
import com.isaacconst.kiri.dados.Armazem
import com.isaacconst.kiri.dados.ArtistaRef
import com.isaacconst.kiri.dados.ItemYt
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.dados.PaginaArtista
import com.isaacconst.kiri.dados.TipoItem
import com.isaacconst.kiri.letras.Lrc
import com.isaacconst.kiri.yt.Contagens
import com.isaacconst.kiri.yt.Yt
import com.metrolist.innertubex.pages.SearchFilter
import kotlin.math.pow
import kotlin.random.Random
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Jeitos de achar música nova a partir do que a pessoa ouve e curte. */
enum class ModoDescobrir(private val pt: String, private val ptDescricao: String) {
    Surpreenda(txt("Surpreenda-me"), txt("Uma mistura do seu gosto com coisas que você ainda não ouviu.")),
    Parecidas(txt("Parecidas com o que você ouve"), txt("Músicas novas no estilo das que você mais toca.")),
    ArtistasNovos(txt("Artistas novos para você"), txt("Artistas parecidos com os seus favoritos que você ainda não ouviu.")),
    PoucoConhecidos(txt("Menos conhecidos"), txt("Artistas pequenos no estilo dos seus favoritos.")),
    Redescobrir(txt("Redescobrir"), txt("Músicas que você curtiu e faz tempo que não toca."));

    val titulo: String get() = tr(pt)
    val descricao: String get() = tr(ptDescricao)
}

/** Ajustes da descoberta: views máximas por música nos menos conhecidos e em quem se basear (vazio: os favoritos). */
data class FiltroDescoberta(val teto: Long = Descobrir.TETO_VIEWS, val baseadoEm: Set<String> = emptySet())

/** O que o app monta: as músicas, de quem são e, quando não deu, o motivo. */
class Mix(val musicas: List<Musica>, val artistas: List<String> = emptyList(), val aviso: String? = null) {
    val resumo: String get() = if (artistas.isEmpty()) "" else artistas.take(6).joinToString(", ").let { if (artistas.size > 6) tr("Com {0} e outros", it) else tr("Com {0}", it) }
}

/**
 * O gosto da pessoa, tirado do histórico e das curtidas: quais artistas e músicas mais pesam (as
 * ouvidas há pouco valem mais que as antigas) e o que ela já conhece, para só sugerir o que é novo.
 */
class Gosto(val historico: List<Armazem.Audicao>, val curtidas: List<Musica>, val agora: Long = System.currentTimeMillis()) {
    /** Meia-vida de 90 dias: uma audição de três meses atrás pesa metade de uma de hoje. */
    private fun peso(em: Long) = 0.5.pow((agora - em).coerceAtLeast(0) / DIA_MS / 90.0)

    val conhecidos: Set<String> = (historico.map { it.musica } + curtidas).flatMap { m -> m.artistasParaAbrir.map { it.nome.lowercase() } }.toSet()
    val ouvidas: Set<String> = historico.map { it.musica.id }.toSet()

    /** Dá para sugerir (já tem pelo menos algumas músicas para entender o gosto)? */
    val suficiente: Boolean get() = historico.size + curtidas.size >= MINIMO

    private val pontos: Map<String, Double> by lazy {
        val p = HashMap<String, Double>()
        historico.forEach { a -> nome(a.musica)?.let { p.merge(it, peso(a.em), Double::plus) } }
        curtidas.forEach { m -> nome(m)?.let { p.merge(it, 2.0, Double::plus) } }
        p
    }

    /** Os artistas que mais pesam, do maior para o menor. */
    fun favoritos(n: Int): List<String> = pontos.entries.sortedByDescending { it.value }.take(n).map { it.key }

    /** Os mesmos favoritos, escritos como o artista se escreve. */
    fun nomesFavoritos(n: Int): List<String> {
        val escritos = HashMap<String, String>()
        (historico.map { it.musica } + curtidas).forEach { m ->
            val original = m.artistas.firstOrNull()?.nome ?: Lrc.primeiroArtista(m.artista)
            escritos.putIfAbsent(original.lowercase(), original)
        }
        return favoritos(n).map { escritos[it] ?: it }
    }

    /** As músicas mais ouvidas (uma por artista, para o gosto não ficar num só). */
    fun maisOuvidas(n: Int): List<Musica> {
        val p = HashMap<String, Double>()
        val porId = HashMap<String, Musica>()
        historico.forEach { a -> p.merge(a.musica.id, peso(a.em), Double::plus); porId[a.musica.id] = a.musica }
        return p.entries.sortedByDescending { it.value }.map { porId.getValue(it.key) }.filter { it.videoId != null }.distinctBy { nome(it) }.take(n)
    }

    /** O id da página do artista, quando alguma música ouvida o guardou. */
    fun refDe(nomeArtista: String): ArtistaRef? =
        (historico.map { it.musica } + curtidas).flatMap { it.artistas }.firstOrNull { it.id != null && it.nome.equals(nomeArtista, ignoreCase = true) }

    /** Músicas curtidas (ou ouvidas) que não tocam há mais de [dias]. */
    fun esquecidas(dias: Int): List<Musica> {
        val ultima = HashMap<String, Long>()
        historico.forEach { a -> ultima.merge(a.musica.id, a.em, ::maxOf) }
        val limite = agora - dias * DIA_MS
        val curtidasEsquecidas = curtidas.filter { (ultima[it.id] ?: 0L) < limite }
        if (curtidasEsquecidas.size >= 5) return curtidasEsquecidas
        val antigas = historico.map { it.musica }.distinctBy { it.id }.filter { (ultima[it.id] ?: 0L) < limite }
        return (curtidasEsquecidas + antigas).distinctBy { it.id }
    }

    companion object {
        const val MINIMO = 5
        private const val DIA_MS = 86_400_000.0
        fun nome(m: Musica): String? = (m.artistas.firstOrNull()?.nome ?: Lrc.primeiroArtista(m.artista)).takeIf { it.isNotBlank() }?.lowercase()
    }
}

object Descobrir {
    private val SEM_GOSTO get() = tr("Ainda não conheço o seu gosto. Ouça algumas músicas ou curta as que você gosta e volte aqui.")

    /** "7,5 mi", "195 mil", "1.2M", "523": quantas pessoas, ou null se o texto não diz. */
    fun audiencia(texto: String?): Long? {
        val t = texto?.lowercase()?.replace('\u00a0', ' ')?.trim().orEmpty()
        val m = Regex("""(\d+(?:[.,]\d+)?)\s*(bilh[õo]es|bilh[ãa]o|bi|b|milh[õo]es|milh[ãa]o|mi|m|mil|k)?\b""").find(t) ?: return null
        val n = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val fator = when (m.groupValues[2]) {
            "mil", "k" -> 1e3
            "mi", "m", "milhão", "milhao", "milhões", "milhoes" -> 1e6
            "bi", "b", "bilhão", "bilhao", "bilhões", "bilhoes" -> 1e9
            else -> 1.0
        }
        return (n * fator).toLong()
    }

    /** Pega uma de cada lista por vez (A1 B1 C1 A2 B2...), para nenhuma fonte dominar o começo. */
    fun <T> intercalar(listas: List<List<T>>): List<T> {
        val saida = ArrayList<T>()
        var i = 0
        while (listas.any { i < it.size }) { listas.forEach { l -> l.getOrNull(i)?.let(saida::add) }; i++ }
        return saida
    }

    /** [parcial] recebe a lista enquanto ela cresce, para já dar para ouvir sem esperar o fim. */
    suspend fun gerar(modo: ModoDescobrir, gosto: Gosto, filtro: FiltroDescoberta = FiltroDescoberta(), random: Random = Random.Default, parcial: (Mix) -> Unit = {}): Mix {
        if (modo == ModoDescobrir.Redescobrir) {
            val m = gosto.esquecidas(45).shuffled(random).take(30)
            return if (m.isEmpty()) Mix(emptyList(), aviso = tr("Você tem ouvido tudo o que curte. Volte quando passar mais tempo.")) else Mix(m)
        }
        if (!gosto.suficiente) return Mix(emptyList(), aviso = SEM_GOSTO)
        return when (modo) {
            ModoDescobrir.Parecidas -> parecidas(gosto, 30, random)
            ModoDescobrir.ArtistasNovos -> artistasNovos(gosto, 6, 4, pequenos = false, filtro, random)
            ModoDescobrir.PoucoConhecidos -> artistasNovos(gosto, 6, 4, pequenos = true, filtro, random, parcial)
            else -> coroutineScope {
                val a = async { parecidas(gosto, 12, random) }
                val b = async { artistasNovos(gosto, 3, 4, pequenos = false, FiltroDescoberta(), random) }
                val (x, y) = a.await() to b.await()
                Mix(intercalar(listOf(x.musicas, y.musicas)), y.artistas)
            }
        }
    }

    /** Rádio de três músicas que a pessoa muito ouve, sem o que ela já ouviu. */
    private suspend fun parecidas(gosto: Gosto, quantas: Int, random: Random): Mix = coroutineScope {
        val sementes = gosto.maisOuvidas(10).shuffled(random).take(3)
        val radios = sementes.map { s -> async { runCatching { Yt.radio(s.videoId!!) }.getOrDefault(emptyList()) } }.awaitAll()
        val vistas = HashSet<String>(gosto.ouvidas)
        val novas = radios.map { r -> r.filter { it.tocavel && vistas.add(it.id) }.shuffled(random) }
        val musicas = intercalar(novas).take(quantas)
        Mix(musicas, musicas.mapNotNull { Gosto.nome(it) }.distinct().filter { it !in gosto.conhecidos }.take(6).map(::capitalizar))
    }

    private fun capitalizar(s: String) = s.split(' ').joinToString(" ") { p -> p.replaceFirstChar { it.uppercase() } }

    /** Basta uma das mais tocadas passar disto para o artista não ser "pouco conhecido". */
    const val TETO_VIEWS = 5_000_000L
    /**
     * Com limite menor que este, o artista continua contando como pequeno até aqui: quase ninguém tem todas as
     * mais tocadas abaixo de 100 mil, mas quem não passa de 1 milhão costuma ter faixas abaixo disso.
     */
    private const val PISO_ARTISTA = 1_000_000L
    /** Acima disto de público nem vale a pena olhar as views. */
    private const val TETO_PUBLICO = 500_000L

    private class Aberto(val id: String, val nome: String, val pagina: PaginaArtista, val publico: Long?)

    /**
     * As músicas até [teto] de um artista pequeno, ou null quando ele não é: uma mais tocada acima de [teto] (ou de
     * [PISO_ARTISTA], se for maior) já o deixa de fora. As sem número não entram, porque podem ser justamente o sucesso.
     */
    suspend fun poucoTocadas(musicas: List<Musica>, views: suspend (String) -> Long?, teto: Long = TETO_VIEWS): List<Musica>? {
        val dentro = ArrayList<Musica>()
        for (m in musicas) {
            val n = views(m.videoId ?: continue) ?: continue
            if (n > maxOf(teto, PISO_ARTISTA)) return null
            if (n <= teto) dentro.add(m)
        }
        return dentro
    }

    /**
     * As de um artista pequeno que cabem no limite. A lista com todas as músicas dele diz as views de cada uma num
     * pedido só; sem ela, valem as reproduções da página.
     */
    private suspend fun doArtistaPequeno(a: Aberto, teto: Long, quantas: Int): List<Musica> {
        // Há páginas com nome genérico que juntam envios de outras pessoas: só vale o que é do próprio artista.
        fun dele(m: Musica) = m.artistas.any { it.id == a.id }
        val lista = secaoDeMusicas(a.pagina)?.maisId
        val numeros = lista?.let { Contagens.viewsDaLista(it) }.orEmpty().ifEmpty { Contagens.reproducoesDaPagina(a.id) }
        val dentro = poucoTocadas(musicasDe(a.pagina).filter(::dele), numeros::get, teto)?.toMutableList() ?: return emptyList()
        if (dentro.size >= quantas || lista == null) return dentro
        // Faltando, vale o resto das músicas dele.
        val todas = runCatching { Yt.musicasDaPlaylist(lista.removePrefix("VL"), 100) }.getOrDefault(emptyList())
        dentro += todas.filter { m -> m.tocavel && dele(m) && numeros[m.videoId]?.let { it <= teto } == true && dentro.none { it.videoId == m.videoId } }
            .distinctBy { it.videoId }.take(quantas - dentro.size)
        return dentro
    }

    /** Quem está em "os fãs também podem gostar de..." dessas páginas, fora os conhecidos e os já vistos. */
    private fun parecidos(paginas: List<PaginaArtista>, gosto: Gosto, vistos: MutableSet<String>, random: Random): List<ItemYt> =
        paginas.flatMap { p -> p.secoes.filter { s -> s.itens.isNotEmpty() && s.itens.all { it.tipo == TipoItem.Artista } }.flatMap { it.itens } }
            .filter { it.titulo.lowercase() !in gosto.conhecidos && vistos.add(it.id) }.shuffled(random).take(16)

    private suspend fun abrir(candidatos: List<ItemYt>): List<Aberto> = coroutineScope {
        candidatos.map { c -> async { runCatching { Yt.artista(c.id) }.getOrNull()?.let { Aberto(c.id, c.titulo, it, audiencia(it.detalhe ?: c.subtitulo)) } } }.awaitAll().filterNotNull()
    }

    /**
     * Parte de alguns favoritos, lê os parecidos na página de cada um e fica com os artistas que a pessoa não
     * conhece. Em [pequenos], só quem não tem música acima do teto do [filtro]; faltando gente, olha também os
     * parecidos dos menores. Devolve as músicas mais tocadas de cada um, intercaladas.
     */
    private suspend fun artistasNovos(gosto: Gosto, artistas: Int, porArtista: Int, pequenos: Boolean, filtro: FiltroDescoberta, random: Random, parcial: (Mix) -> Unit = {}): Mix = coroutineScope {
        val favoritos = filtro.baseadoEm.map { it.lowercase() }.ifEmpty { gosto.favoritos(8) }.shuffled(random).take(4)
        val paginas = favoritos.map { nome -> async { idDoArtista(gosto, nome)?.let { runCatching { Yt.artista(it) }.getOrNull() } } }.awaitAll()
        val vistos = HashSet<String>()
        val candidatos = parecidos(paginas.filterNotNull(), gosto, vistos, random)
        if (candidatos.isEmpty()) return@coroutineScope Mix(emptyList(), aviso = tr("Não achei artistas novos agora. Tente de novo ou mude os filtros."))
        val abertos = abrir(candidatos)
        val achados = ArrayList<Pair<String, List<Musica>>>()
        fun guardar(nome: String, musicas: List<Musica>?) {
            val novas = musicas.orEmpty().filter { it.id !in gosto.ouvidas }.take(porArtista)
            if (novas.isEmpty() || achados.size >= artistas) return
            achados.add(nome to novas)
            // Entra no fim, sem mexer no que já está na tela.
            if (pequenos) parcial(Mix(achados.flatMap { it.second }, achados.map { it.first }))
        }
        if (!pequenos) abertos.forEach { guardar(it.nome, musicasDe(it.pagina)) }
        else {
            val publicoMaximo = maxOf(TETO_PUBLICO, filtro.teto / 10)
            suspend fun peneirar(lista: List<Aberto>) {
                // Os menores primeiro, em levas, para parar assim que houver gente bastante.
                for (grupo in lista.filter { (it.publico ?: 0L) <= publicoMaximo }.sortedBy { it.publico }.chunked(artistas)) {
                    if (achados.size >= artistas) return
                    coroutineScope { grupo.forEach { a -> launch { guardar(a.nome, doArtistaPequeno(a, filtro.teto, porArtista)) } } }
                }
            }
            peneirar(abertos)
            if (achados.size < artistas) {
                val menores = abertos.sortedBy { it.publico ?: Long.MAX_VALUE }.take(6).map { it.pagina }
                peneirar(abrir(parecidos(menores, gosto, vistos, random)))
            }
        }
        if (achados.isEmpty()) return@coroutineScope Mix(emptyList(), aviso = if (pequenos) tr("Não achei artistas pequenos agora. Tente de novo ou aumente o limite.") else tr("Não achei artistas novos agora."))
        Mix(if (pequenos) achados.flatMap { it.second } else intercalar(achados.map { it.second }), achados.map { it.first })
    }

    private fun secaoDeMusicas(p: PaginaArtista) = p.secoes.firstOrNull { s -> s.itens.any { it.tipo == TipoItem.Musica && it.musica?.tocavel == true } }

    private fun musicasDe(p: PaginaArtista): List<Musica> = secaoDeMusicas(p)?.itens?.mapNotNull { it.musica }?.filter { it.tocavel }.orEmpty()

    private suspend fun idDoArtista(gosto: Gosto, nome: String): String? {
        gosto.refDe(nome)?.id?.let { return it }
        val l = runCatching { Yt.buscarItens(nome, SearchFilter.ARTISTS) }.getOrDefault(emptyList())
        return (l.firstOrNull { it.titulo.equals(nome, ignoreCase = true) } ?: l.firstOrNull())?.id
    }
}
