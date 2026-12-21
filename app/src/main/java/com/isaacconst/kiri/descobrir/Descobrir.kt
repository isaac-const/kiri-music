package com.isaacconst.kiri.descobrir

import com.isaacconst.kiri.dados.Armazem
import com.isaacconst.kiri.dados.ArtistaRef
import com.isaacconst.kiri.dados.ItemYt
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.dados.PaginaArtista
import com.isaacconst.kiri.dados.TipoItem
import com.isaacconst.kiri.letras.Lrc
import com.isaacconst.kiri.yt.Yt
import com.metrolist.innertubex.pages.SearchFilter
import kotlin.math.pow
import kotlin.random.Random
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** Jeitos de achar música nova a partir do que a pessoa ouve e curte. */
enum class ModoDescobrir(val titulo: String, val descricao: String) {
    Surpreenda("Surpreenda-me", "Uma mistura do seu gosto com coisas que você ainda não ouviu."),
    Parecidas("Parecidas com o que você ouve", "Músicas novas no estilo das que você mais toca."),
    ArtistasNovos("Artistas novos para você", "Artistas parecidos com os seus favoritos que você ainda não ouviu."),
    PoucoConhecidos("Menos conhecidos", "Artistas pequenos no estilo dos seus favoritos."),
    Redescobrir("Redescobrir", "Músicas que você curtiu e faz tempo que não toca."),
}

/** O que o app monta: as músicas, de quem são e, quando não deu, o motivo. */
class Mix(val musicas: List<Musica>, val artistas: List<String> = emptyList(), val aviso: String? = null) {
    val resumo: String get() = if (artistas.isEmpty()) "" else "Com " + artistas.take(6).joinToString(", ") + if (artistas.size > 6) " e outros" else ""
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
    private val SEM_GOSTO = "Ainda não conheço o seu gosto. Ouça algumas músicas ou curta as que você gosta e volte aqui."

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

    suspend fun gerar(modo: ModoDescobrir, gosto: Gosto, random: Random = Random.Default): Mix {
        if (modo == ModoDescobrir.Redescobrir) {
            val m = gosto.esquecidas(45).shuffled(random).take(30)
            return if (m.isEmpty()) Mix(emptyList(), aviso = "Você tem ouvido tudo o que curte. Volte quando passar mais tempo.") else Mix(m)
        }
        if (!gosto.suficiente) return Mix(emptyList(), aviso = SEM_GOSTO)
        return when (modo) {
            ModoDescobrir.Parecidas -> parecidas(gosto, 30, random)
            ModoDescobrir.ArtistasNovos -> artistasNovos(gosto, 6, 4, pequenos = false, random)
            ModoDescobrir.PoucoConhecidos -> artistasNovos(gosto, 6, 4, pequenos = true, random)
            else -> coroutineScope {
                val a = async { parecidas(gosto, 12, random) }
                val b = async { artistasNovos(gosto, 3, 4, pequenos = false, random) }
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

    /**
     * Parte de alguns favoritos, lê "os fãs também podem gostar de..." da página de cada um e fica com os
     * artistas que a pessoa não conhece. Em [pequenos], só os de pouco público (até 1 milhão, ou 5 milhões
     * se faltar). Devolve as músicas mais tocadas de cada um, intercaladas.
     */
    private suspend fun artistasNovos(gosto: Gosto, artistas: Int, porArtista: Int, pequenos: Boolean, random: Random): Mix = coroutineScope {
        val favoritos = gosto.favoritos(8).shuffled(random).take(4)
        val paginas = favoritos.map { nome -> async { idDoArtista(gosto, nome)?.let { runCatching { Yt.artista(it) }.getOrNull() } } }.awaitAll()
        val candidatos = paginas.filterNotNull().flatMap { p -> p.secoes.filter { s -> s.itens.isNotEmpty() && s.itens.all { it.tipo == TipoItem.Artista } }.flatMap { it.itens } }
            .distinctBy { it.id }.filter { it.titulo.lowercase() !in gosto.conhecidos }.shuffled(random).take(16)
        if (candidatos.isEmpty()) return@coroutineScope Mix(emptyList(), aviso = "Não achei artistas novos agora. Tente de novo daqui a pouco.")
        val detalhes = candidatos.map { c -> async { c to runCatching { Yt.artista(c.id) }.getOrNull() } }.awaitAll().filter { it.second != null }
            .map { (c, p) -> Triple(c, p!!, audiencia(p.detalhe ?: c.subtitulo)) }
        val escolhidos = if (!pequenos) detalhes else {
            val ate1 = detalhes.filter { (_, _, a) -> a != null && a <= 1_000_000 }
            if (ate1.size >= 3) ate1 else detalhes.filter { (_, _, a) -> a != null && a <= 5_000_000 }
        }.take(artistas)
        if (escolhidos.isEmpty()) return@coroutineScope Mix(emptyList(), aviso = if (pequenos) "Não achei artistas pequenos agora. Tente de novo ou use Artistas novos." else "Não achei artistas novos agora.")
        val musicas = escolhidos.map { (_, p, _) -> musicasDe(p).filter { it.id !in gosto.ouvidas }.take(porArtista) }
        Mix(intercalar(musicas), escolhidos.map { (c, _, _) -> c.titulo })
    }

    private fun musicasDe(p: PaginaArtista): List<Musica> =
        p.secoes.firstOrNull { s -> s.itens.any { it.tipo == TipoItem.Musica && it.musica?.tocavel == true } }?.itens?.mapNotNull { it.musica }?.filter { it.tocavel }.orEmpty()

    private suspend fun idDoArtista(gosto: Gosto, nome: String): String? {
        gosto.refDe(nome)?.id?.let { return it }
        val l = runCatching { Yt.buscarItens(nome, SearchFilter.ARTISTS) }.getOrDefault(emptyList())
        return (l.firstOrNull { it.titulo.equals(nome, ignoreCase = true) } ?: l.firstOrNull())?.id
    }
}
