package com.isaacconst.kiri

import com.isaacconst.kiri.idioma.txt
import com.isaacconst.kiri.idioma.tr
import com.isaacconst.kiri.idioma.Textos
import kotlinx.coroutines.CompletableDeferred
import android.app.Application
import android.content.ComponentName
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import android.net.Uri
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.isaacconst.kiri.dados.Ajustes
import com.isaacconst.kiri.descobrir.Descobrir
import com.isaacconst.kiri.descobrir.FiltroDescoberta
import com.isaacconst.kiri.descobrir.Gosto
import com.isaacconst.kiri.descobrir.ModoDescobrir
import com.isaacconst.kiri.dados.ArtistaRef
import com.isaacconst.kiri.dados.ModoFila
import com.isaacconst.kiri.dados.Retro
import com.isaacconst.kiri.dados.SecaoYt
import com.isaacconst.kiri.dados.GrupoClimas
import com.isaacconst.kiri.dados.Clima
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.dados.Playlist
import com.isaacconst.kiri.dados.PlaylistApp
import com.isaacconst.kiri.dados.Armazem
import com.isaacconst.kiri.dados.Aparelho
import com.isaacconst.kiri.letras.CacheLetras
import com.isaacconst.kiri.letras.Romaji
import com.isaacconst.kiri.letras.Lrc
import kotlinx.coroutines.flow.first
import com.isaacconst.kiri.atualizacao.Atualizador
import com.isaacconst.kiri.atualizacao.VersaoNova
import com.isaacconst.kiri.dados.Origem
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import com.isaacconst.kiri.jukebox.EstadoJukebox
import com.isaacconst.kiri.jukebox.Jukebox
import com.isaacconst.kiri.jukebox.Preparo
import com.isaacconst.kiri.zoeira.EstadoZoeira
import com.isaacconst.kiri.zoeira.Zoeira
import com.isaacconst.kiri.tocador.Baixador
import com.isaacconst.kiri.tocador.CacheAudio
import com.isaacconst.kiri.tocador.Ponte
import com.isaacconst.kiri.tocador.paraItem
import com.isaacconst.kiri.tocador.Timer
import com.isaacconst.kiri.dados.ChipYt
import com.isaacconst.kiri.dados.ItemYt
import com.isaacconst.kiri.dados.PaginaArtista
import com.isaacconst.kiri.dados.PaginaInicio
import com.metrolist.innertubex.pages.SearchFilter
import com.metrolist.innertubex.pages.PageContinuation
import kotlinx.coroutines.coroutineScope
import com.isaacconst.kiri.dados.RepositorioAjustes
import com.isaacconst.kiri.tocador.EstadoClipe
import com.isaacconst.kiri.tocador.Extrator
import com.isaacconst.kiri.tocador.ReprodutorClipe
import com.isaacconst.kiri.tocador.FonteYt
import com.isaacconst.kiri.tocador.ServicoTocador
import com.isaacconst.kiri.dados.FonteLetra
import com.isaacconst.kiri.dados.LinhaLetra
import com.isaacconst.kiri.dados.OrigemRomaji
import com.isaacconst.kiri.letras.Letreiro
import com.isaacconst.kiri.letras.Tradutor
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.channels.awaitClose
import com.isaacconst.kiri.yt.Clipes
import com.isaacconst.kiri.yt.Estatisticas
import com.isaacconst.kiri.yt.Yt
import com.isaacconst.kiri.ui.Paleta
import com.materialkolor.ktx.themeColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

enum class Repetir { Nao, Tudo, Uma }

data class EstadoTocador(
    val fila: List<Musica> = emptyList(),
    val indice: Int = 0,
    val origem: String = "",
    val tocando: Boolean = false,
    val carregando: Boolean = false,
    val posicaoMs: Long = 0,
    val aleatorio: Boolean = false,
    val repetir: Repetir = Repetir.Nao,
    val atrasoLetraMs: Long = 0,
    val timerFimMs: Long? = null,
    val timerFimDaMusica: Boolean = false,
    /** Ids das músicas que o próprio app pôs na fila (rádio e modos); o modo da fila troca só estas. */
    val automaticas: Set<String> = emptySet(),
    /** O app está buscando músicas para completar a fila. */
    val carregandoFila: Boolean = false,
) {
    val atual: Musica? get() = fila.getOrNull(indice)
    val progresso: Float get() = atual?.let { if (it.duracaoMs <= 0) 0f else (posicaoMs.toFloat() / it.duracaoMs).coerceIn(0f, 1f) } ?: 0f
}

/** Biblioteca do YouTube Music da conta conectada. */
data class BibliotecaYt(
    val curtidas: List<Musica> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val albuns: List<ItemYt> = emptyList(),
    val artistas: List<ItemYt> = emptyList(),
    val carregando: Boolean = false,
    val erro: String? = null,
)

data class EstadoInicio(val pagina: PaginaInicio? = null, val carregando: Boolean = false, val chip: String? = null, val erro: Boolean = false)

data class EstadoArtista(val id: String, val nome: String, val pagina: PaginaArtista? = null, val carregando: Boolean = true, val erro: String? = null, val preparando: Boolean = false)

data class PlaylistAberta(
    val id: String,
    val nome: String,
    val capaUrl: String?,
    val subtitulo: String = "",
    val ehAlbum: Boolean = false,
    val ehPodcast: Boolean = false,
    val musicas: List<Musica> = emptyList(),
    val carregando: Boolean = true,
    val erro: String? = null,
)

data class InfoLetra(
    val buscando: Boolean = false,
    val fontes: List<FonteLetra> = emptyList(),
    val fonte: FonteLetra? = null,
    val traduzindo: Boolean = false,
)

data class EstadoCategoria(val clima: Clima, val secoes: List<SecaoYt> = emptyList(), val carregando: Boolean = true, val erro: String? = null)

/** Filtros da busca, na ordem do YouTube Music. [filtro] é o que o servidor entende; "Tudo" não tem. */
enum class FiltroBusca(private val pt: String, val filtro: SearchFilter?) {
    Tudo(txt("Tudo"), null),
    Musicas(txt("Músicas"), SearchFilter.SONGS),
    Videos(txt("Vídeos"), SearchFilter.VIDEOS),
    Albuns(txt("Álbuns"), SearchFilter.ALBUMS),
    Artistas(txt("Artistas"), SearchFilter.ARTISTS),
    Destaque(txt("Playlists em destaque"), SearchFilter.FEATURED_PLAYLISTS),
    Comunidade(txt("Playlists da comunidade"), SearchFilter.COMMUNITY_PLAYLISTS),
    Podcasts(txt("Podcasts"), SearchFilter.PODCASTS),
    Episodios(txt("Episódios"), SearchFilter.EPISODES);

    val rotulo: String get() = tr(pt)
}

data class Busca(
    val termo: String = "",
    val filtro: FiltroBusca = FiltroBusca.Tudo,
    /** Cartão "Melhor resultado" e as músicas que vêm dentro dele. */
    val melhor: ItemYt? = null,
    val melhorMusicas: List<Musica> = emptyList(),
    /** Resultados de cada filtro; um filtro só é buscado quando a pessoa o escolhe (ou na aba Tudo). */
    val listas: Map<FiltroBusca, List<ItemYt>> = emptyMap(),
    val carregados: Set<FiltroBusca> = emptySet(),
    val sugestoes: List<String> = emptyList(),
    val buscando: Boolean = false,
    val carregandoMais: Boolean = false,
    val temMais: Boolean = false,
    val erro: String? = null,
) {
    fun itens(f: FiltroBusca = filtro): List<ItemYt> = listas[f].orEmpty()
    fun musicas(f: FiltroBusca = filtro): List<Musica> = itens(f).mapNotNull { it.musica }
    val vazio: Boolean get() = melhor == null && listas.values.all { it.isEmpty() }
}

/**
 * Estado do app. Músicas do YouTube Music tocam de verdade pelo [ServicoTocador] (Media3);
 * as músicas de exemplo, que não têm vídeo, continuam num relógio simulado.
 */
class KiriViewModel(app: Application) : AndroidViewModel(app) {
    val atualizacao = Atualizador.estado
    val avisarAtualizacao = Atualizador.avisar
    fun procurarAtualizacaoAoAbrir() { viewModelScope.launch { Atualizador.procurarAoAbrir(getApplication()) } }
    fun procurarAtualizacao() { viewModelScope.launch { Atualizador.procurar(getApplication(), manual = true) } }
    fun baixarAtualizacao(v: VersaoNova) { viewModelScope.launch { Atualizador.baixarEInstalar(getApplication(), v) } }
    fun cancelarInstalacao() = Atualizador.cancelarInstalacao()
    fun mudarAvisarAtualizacao(v: Boolean) = Atualizador.mudarAvisar(getApplication(), v)

    private val repo = RepositorioAjustes(app)
    val ajustes: StateFlow<Ajustes> = repo.ajustes.stateIn(viewModelScope, SharingStarted.Eagerly, Ajustes())

    private val _tocador = MutableStateFlow(EstadoTocador())
    val tocador = _tocador.asStateFlow()

    private val _curtidas = MutableStateFlow<Set<String>>(emptySet())
    val curtidas = _curtidas.asStateFlow()

    /** Cores tiradas de cada capa (chave: [Musica.chaveCapa]), calculada em segundo plano. */
    private val _sementes = MutableStateFlow<Map<String, Paleta>>(emptyMap())
    val sementes = _sementes.asStateFlow()

    val conta = Yt.conta
    private val _biblioteca = MutableStateFlow(BibliotecaYt())
    val biblioteca = _biblioteca.asStateFlow()
    private val _playlist = MutableStateFlow<PlaylistAberta?>(null)
    val playlist = _playlist.asStateFlow()
    private val _inicio = MutableStateFlow(EstadoInicio(carregando = true))
    val inicio = _inicio.asStateFlow()
    private val _artista = MutableStateFlow<EstadoArtista?>(null)
    val artista = _artista.asStateFlow()
    private val _busca = MutableStateFlow(Busca())
    val busca = _busca.asStateFlow()

    /** Mensagem curta de erro para mostrar uma vez (snackbar). */
    private val _aviso = MutableStateFlow<String?>(null)
    val aviso = _aviso.asStateFlow()
    fun avisoVisto() { _aviso.value = null }

    private var relogio: Job? = null
    private var acompanhamento: Job? = null
    private var buscaJob: Job? = null
    private var controle: MediaController? = null
    private val letrasPedidas = mutableSetOf<String>()
    private val achadasPorMusica = mutableMapOf<String, Map<FonteLetra, List<LinhaLetra>>>()
    private val _infoLetra = MutableStateFlow<Map<String, InfoLetra>>(emptyMap())
    val infoLetra = _infoLetra.asStateFlow()

    /** Visualizações, curtidas e ano das músicas que já tocaram nesta sessão (pela música, não pelo vídeo). */
    private val estatTentadas = HashMap<String, Long>()

    /** Completa quando o que está guardado no aparelho já foi lido (e a fila antiga, retomada). */
    private val pronto = CompletableDeferred<Unit>()

    private val real get() = _tocador.value.atual?.tocavel == true

    init {
        CacheLetras.iniciar(app)
        Estatisticas.iniciar(app)
        Atualizador.iniciar(app)
        viewModelScope.launch {
            Armazem.iniciar(app)
            // Lê o idioma dos ajustes antes de escolher o Início guardado.
            repo.ajustes.first()
            Armazem.inicioSalvo(Textos.atual)?.let { p -> _inicio.update { it.copy(pagina = p) } }
            Yt.esconderExplicitas = repo.ajustes.first().esconderExplicitas
            if (repo.ajustes.first().retomarFila) retomarFila()
            mostrarCurtidasDoAparelho()
            Yt.iniciar(app)
            carregarInicio()
            if (Yt.conta.value != null) carregarBiblioteca()
            pronto.complete(Unit)
        }
        // Ligar ou desligar "Esconder músicas explícitas" refaz o Início e a biblioteca já com a nova regra.
        viewModelScope.launch {
            var visto = Yt.esconderExplicitas
            ajustes.map { it.esconderExplicitas }.distinctUntilChanged().collect { v ->
                Yt.esconderExplicitas = v
                if (v != visto) { visto = v; carregarInicio(); if (Yt.conta.value != null) carregarBiblioteca() }
            }
        }
        conectarTocador()
        viewModelScope.launch(Dispatchers.Default) { delay(3_000L); runCatching<Unit> { Romaji.aquecer() } }
        // Coração da notificação e timer de dormir passam pelo serviço do tocador.
        viewModelScope.launch { Ponte.curtir.collect { id -> if (_tocador.value.atual?.id == id) curtir(id) } }
        viewModelScope.launch { _curtidas.collect { Ponte.curtidas.value = it } }
        // "Baixar as curtidas": refaz a passada quando a opção liga, a lista muda ou o Wi-Fi volta.
        viewModelScope.launch {
            combine(
                ajustes.map { it.baixarCurtidas }.distinctUntilChanged(), _biblioteca.map { it.curtidas }.distinctUntilChanged(), redeSemCobranca(),
            ) { ligado, lista, semCobranca -> if (ligado && semCobranca) lista else emptyList() }
                .conflate()
                .collect { baixarCurtidas(it) }
        }
        viewModelScope.launch {
            Ponte.timer.collect { t -> if (real || t != null) _tocador.update { it.copy(timerFimMs = t?.fimMs, timerFimDaMusica = t?.fimDaMusica == true) } }
        }
        // O que veio do YouTube Music no idioma antigo é pedido de novo.
        Textos.aoMudar { viewModelScope.launch { _climas.value = emptyList(); carregarClimas(); carregarInicio() } }
        viewModelScope.launch {
            // Romaji e tradução seguem os ajustes: ao mudar, refaz a letra da música atual.
            ajustes.map { Triple(it.origemRomaji, it.traducao, it.idioma) }.distinctUntilChanged().drop(1).collect { reaplicarLetra() }
        }
    }

    /** Volta a fila de onde parou, pausada, quando o tocador ainda está vazio. */
    private fun retomarFila() {
        if ((controle?.mediaItemCount ?: 0) > 0) return
        val f = Armazem.filaSalva() ?: return
        retomarEmMs = f.posicaoMs
        _tocador.update { it.copy(fila = f.musicas, indice = f.indice.coerceIn(0, f.musicas.size - 1), origem = f.origem, posicaoMs = f.posicaoMs, tocando = false, carregando = false, automaticas = f.automaticas.toSet()) }
        _tocador.value.atual?.let { calcularSemente(it); pedirLetra(it) }
    }

    private var retomarEmMs = 0L
    private var ultimaSalva = ""

    /** Guarda a fila e a posição (ao trocar de música, pausar e a cada 15 s tocando). */
    private fun salvarFila() {
        val e = _tocador.value
        if (!real || e.fila.isEmpty() || e.atual?.id?.startsWith(Jukebox.PREFIXO_ID) == true || e.atual?.id?.startsWith(Zoeira.PREFIXO_ID) == true) return
        viewModelScope.launch { Armazem.salvarFila(Armazem.FilaSalva(e.fila, e.indice, e.posicaoMs, e.origem, e.automaticas.toList())) }
    }

    /** Cores dos exemplos da tela Aparência. */
    fun sementesAparencia() =
        listOf(R.drawable.capa_c11, R.drawable.capa_c12, R.drawable.capa_c07, R.drawable.capa_c16).forEach { calcularSemente(Musica("", "", "", it, 0)) }

    fun salvarAjustes(muda: (Ajustes) -> Ajustes) = viewModelScope.launch { repo.salvar(muda(ajustes.value)) }

    /** Pelo menu do player: avisa, porque numa música sem clipe nada muda na tela. */
    fun ligarCanvas(sim: Boolean) {
        salvarAjustes { it.copy(canvas = sim) }
        _aviso.value = if (sim) tr("Canvas ligado, nas músicas com clipe") else tr("Canvas desligado")
    }

    // ---------- Cor da capa ----------

    fun calcularSemente(m: Musica) {
        val chave = m.chaveCapa
        if (_sementes.value.containsKey(chave) || (m.capaUrl == null && m.capa == 0)) return
        viewModelScope.launch {
            val cor = withContext(Dispatchers.Default) {
                runCatching {
                    val bmp = if (m.capaUrl != null) {
                        val ctx = getApplication<Application>()
                        val pedido = ImageRequest.Builder(ctx).data(m.capaUrl).size(128).allowHardware(false).build()
                        SingletonImageLoader.get(ctx).execute(pedido).image?.toBitmap()
                    } else {
                        BitmapFactory.decodeResource(getApplication<Application>().resources, m.capa, BitmapFactory.Options().apply { inSampleSize = 4 })
                    } ?: return@runCatching null
                    Paleta.deCores(bmp.asImageBitmap().themeColors(fallback = Color(0xFF3B3D4B)))
                }.getOrNull()
            }
            if (cor != null) _sementes.update { it + (chave to cor) }
        }
    }

    // ---------- Conta e biblioteca do YouTube Music ----------

    fun entrar(cookie: String, pronto: (Boolean) -> Unit) = viewModelScope.launch {
        val r = Yt.entrar(getApplication(), cookie)
        pronto(r.isSuccess)
        if (r.isSuccess) { carregarBiblioteca(); carregarInicio() } else _aviso.value = tr("Não deu para entrar. Tente de novo.")
    }

    /** As curtidas da conta mais as que só existem no aparelho. */
    private fun comAsDoAparelho(daConta: List<Musica>): List<Musica> {
        val ids = daConta.mapTo(HashSet()) { it.id }
        return daConta + Armazem.curtidas.value.filter { it.id !in ids }
    }

    private fun mostrarCurtidasDoAparelho() {
        _curtidas.update { it + Armazem.curtidas.value.map { m -> m.id } }
        _biblioteca.update { it.copy(curtidas = comAsDoAparelho(it.curtidas)) }
    }

    fun sair() = viewModelScope.launch {
        Yt.sair(getApplication())
        Armazem.apagarInicio()
        _inicio.value = EstadoInicio(carregando = true)
        _biblioteca.value = BibliotecaYt(curtidas = comAsDoAparelho(emptyList()))
        _curtidas.value = Armazem.curtidas.value.mapTo(HashSet()) { it.id }
        carregarInicio()
    }

    fun carregarBiblioteca() = viewModelScope.launch {
        _biblioteca.update { it.copy(carregando = true, erro = null) }
        runCatching {
            coroutineScope {
                val c = async { Yt.curtidas() }
                val p = async { Yt.playlists() }
                val al = async { runCatching { Yt.albunsSalvos() }.getOrDefault(emptyList()) }
                val ar = async { runCatching { Yt.artistasSalvos() }.getOrDefault(emptyList()) }
                BibliotecaYt(c.await(), p.await(), al.await(), ar.await())
            }
        }.onSuccess { b ->
            _biblioteca.value = b.copy(curtidas = comAsDoAparelho(b.curtidas))
            // As curtidas da conta viram o coração do player.
            _curtidas.update { it + b.curtidas.map { m -> m.id } }
            b.curtidas.take(4).forEach(::calcularSemente)
        }.onFailure {
            _biblioteca.update { b -> b.copy(carregando = false, erro = tr("Não deu para carregar sua biblioteca. Confira a internet.")) }
        }
    }

    fun abrirPlaylist(p: Playlist) {
        val id = p.id ?: return
        if (id == "LM") {
            _playlist.value = PlaylistAberta(id, p.nome, p.capaUrl, musicas = _biblioteca.value.curtidas, carregando = false)
            return
        }
        _playlist.value = PlaylistAberta(id, p.nome, p.capaUrl, p.detalhe)
        viewModelScope.launch {
            runCatching { Yt.musicasDaPlaylist(id) }
                .onSuccess { m -> _playlist.update { it?.takeIf { a -> a.id == id }?.copy(musicas = m, carregando = false) ?: it } }
                .onFailure { _playlist.update { it?.takeIf { a -> a.id == id }?.copy(carregando = false, erro = tr("Não deu para abrir a playlist.")) ?: it } }
        }
    }

    val buscasRecentes = Armazem.buscas
    val recentes = Armazem.recentes
    fun esquecerBusca(q: String) = viewModelScope.launch { Armazem.esquecerBusca(q) }

    private var sugestaoJob: Job? = null
    private var maisJob: Job? = null
    private val continuacoes = mutableMapOf<FiltroBusca, PageContinuation?>()

    fun buscarOnline(termo: String) {
        _busca.update { it.copy(termo = termo) }
        buscaJob?.cancel(); sugestaoJob?.cancel(); maisJob?.cancel()
        if (termo.isBlank()) {
            _busca.value = Busca(filtro = _busca.value.filtro)
            return
        }
        sugestaoJob = viewModelScope.launch {
            delay(200)
            val s = runCatching { Yt.sugestoes(termo) }.getOrDefault(emptyList())
            _busca.update { if (it.termo == termo) it.copy(sugestoes = s.filter { x -> !x.equals(termo.trim(), true) }) else it }
        }
        buscaJob = viewModelScope.launch {
            delay(400) // espera parar de digitar
            _busca.update { it.copy(buscando = true, erro = null, melhor = null, melhorMusicas = emptyList(), listas = emptyMap(), carregados = emptySet(), temMais = false) }
            continuacoes.clear()
            runCatching {
                coroutineScope {
                    // A aba Tudo junta o melhor resultado e as primeiras páginas de cada tipo, como o YouTube Music.
                    val topo = async { runCatching { Yt.melhorResultado(termo) }.getOrNull() }
                    val tipos = FiltroBusca.entries.filter { it.filtro != null && it !in setOf(FiltroBusca.Podcasts, FiltroBusca.Episodios) }
                    val paginas = tipos.map { t -> t to async { runCatching { Yt.buscarPagina(termo, t.filtro!!) }.getOrNull() } }
                    val achadas = paginas.map { (t, d) -> t to d.await() }
                    if (achadas.all { it.second == null }) error(tr("sem conexão"))
                    topo.await() to achadas
                }
            }
                .onSuccess { (topo, achadas) ->
                    achadas.forEach { (t, r) -> continuacoes[t] = r?.second }
                    val listas = achadas.associate { (t, r) -> t to r?.first.orEmpty() }
                    _busca.update {
                        it.copy(
                            melhor = topo?.first, melhorMusicas = topo?.second.orEmpty(), listas = listas,
                            carregados = achadas.filter { (_, r) -> r != null }.map { (t, _) -> t }.toSet() + FiltroBusca.Tudo,
                            buscando = false, temMais = continuacoes[it.filtro] != null,
                        )
                    }
                    if (topo != null || listas.values.any { l -> l.isNotEmpty() }) Armazem.registrarBusca(termo)
                    // Se a pessoa já escolheu um filtro que a aba Tudo não busca (podcasts), busca agora.
                    _busca.value.filtro.takeIf { f -> f !in _busca.value.carregados }?.let { f -> filtrarBusca(f) }
                }
                .onFailure { e -> if (e !is kotlinx.coroutines.CancellationException) _busca.update { it.copy(buscando = false, erro = tr("Sem conexão com o YouTube Music.")) } }
        }
    }

    private val _climas = MutableStateFlow<List<GrupoClimas>>(emptyList())
    val climas = _climas.asStateFlow()
    private val _categoria = MutableStateFlow<EstadoCategoria?>(null)
    val categoria = _categoria.asStateFlow()

    fun carregarClimas() {
        if (_climas.value.isNotEmpty()) return
        viewModelScope.launch { runCatching { Yt.climas() }.onSuccess { _climas.value = it } }
    }

    fun abrirCategoria(c: Clima) {
        _categoria.value = EstadoCategoria(c)
        viewModelScope.launch {
            runCatching { Yt.categoria(c) }
                .onSuccess { r -> _categoria.update { it?.takeIf { a -> a.clima.id == c.id && a.clima.params == c.params }?.copy(secoes = r, carregando = false) ?: it } }
                .onFailure { _categoria.update { it?.copy(carregando = false, erro = tr("Não deu para abrir.")) } }
        }
    }

    fun filtrarBusca(f: FiltroBusca) {
        maisJob?.cancel()
        _busca.update { it.copy(filtro = f, carregandoMais = false, temMais = continuacoes[f] != null) }
        val b = _busca.value
        // Filtros que ainda não foram buscados (podcasts, episódios) carregam ao serem escolhidos.
        val filtro = f.filtro
        if (filtro == null || f in b.carregados || b.termo.isBlank() || b.buscando) return
        val termo = b.termo
        maisJob = viewModelScope.launch {
            _busca.update { it.copy(carregandoMais = true) }
            val r = runCatching { Yt.buscarPagina(termo, filtro) }.getOrNull()
            if (_busca.value.termo != termo) return@launch
            continuacoes[f] = r?.second
            _busca.update {
                it.copy(
                    listas = it.listas + (f to r?.first.orEmpty()), carregados = if (r != null) it.carregados + f else it.carregados,
                    carregandoMais = false, temMais = it.filtro == f && r?.second != null,
                    erro = if (r == null && it.filtro == f) tr("Sem conexão com o YouTube Music.") else it.erro,
                )
            }
        }
    }

    /** Próxima página do filtro atual, quando a lista chega ao fim. */
    fun buscarMais() {
        val f = _busca.value.filtro
        val c = continuacoes[f] ?: return
        if (f == FiltroBusca.Tudo || maisJob?.isActive == true) return
        val termo = _busca.value.termo
        maisJob = viewModelScope.launch {
            _busca.update { it.copy(carregandoMais = true) }
            val r = runCatching { Yt.mais(c) }.getOrNull()
            if (_busca.value.termo != termo) return@launch
            continuacoes[f] = r?.second
            val novos = r?.first.orEmpty()
            _busca.update {
                val juntos = (it.itens(f) + novos).distinctBy { n -> n.tipo.name + n.id }
                it.copy(listas = it.listas + (f to juntos), carregandoMais = false, temMais = r?.second != null && novos.isNotEmpty())
            }
        }
    }

    // ---------- Tocador ----------

    private fun conectarTocador() {
        val app = getApplication<Application>()
        val futuro = MediaController.Builder(app, SessionToken(app, ComponentName(app, ServicoTocador::class.java))).buildAsync()
        futuro.addListener({
            val c = runCatching { futuro.get() }.getOrNull() ?: return@addListener
            controle = c
            c.addListener(object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    if (events.containsAny(Player.EVENT_TIMELINE_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION)) espelharFila()
                    sincronizar()
                }
                override fun onPlayerError(error: PlaybackException) {
                    // O áudio do clipe falhou: volta para o áudio da música e segue de onde estava.
                    if (trocaAudio != null) {
                        desligarClipe(restaurar = true)
                        c.prepare()
                        _aviso.value = tr("O clipe não tocou. Voltei para a música.")
                        return
                    }
                    val nome = _tocador.value.atual?.let { "\"${Romaji.paraMostrar(it.titulo, it.artista)}\"" } ?: tr("esta música")
                    _aviso.value = if (ajustes.value.pularErro && c.hasNextMediaItem()) tr("Não deu para tocar {0}. Fui para a próxima.", nome)
                    else tr("Não deu para tocar {0}.", nome)
                }
            })
            // O aleatório é do próprio app (mistura a fila de verdade); o do Media3 fica sempre desligado.
            if (c.shuffleModeEnabled) c.shuffleModeEnabled = false
            // Se o serviço já estava tocando (app reaberto), mostra a fila dele.
            if (c.mediaItemCount > 0) {
                val conhecidas = _tocador.value
                _tocador.update { it.copy(fila = emptyList(), indice = c.currentMediaItemIndex) }
                espelharFila(conhecidas.fila)
                _tocador.update { it.copy(origem = conhecidas.origem, automaticas = conhecidas.automaticas) }
                sincronizar()
            }
        }, { r -> android.os.Handler(android.os.Looper.getMainLooper()).post(r) })
    }

    private fun sincronizar() {
        val c = controle ?: return
        if (!real || c.mediaItemCount == 0) return
        val idx = c.currentMediaItemIndex
        _tocador.update { e ->
            var fila = e.fila
            val dur = c.duration
            val m = fila.getOrNull(idx)
            if (m != null && dur > 0 && m.duracaoMs != dur) fila = fila.toMutableList().also { it[idx] = m.copy(duracaoMs = dur) }
            e.copy(
                fila = fila,
                indice = idx.coerceIn(0, (fila.size - 1).coerceAtLeast(0)),
                tocando = c.playWhenReady,
                carregando = c.playbackState == Player.STATE_BUFFERING,
                posicaoMs = c.currentPosition,
                repetir = when (c.repeatMode) { Player.REPEAT_MODE_ONE -> Repetir.Uma; Player.REPEAT_MODE_ALL -> Repetir.Tudo; else -> Repetir.Nao },
            )
        }
        if (Jukebox.pista != null && _tocador.value.atual?.id?.startsWith(Jukebox.PREFIXO_ID) != true) Jukebox.liberar()
        // O clipe vale só para a música em que foi ligado: ao trocar de música, ele sai e o áudio original volta ao item dela.
        _tocador.value.atual?.id.let { id ->
            val dono = when (val cl = _clipe.value) { is EstadoClipe.Ligado -> cl.musicaId; is EstadoClipe.Procurando -> cl.musicaId; else -> null }
            if (dono != null && dono != id) desligarClipe(restaurar = true)
            else if (trocaAudio != null && trocaAudio?.musica?.id != id) restaurarAudio()
        }
        _tocador.value.atual?.let { atual ->
            calcularSemente(atual); pedirLetra(atual)
            // A cor das próximas já fica pronta: ao trocar de música o tema muda de uma vez, sem esperar a capa.
            _tocador.value.fila.let { f -> (1..2).forEach { n -> f.getOrNull(_tocador.value.indice + n)?.let(::calcularSemente) } }
            val chave = "${atual.id}:${c.playWhenReady}"
            if (chave != ultimaSalva) {
                ultimaSalva = chave
                salvarFila()
                fecharAudicao()
                if (c.playWhenReady && !atual.id.startsWith(Jukebox.PREFIXO_ID) && !atual.id.startsWith(Zoeira.PREFIXO_ID)) viewModelScope.launch { Armazem.registrarTocada(atual) }
            }
            if (audicaoId != atual.id) { audicaoId = atual.id; audicaoInicio = System.currentTimeMillis(); audicaoMs = 0 }
            completarFila()
        }
        acompanhar()
    }

    /** Atualiza a posição enquanto toca (o Media3 não avisa a cada passo). */
    private fun acompanhar() {
        if (acompanhamento?.isActive == true) return
        acompanhamento = viewModelScope.launch {
            var passos = 0
            while (isActive) {
                val c = controle ?: break
                if (!real) break
                _tocador.update { it.copy(posicaoMs = c.currentPosition) }
                if (!c.isPlaying && c.playbackState != Player.STATE_BUFFERING) break
                if (c.isPlaying) audicaoMs += (250 * c.playbackParameters.speed).toLong()
                if (++passos % 60 == 0) { salvarFila(); fecharAudicao(gravar = passos % 240 == 0) }
                delay(250)
            }
        }
    }

    // ---------- Histórico ----------

    private var audicaoId = ""
    private var audicaoInicio = 0L
    private var audicaoMs = 0L
    val historico = Armazem.historico

    /** Conta como ouvida depois de 30 s (ou metade de uma música curta). */
    private fun fecharAudicao(gravar: Boolean = true) {
        val m = _tocador.value.fila.firstOrNull { it.id == audicaoId } ?: return
        if (m.id.startsWith(Jukebox.PREFIXO_ID) || m.id.startsWith(Zoeira.PREFIXO_ID)) return
        val minimo = if (m.duracaoMs in 1..59_999) m.duracaoMs / 2 else 30_000
        if (audicaoMs < minimo || ajustes.value.historicoPausado) return
        val (ini, ms) = audicaoInicio to audicaoMs
        viewModelScope.launch { Armazem.registrarAudicao(m, ini, ms, gravar) }
    }

    fun removerDoHistorico(a: Armazem.Audicao) = viewModelScope.launch { Armazem.removerAudicao(a) }
    fun limparHistorico() = viewModelScope.launch { Armazem.limparHistorico(); _aviso.value = tr("Histórico apagado.") }

    // ---------- Rádio sem fim ----------

    private var completando = false

    /** Muda a cada fila nova: o que ainda estava sendo buscado para a fila anterior é descartado. */
    private var geracaoFila = 0
    private var trabalhoFila: Job? = null
    private var carregamentos = 0

    /** Mostra "buscando músicas" na fila enquanto [bloco] roda. */
    private suspend fun <T> comIndicadorDeFila(bloco: suspend () -> T): T {
        carregamentos++
        _tocador.update { it.copy(carregandoFila = true) }
        try { return bloco() } finally {
            carregamentos--
            if (carregamentos <= 0) { carregamentos = 0; _tocador.update { it.copy(carregandoFila = false) } }
        }
    }

    /** O tocador já tem a fila (senão ela é só a lista guardada da última vez, que carrega ao dar play). */
    private fun filaNoTocador(): Boolean = (controle?.mediaItemCount ?: 0) > 0

    /**
     * A fila de verdade é a do tocador. Esta função copia a lista dele para a tela (o app, o Bluetooth e a
     * notificação mexem na mesma fila), guardando letra, duração e capa que o app já conhecia.
     */
    private fun espelharFila(conhecidas: List<Musica> = _tocador.value.fila) {
        val c = controle ?: return
        if (c.mediaItemCount == 0) return
        val porId = conhecidas.associateBy { it.id }
        val nova = (0 until c.mediaItemCount).map { i -> c.getMediaItemAt(i).let { porId[it.mediaId] ?: it.paraMusica() } }
        _tocador.update { e ->
            val igual = e.fila.size == nova.size && e.fila.indices.all { e.fila[it].id == nova[it].id }
            val ids = nova.map { it.id }.toSet()
            e.copy(
                fila = if (igual) e.fila else nova,
                indice = c.currentMediaItemIndex.coerceIn(0, (nova.size - 1).coerceAtLeast(0)),
                automaticas = e.automaticas.filterTo(mutableSetOf()) { it in ids },
            )
        }
    }

    /** Põe músicas no fim da fila marcadas como automáticas (rádio e modos). */
    private fun anexarAutomaticas(novas: List<Musica>) {
        if (novas.isEmpty()) return
        if (filaNoTocador()) { controle?.addMediaItems(novas.map { it.paraItem() }); espelharFila(_tocador.value.fila + novas) }
        else _tocador.update { it.copy(fila = it.fila + novas) }
        _tocador.update { it.copy(automaticas = it.automaticas + novas.map { m -> m.id }) }
        salvarFila()
    }

    /** Tira da fila as músicas nestas posições (a atual nunca sai). */
    private fun removerPosicoes(posicoes: List<Int>) {
        val e = _tocador.value
        val saem = posicoes.filter { it in e.fila.indices && it != e.indice }.distinct()
        if (saem.isEmpty()) return
        if (filaNoTocador()) {
            // Remove por trechos seguidos, de trás para a frente, para as posições não se deslocarem.
            val trechos = saem.sorted().fold(mutableListOf<IntRange>()) { acc, i ->
                if (acc.isNotEmpty() && acc.last().last + 1 == i) acc[acc.lastIndex] = acc.last().first..i else acc += i..i
                acc
            }
            trechos.asReversed().forEach { controle?.removeMediaItems(it.first, it.last + 1) }
            espelharFila()
        }
        else _tocador.update { t -> t.copy(fila = t.fila.filterIndexed { i, _ -> i !in saem }, indice = t.indice - saem.count { it < t.indice }) }
        salvarFila()
    }

    /** Troca tudo o que vem depois da música atual por [nova], sem mexer no que está tocando. */
    private fun trocarProximas(nova: List<Musica>) {
        val de = _tocador.value.indice + 1
        val c = controle
        if (filaNoTocador() && c != null) { c.replaceMediaItems(de.coerceAtMost(c.mediaItemCount), c.mediaItemCount, nova.map { it.paraItem() }); espelharFila(_tocador.value.fila + nova) }
        else _tocador.update { it.copy(fila = it.fila.take(de) + nova) }
        salvarFila()
    }

    /** O que entra na fila automática, conforme o modo: rádio, descobertas, mesmo artista ou favoritas. */
    private suspend fun musicasDoModo(base: Musica, modo: ModoFila = ajustes.value.modoFila): List<Musica> = withContext(Dispatchers.IO) {
        val video = base.videoId ?: return@withContext emptyList()
        val nome = Lrc.primeiroArtista(base.artista)
        suspend fun radio(v: String) = runCatching { Yt.radio(v) }.getOrDefault(emptyList())
        val lista = when (modo) {
            ModoFila.Padrao -> radio(video)
            ModoFila.Artista -> {
                val deles = runCatching { Yt.buscar(nome) }.getOrDefault(emptyList())
                (deles + radio(video)).filter { it.artista.contains(nome, ignoreCase = true) }.distinctBy { it.id }
                    .ifEmpty { radio(video) }
            }
            ModoFila.Descobrir -> {
                val ouvidas = Armazem.historico.value.map { it.musica.id }.toSet() + _curtidas.value
                val sementes = (listOf(base) + _biblioteca.value.curtidas.shuffled().take(2)).mapNotNull { it.videoId }.distinct()
                val todas = sementes.flatMap { radio(it) }.distinctBy { it.id }
                todas.filter { it.id !in ouvidas }.ifEmpty { todas }
            }
            ModoFila.Favoritas -> {
                val favoritas = _biblioteca.value.curtidas.ifEmpty {
                    Armazem.historico.value.groupBy { it.musica.id }.values.sortedByDescending { it.size }.map { it.first().musica }
                }
                favoritas.shuffled().ifEmpty { radio(video) }
            }
        }
        lista.filter { it.videoId != null && it.id != base.id }
    }

    /** Troca o modo da fila: o que o app tinha posto depois da música atual dá lugar ao novo modo. */
    fun mudarModoFila(modo: ModoFila) {
        salvarAjustes { it.copy(modoFila = modo) }
        val base = _tocador.value.atual?.takeIf { it.videoId != null } ?: return
        val geracao = geracaoFila
        trabalhoFila?.cancel()
        trabalhoFila = viewModelScope.launch {
            val novas = comIndicadorDeFila { musicasDoModo(base, modo).take(25) }
            if (geracao != geracaoFila) return@launch
            if (novas.isEmpty()) { _aviso.value = tr("Não achei músicas para este modo agora."); return@launch }
            val e = _tocador.value
            // Depois de reabrir o app a marcação some se a fila veio de um rádio: tudo o que vem depois da atual é automático.
            val tudoAuto = e.automaticas.isEmpty() && ehRadio(e.origem)
            val fora = e.fila.indices.filter { it > e.indice && (tudoAuto || e.fila[it].id in e.automaticas) }
            val ficam = e.fila.filterIndexed { i, _ -> i !in fora }.map { it.id }.toSet()
            val entram = novas.filter { it.id !in ficam }
            removerPosicoes(fora)
            anexarAutomaticas(entram)
            _aviso.value = tr("Fila: {0}, {1} músicas.", modo.rotulo.lowercase(), entram.size)
        }
    }

    /** Perto do fim de um rádio (ou na última música de qualquer fila), junta músicas parecidas. */
    private fun completarFila() {
        val e = _tocador.value
        val c = controle ?: return
        if (completando || !ajustes.value.radioInfinito || c.repeatMode != Player.REPEAT_MODE_OFF || c.mediaItemCount == 0) return
        val radio = ehRadio(e.origem)
        val faltam = e.fila.size - 1 - e.indice
        if (faltam > (if (radio) 3 else 0)) return
        val base = e.fila.lastOrNull { it.videoId != null } ?: return
        completando = true
        val geracao = geracaoFila
        trabalhoFila = viewModelScope.launch {
            try {
                val ja = _tocador.value.fila.map { it.id }.toSet()
                val novas = comIndicadorDeFila { musicasDoModo(base).filter { it.id !in ja }.take(25) }
                if (novas.isNotEmpty() && geracao == geracaoFila) anexarAutomaticas(novas)
                delay(5_000)
            } finally { completando = false }
        }
    }

    private fun pedirLetra(m: Musica) {
        if (m.id.startsWith(Jukebox.PREFIXO_ID)) return // a posição do Jukebox não segue a da música: a letra sairia fora de tempo
        if (m.letra.isNotEmpty() && m.videoId == null) return // exemplos já têm letra
        if (!letrasPedidas.add(m.id)) {
            // A mesma música numa fila nova volta sem letra, mas ela já foi achada: devolve.
            if (m.letra.isEmpty()) _infoLetra.value[m.id]?.fonte?.let { devolverLetra(m.id, it) }
            return
        }
        _infoLetra.update { it + (m.id to InfoLetra(buscando = true)) }
        viewModelScope.launch {
            val achadas = CacheLetras.ler(m.id) ?: Letreiro.buscarTodas(m).also { CacheLetras.salvar(m.id, it) }
            achadasPorMusica[m.id] = achadas
            val fonte = Letreiro.escolher(achadas, ajustes.value.fonteLetra)
            _infoLetra.update { it + (m.id to InfoLetra(buscando = false, fontes = achadas.keys.toList(), fonte = fonte)) }
            if (fonte != null) devolverLetra(m.id, fonte) else letrasPedidas.remove(m.id)
        }
    }

    private val aplicandoLetra = mutableSetOf<String>()

    /** Põe a letra já achada na fila, uma vez por vez: o tocador avisa várias vezes enquanto ela é montada. */
    private fun devolverLetra(id: String, fonte: FonteLetra) {
        if (!aplicandoLetra.add(id)) return
        viewModelScope.launch { try { aplicarFonte(id, fonte) } finally { aplicandoLetra.remove(id) } }
    }

    /** Usa a letra de [fonte] na música [id], com romaji e, se ligada, a tradução. */
    private suspend fun aplicarFonte(id: String, fonte: FonteLetra) {
        val todas = achadasPorMusica[id] ?: return
        val bruta = todas[fonte] ?: return
        val a = ajustes.value
        val linhas = Letreiro.comRomaji(bruta, a.origemRomaji, todas.filterKeys { it != fonte }.values)
        val romajiDaFonte = a.origemRomaji == OrigemRomaji.DaFonte && bruta.any { it.romaji.isNotBlank() }
        val rotulo = if (romajiDaFonte) tr("Letra: {0} · romaji da fonte", fonte.rotulo) else tr("Letra: {0} · romaji gerado no app", fonte.rotulo)
        porLetra(id, linhas, rotulo)
        _infoLetra.update { it + (id to (it[id] ?: InfoLetra()).copy(fonte = fonte)) }
        if (a.traducao) traduzir(id, linhas, rotulo)
    }

    private suspend fun traduzir(id: String, linhas: List<LinhaLetra>, rotulo: String) {
        if (linhas.all { it.traducao.isNotBlank() }) return
        _infoLetra.update { it + (id to (it[id] ?: InfoLetra()).copy(traduzindo = true)) }
        val t = runCatching { Tradutor.traduzir(linhas.map { it.kana }) }.getOrNull()
        _infoLetra.update { it + (id to (it[id] ?: InfoLetra()).copy(traduzindo = false)) }
        if (t == null) { _aviso.value = tr("Não deu para traduzir agora."); return }
        porLetra(id, linhas.mapIndexed { i, l -> l.copy(traducao = t.getOrElse(i) { "" }) }, rotulo)
    }

    private fun porLetra(id: String, linhas: List<LinhaLetra>, rotulo: String) =
        _tocador.update { e -> e.copy(fila = e.fila.map { if (it.id == id) it.copy(letra = linhas, fonteLetra = rotulo) else it }) }

    /** Troca a fonte da letra da música atual (escolhida na tela de letras). */
    fun trocarFonteLetra(fonte: FonteLetra) {
        val id = _tocador.value.atual?.id ?: return
        viewModelScope.launch { aplicarFonte(id, fonte) }
    }

    /** Refaz romaji e tradução quando o ajuste muda. */
    private fun reaplicarLetra() {
        val m = _tocador.value.atual ?: return
        val fonte = _infoLetra.value[m.id]?.fonte ?: return
        viewModelScope.launch { aplicarFonte(m.id, fonte) }
    }

    /** Começa a tocar [fila] a partir de [indice]. [reabrir]: é a mesma fila guardada, que só vai para o tocador. */
    fun tocar(fila: List<Musica>, indice: Int = 0, origem: String, inicioMs: Long = 0, reabrir: Boolean = false) {
        val alvo = fila.getOrNull(indice) ?: return
        if (!reabrir) { geracaoFila++; trabalhoFila?.cancel(); completando = false; ordemOriginal = null }
        if (alvo.tocavel) {
            relogio?.cancel()
            val tocaveis = fila.filter { it.tocavel }
            val i = tocaveis.indexOf(alvo).coerceAtLeast(0)
            _tocador.update { it.copy(fila = tocaveis, indice = i, origem = origem, posicaoMs = inicioMs, tocando = true, carregando = true, automaticas = if (reabrir) it.automaticas else emptySet()) }
            controle?.run {
                setMediaItems(tocaveis.map { it.paraItem() }, i, inicioMs)
                prepare()
                play()
            } ?: run { _aviso.value = tr("O tocador ainda está abrindo. Tente de novo.") }
            calcularSemente(alvo)
            pedirLetra(alvo)
            // Com o aleatório ligado, a fila nova já começa misturada.
            if (!reabrir && _tocador.value.aleatorio) aplicarAleatorio(true)
        } else {
            controle?.run { stop(); clearMediaItems() }
            _tocador.update { it.copy(fila = fila, indice = indice, origem = origem, posicaoMs = 0, tocando = true, carregando = false) }
            ligarRelogio()
        }
    }

    /** Fecha o mini player: para a música, esvazia a fila e esquece a fila guardada. */
    fun fecharMini() {
        geracaoFila++
        trabalhoFila?.cancel()
        desligarClipe()
        trocaAudio = null
        controle?.run { stop(); clearMediaItems() }
        Jukebox.liberar()
        retomarEmMs = 0
        _tocador.update { EstadoTocador(aleatorio = it.aleatorio, repetir = it.repetir, atrasoLetraMs = it.atrasoLetraMs) }
        viewModelScope.launch { Armazem.limparFila() }
    }

    // ---------- Clipe ----------

    private val _clipe = MutableStateFlow<EstadoClipe>(EstadoClipe.Desligado)
    val clipe = _clipe.asStateFlow()
    private val _telaCheia = MutableStateFlow(false)
    /** O clipe ocupa a tela toda. Vive aqui para continuar quando a tela gira e é recriada. */
    val telaCheia = _telaCheia.asStateFlow()
    fun clipeEmTelaCheia(cheia: Boolean) { _telaCheia.value = cheia && _clipe.value is EstadoClipe.Ligado }
    private var trabalhoClipe: Job? = null
    private var sincClipe: Job? = null
    private var reprodutorClipe: ReprodutorClipe? = null

    /** O item de [musica] passou a tocar o áudio do clipe [videoId] (para imagem e som serem do mesmo vídeo). */
    private class TrocaAudio(val musica: Musica, val videoId: String)
    private var trocaAudio: TrocaAudio? = null

    /** Liga o clipe da música que toca, ou desliga se já estiver ligado (ou sendo procurado). */
    fun alternarClipe() {
        if (_clipe.value != EstadoClipe.Desligado) { desligarClipe(restaurar = true); return }
        val c = controle ?: return
        val m = _tocador.value.atual ?: return
        if (m.videoId == null || m.id.startsWith(Jukebox.PREFIXO_ID)) return
        _clipe.value = EstadoClipe.Procurando(m.id)
        trabalhoClipe = viewModelScope.launch {
            try {
                val clipeId = Clipes.achar(m)
                if (clipeId == null) { _aviso.value = tr("Não achei o clipe desta música."); return@launch }
                Extrator.alturaVideo = if (emRedeSemCobranca()) 720 else 360
                withContext(Dispatchers.IO) { Extrator.resolverVideo(clipeId) }
                // Depois de reabrir o app a fila salva ainda não está no tocador: ver o clipe começa a tocar a música.
                if (c.mediaItemCount == 0) {
                    tocarPausar()
                    withTimeoutOrNull(5_000) { while (c.currentMediaItem?.mediaId != m.id) delay(100) }
                }
                if (_tocador.value.atual?.id != m.id || c.currentMediaItem?.mediaId != m.id) return@launch
                val ms = c.currentPosition
                val tocando = c.playWhenReady
                // O áudio passa a ser o do clipe, a não ser que a própria música já seja o clipe.
                val item = c.currentMediaItem
                if (item?.localConfiguration?.uri != FonteYt.uri(clipeId) && clipeId != m.videoId) {
                    val i = c.currentMediaItemIndex
                    c.replaceMediaItem(i, m.paraItem().buildUpon().setUri(FonteYt.uri(clipeId)).build())
                    c.seekTo(i, ms)
                    trocaAudio = TrocaAudio(m, clipeId)
                }
                val r = ReprodutorClipe(getApplication(), clipeId, Extrator.videoEmMp4(clipeId))
                reprodutorClipe = r
                r.player.addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        android.util.Log.w("KiriClipe", "O vídeo do clipe parou: ${error.errorCodeName}", error)
                        if (reprodutorClipe === r) { desligarClipe(restaurar = true); _aviso.value = tr("O vídeo do clipe parou. Voltei para a música.") }
                    }
                })
                // O áudio demora um instante a voltar depois da troca; o vídeo entra um pouco à frente e espera parado no primeiro quadro.
                r.abrir(ms + if (tocando) 1_500 else 0)
                _clipe.value = EstadoClipe.Ligado(m.id, r.player, r.sincronizado)
                sincClipe = viewModelScope.launch {
                    while (isActive) { r.ajustar(c.currentPosition, c.isPlaying, c.playbackParameters.speed); delay(250) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("KiriClipe", "Clipe de ${m.id} falhou", e)
                _aviso.value = tr("Não deu para abrir o clipe agora.")
            } finally {
                if (_clipe.value is EstadoClipe.Procurando) _clipe.value = EstadoClipe.Desligado
            }
        }
    }

    /**
     * Fecha o vídeo. Com [restaurar], o áudio da música volta ao item dela (ao desligar de propósito e ao trocar de
     * música). Sem ele, o som segue como está: foi só a tela que saiu (outro app, tela apagada, player fechado).
     */
    fun desligarClipe(restaurar: Boolean = false) {
        trabalhoClipe?.cancel(); trabalhoClipe = null
        sincClipe?.cancel(); sincClipe = null
        val r = reprodutorClipe
        reprodutorClipe = null
        _clipe.value = EstadoClipe.Desligado
        _telaCheia.value = false
        r?.liberar()
        if (restaurar) restaurarAudio()
    }

    /** Devolve ao item da música o áudio de antes; se ela ainda toca, continua da posição em que estava. */
    private fun restaurarAudio() {
        val t = trocaAudio ?: return
        trocaAudio = null
        val c = controle ?: return
        val i = (0 until c.mediaItemCount).firstOrNull {
            val item = c.getMediaItemAt(it)
            item.mediaId == t.musica.id && item.localConfiguration?.uri == FonteYt.uri(t.videoId)
        } ?: return
        val ms = c.currentPosition
        val atual = i == c.currentMediaItemIndex
        c.replaceMediaItem(i, t.musica.paraItem())
        if (atual) c.seekTo(i, ms)
    }

    // ---------- Cover com outro som ----------

    private val _zoeira = MutableStateFlow<EstadoZoeira?>(null)
    val zoeira = _zoeira.asStateFlow()
    private var trabalhoZoeira: Job? = null
    /** A música do último cover pedido: a curtida e o "fazer outro" valem para ela. */
    private var originalDoCover: Musica? = null

    /** Abre a janela do cover para [m] (ou, se for o próprio cover, para a música de onde ele veio). */
    fun abrirZoeira(m: Musica) {
        val original = if (m.id.startsWith(Zoeira.PREFIXO_ID)) originalDoCover ?: return else m
        _zoeira.value = EstadoZoeira.Escolhendo(original, Zoeira.som(getApplication())?.name)
    }

    fun escolherSomZoeira(uri: android.net.Uri) {
        val atual = _zoeira.value as? EstadoZoeira.Escolhendo ?: return
        viewModelScope.launch {
            val som = runCatching { Zoeira.guardarSom(getApplication(), uri) }.getOrNull()
            if (som == null) _aviso.value = tr("Não deu para abrir esse som.")
            else if (_zoeira.value === atual) _zoeira.value = atual.copy(som = som.name)
        }
    }

    fun fazerCover(comMusica: Boolean) {
        val m = (_zoeira.value as? EstadoZoeira.Escolhendo)?.musica ?: return
        trabalhoZoeira?.cancel()
        _zoeira.value = EstadoZoeira.Fazendo(m, tr("Começando"), 0f)
        trabalhoZoeira = viewModelScope.launch {
            try {
                val cover = Zoeira.fazer(getApplication(), m, comMusica) { etapa, p -> _zoeira.value = EstadoZoeira.Fazendo(m, etapa, p) }
                originalDoCover = m
                val item = m.copy(id = Zoeira.PREFIXO_ID + m.id, videoId = null, arquivo = cover.arquivo.absolutePath, duracaoMs = cover.duracaoMs, letra = emptyList(), setVideoId = null)
                tocar(listOf(item), 0, tr("Cover de zoeira"))
                _zoeira.value = null
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                _zoeira.value = null
                _aviso.value = if (e is OutOfMemoryError) tr("A música é grande demais para este aparelho.") else e.message ?: tr("Não deu para fazer o cover.")
            }
        }
    }

    fun fecharZoeira() {
        trabalhoZoeira?.cancel()
        _zoeira.value = null
    }

    // ---------- Jukebox infinito ----------

    val jukebox = Jukebox.estado
    private val _frequenciaJukebox = MutableStateFlow(1)
    val frequenciaJukebox = _frequenciaJukebox.asStateFlow()
    private var trabalhoJukebox: Job? = null

    /** Analisa a música e toca o Jukebox infinito dela (a fila atual dá lugar a ele, como ao tocar outra música). */
    fun abrirJukebox(m: Musica) {
        if (m.id.startsWith(Jukebox.PREFIXO_ID)) {
            // Já é o item do Jukebox que está tocando: só volta para a tela dele.
            if (Jukebox.estado.value is EstadoJukebox.Pronto) _navegar.value = "jukebox"
            return
        }
        if (!m.tocavel) { _aviso.value = tr("O Jukebox só funciona com músicas do YouTube Music ou do aparelho."); return }
        trabalhoJukebox?.cancel()
        Jukebox.definir(EstadoJukebox.Preparando(m, tr("Começando"), 0f))
        _navegar.value = "jukebox"
        trabalhoJukebox = viewModelScope.launch {
            try {
                val pista = Preparo.preparar(getApplication(), m) { etapa, p -> Jukebox.definir(EstadoJukebox.Preparando(m, etapa, p)) }
                Jukebox.pronto(m, pista, _frequenciaJukebox.value)
                val item = m.copy(id = Jukebox.PREFIXO_ID + m.id, videoId = null, arquivo = Jukebox.uri().toString(), duracaoMs = 0, letra = emptyList(), setVideoId = null)
                tocar(listOf(item), 0, tr("Jukebox infinito"))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                Jukebox.definir(EstadoJukebox.Erro(m, if (e is OutOfMemoryError) tr("A música é grande demais para o Jukebox neste aparelho.") else e.message ?: tr("Não deu para preparar o Jukebox.")))
            }
        }
    }

    fun cancelarJukebox() {
        trabalhoJukebox?.cancel()
        if (Jukebox.estado.value !is EstadoJukebox.Pronto) Jukebox.liberar()
    }

    fun tentarJukeboxDeNovo() {
        val m = (Jukebox.estado.value as? EstadoJukebox.Erro)?.musica ?: return
        abrirJukebox(m)
    }

    fun frequenciaDoJukebox(nivel: Int) { _frequenciaJukebox.value = nivel; Jukebox.frequencia(nivel) }

    fun posicaoAgoraMs(): Long = controle?.currentPosition ?: 0L

    /** Depois da batida que toca agora, vai para [batida]; o tocador recomeça na mesma posição, já com o caminho novo. */
    fun saltarJukebox(batida: Int) {
        val c = controle ?: return
        val ms = c.currentPosition
        Jukebox.saltar(ms, batida) ?: return
        val atual = _tocador.value.atual ?: return
        val i = c.currentMediaItemIndex
        Jukebox.posicaoMs = ms
        val estavaTocando = c.playWhenReady
        c.replaceMediaItem(i, atual.copy(arquivo = Jukebox.uri().toString()).paraItem())
        c.seekTo(i, ms)
        if (estavaTocando) c.play()
    }

    /** O botão "Saltar agora": vai para uma batida parecida com a de agora. */
    fun saltarJukeboxAgora() {
        val c = controle ?: return
        val destino = Jukebox.parecidaCom(c.currentPosition)
        if (destino == null) { _aviso.value = tr("Essa batida não tem salto parecido."); return }
        saltarJukebox(destino)
    }

    fun tocarPausar() {
        val c = controle
        if (real && c != null) {
            if (c.mediaItemCount == 0) {
                tocar(_tocador.value.fila, _tocador.value.indice, _tocador.value.origem, retomarEmMs, reabrir = true)
                retomarEmMs = 0
            }
            else if (c.playWhenReady) c.pause() else c.play()
            return
        }
        _tocador.update { it.copy(tocando = !it.tocando) }
        ligarRelogio()
    }

    /** A fila retomada ainda não foi para o tocador: carrega ela já na música [indice]. */
    private fun carregarSeVazio(indice: Int): Boolean {
        val c = controle ?: return false
        if (c.mediaItemCount > 0) return false
        val e = _tocador.value
        if (e.fila.isEmpty()) return false
        tocar(e.fila, indice.mod(e.fila.size), e.origem, reabrir = true)
        return true
    }

    fun proxima() {
        if (real) { if (!carregarSeVazio(_tocador.value.indice + 1)) controle?.seekToNextMediaItem(); return }
        _tocador.update { e ->
            if (e.fila.isEmpty()) e
            else {
                val prox = if (e.aleatorio) (e.fila.indices - e.indice).randomOrNull() ?: e.indice else (e.indice + 1) % e.fila.size
                e.copy(indice = prox, posicaoMs = 0)
            }
        }
    }

    fun anterior() {
        if (real) { if (!carregarSeVazio(_tocador.value.indice - 1)) controle?.seekToPrevious(); return }
        _tocador.update { e ->
            if (e.posicaoMs > 3_000 || e.fila.isEmpty()) e.copy(posicaoMs = 0)
            else e.copy(indice = (e.indice - 1 + e.fila.size) % e.fila.size, posicaoMs = 0)
        }
    }

    fun irPara(indice: Int) {
        if (real) { if (!carregarSeVazio(indice)) controle?.run { seekTo(indice, 0); play() }; return }
        _tocador.update { it.copy(indice = indice, posicaoMs = 0, tocando = true) }
        ligarRelogio()
    }

    fun buscar(fracao: Float) = buscarMs(((_tocador.value.atual?.duracaoMs ?: 0) * fracao).toLong())

    fun buscarMs(ms: Long) {
        val alvo = ms.coerceAtLeast(0)
        if (real) controle?.seekTo(alvo)
        _tocador.update { it.copy(posicaoMs = alvo) }
    }

    /** Ordem da fila antes de misturar, para o aleatório desligado devolver as músicas ao lugar. */
    private var ordemOriginal: List<String>? = null

    fun alternarAleatorio() {
        val ligar = !_tocador.value.aleatorio
        _tocador.update { it.copy(aleatorio = ligar) }
        if (real) aplicarAleatorio(ligar)
    }

    /**
     * O aleatório mistura de verdade o que vem depois da música atual (em vez de o tocador sortear nos
     * bastidores), então a lista "A seguir" é sempre a ordem em que as músicas vão tocar.
     */
    private fun aplicarAleatorio(ligar: Boolean) {
        val e = _tocador.value
        val depois = e.fila.drop(e.indice + 1)
        if (ligar) {
            ordemOriginal = e.fila.map { it.id }
            if (depois.size > 1) trocarProximas(depois.shuffled())
        } else {
            val ordem = ordemOriginal ?: return
            ordemOriginal = null
            val posicao = HashMap<String, Int>().also { m -> ordem.forEachIndexed { i, id -> m.putIfAbsent(id, i) } }
            // As que entraram depois de misturar (sem posição antiga) ficam no fim, na ordem em que estão.
            if (depois.size > 1) trocarProximas(depois.sortedBy { posicao[it.id] ?: Int.MAX_VALUE })
        }
    }

    fun alternarRepetir() {
        val novo = Repetir.entries[(_tocador.value.repetir.ordinal + 1) % Repetir.entries.size]
        if (real) controle?.repeatMode = when (novo) { Repetir.Nao -> Player.REPEAT_MODE_OFF; Repetir.Tudo -> Player.REPEAT_MODE_ALL; Repetir.Uma -> Player.REPEAT_MODE_ONE }
        _tocador.update { it.copy(repetir = novo) }
    }

    fun ajustarAtraso(deltaMs: Long) = _tocador.update { it.copy(atrasoLetraMs = (it.atrasoLetraMs + deltaMs).coerceIn(-5_000, 5_000)) }
    fun definirTimer(minutos: Int?) {
        val fim = minutos?.let { m -> System.currentTimeMillis() + m * 60_000L }
        _tocador.update { it.copy(timerFimMs = fim, timerFimDaMusica = false) }
        Ponte.timer.value = fim?.let { Timer(fimMs = it) }
    }

    fun timerFimDaMusica() {
        _tocador.update { it.copy(timerFimMs = null, timerFimDaMusica = true) }
        Ponte.timer.value = Timer(fimDaMusica = true)
    }

    /** Curte ou descurte; com conta conectada, marca "Gostei" também no YouTube Music. */
    fun curtir(idDoItem: String) {
        // No Jukebox e no cover o item da fila tem um id próprio; a curtida é da música de verdade.
        val id = Zoeira.idDeVerdade(idDoItem)
        val sim = id !in _curtidas.value
        _curtidas.update { if (sim) it + id else it - id }
        _aviso.value = if (sim) tr("Adicionada às curtidas") else tr("Removida das curtidas")
        val m = when {
            idDoItem.startsWith(Zoeira.PREFIXO_ID) -> originalDoCover?.takeIf { it.id == id }
            id != idDoItem -> (Jukebox.estado.value as? EstadoJukebox.Pronto)?.musica
            else -> _tocador.value.fila.firstOrNull { it.id == id }
        } ?: return
        _biblioteca.update { b -> b.copy(curtidas = if (sim) listOf(m) + b.curtidas.filter { it.id != id } else b.curtidas.filter { it.id != id }) }
        val video = m.videoId
        // Sem conta (ou em música do aparelho) a curtida só existe aqui; com conta, descurtir também limpa a cópia local.
        if (Yt.conta.value == null || video == null) { viewModelScope.launch { Armazem.curtir(m, sim) }; return }
        if (!sim) viewModelScope.launch { Armazem.curtir(m, false) }
        viewModelScope.launch {
            runCatching { Yt.curtir(video, sim) }.onFailure {
                _aviso.value = tr("Não deu para salvar no YouTube Music.")
                _curtidas.update { c -> if (sim) c - id else c + id }
            }
        }
    }

    // ---------- Downloads, playlists do app e músicas do aparelho ----------

    val baixadas = Armazem.baixadas
    val progressoDownloads = Baixador.progresso
    val playlistsApp = Armazem.playlists
    private val _aparelho = MutableStateFlow<List<Musica>?>(null)
    val aparelho = _aparelho.asStateFlow()

    /** Wi-Fi e outras redes sem cobrança por dados. */
    private fun emRedeSemCobranca(): Boolean {
        val cm = getApplication<Application>().getSystemService(android.net.ConnectivityManager::class.java) ?: return true
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    fun baixar(ms: List<Musica>) {
        if (ajustes.value.baixarSoWifi && !emRedeSemCobranca()) {
            _aviso.value = tr("Baixar só no Wi-Fi está ligado. Conecte a um Wi-Fi ou desligue em Armazenamento.")
            return
        }
        val ytm = ms.filter { it.videoId != null && Armazem.baixada(it.videoId) == null }
        if (ytm.isEmpty()) { _aviso.value = tr("Nada novo para baixar."); return }
        _aviso.value = if (ytm.size == 1) tr("Baixando {0}", ytm[0].titulo) else tr("Baixando {0} músicas", ytm.size)
        ytm.forEach { m ->
            puladas.edit().remove(m.videoId).apply()
            viewModelScope.launch {
                Baixador.baixar(getApplication(), m).onFailure { if (it.message != tr("Já está baixando")) _aviso.value = tr("Não deu para baixar {0}.", Romaji.paraMostrar(m.titulo, m.artista)) }
            }
        }
    }

    /** Espaço das baixadas em MB; [chave] só força recalcular quando a lista muda. */
    fun espacoDownloadsMb(@Suppress("UNUSED_PARAMETER") chave: Int): Long = Baixador.espaco(getApplication()) / 1_048_576

    fun apagarDownload(m: Musica) = viewModelScope.launch {
        // Quem apaga o download de uma curtida não quer que ele volte sozinho.
        m.videoId?.let { v -> puladas.edit().putBoolean(v, true).apply() }
        Baixador.apagar(getApplication(), m)
    }

    private val puladas by lazy { getApplication<Application>().getSharedPreferences("curtidas_puladas", android.content.Context.MODE_PRIVATE) }

    /** Verdadeiro enquanto a rede em uso não cobra por dados. */
    private fun redeSemCobranca() = callbackFlow {
        val cm = getApplication<Application>().getSystemService(android.net.ConnectivityManager::class.java)
        val ouvinte = object : android.net.ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: android.net.Network, networkCapabilities: android.net.NetworkCapabilities) {
                trySend(networkCapabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_NOT_METERED))
            }
            override fun onLost(network: android.net.Network) { trySend(false) }
        }
        cm.registerDefaultNetworkCallback(ouvinte)
        awaitClose { cm.unregisterNetworkCallback(ouvinte) }
    }.distinctUntilChanged()

    /** Uma música de cada vez; para se a opção for desligada, a rede passar a cobrar ou falhar três vezes seguidas. */
    private suspend fun baixarCurtidas(lista: List<Musica>) {
        var falhas = 0
        for (m in lista) {
            if (!ajustes.value.baixarCurtidas || !emRedeSemCobranca()) return
            val video = m.videoId ?: continue
            if (puladas.contains(video) || Armazem.baixada(video) != null || m.id !in _curtidas.value) continue
            Baixador.baixar(getApplication(), m).fold({ falhas = 0 }, { if (++falhas >= 3) return })
        }
    }

    fun carregarAparelho() = viewModelScope.launch {
        _aparelho.value = runCatching { Aparelho.musicas(getApplication()) }.getOrDefault(emptyList())
    }

    /**
     * Cria uma playlist, no app ou, [noYt], na conta do YouTube Music (só com a conta conectada). A escolha
     * fica guardada para a próxima vez. Músicas do aparelho não vão para o YouTube Music.
     */
    fun criarPlaylist(nome: String, com: List<Musica> = emptyList(), noYt: Boolean = false) = viewModelScope.launch {
        val logado = Yt.conta.value != null
        if (logado && ajustes.value.playlistNoYt != noYt) salvarAjustes { it.copy(playlistNoYt = noYt) }
        if (noYt && logado) {
            val titulo = nome.trim().ifBlank { tr("Nova playlist") }
            val videos = com.mapNotNull { it.videoId }.distinct().take(200)
            runCatching { Yt.criarPlaylist(titulo, videos) }
                .onSuccess { id ->
                    _biblioteca.update { b -> b.copy(playlists = listOf(Playlist(titulo, tr("Playlist"), 0, Origem.YtMusic, videos.size, id = id, autor = Yt.conta.value?.nome)) + b.playlists) }
                    val fora = com.size - videos.size
                    _aviso.value = if (fora > 0) tr("Playlist {0} criada no YouTube Music. {1} ficaram de fora (só vão as músicas do YouTube Music)", titulo, fora) else tr("Playlist {0} criada no YouTube Music", titulo)
                }
                .onFailure { _aviso.value = tr("Não deu para criar no YouTube Music. Confira a conexão e tente de novo.") }
            return@launch
        }
        val p = Armazem.criarPlaylist(nome.trim().ifBlank { tr("Nova playlist") }, com.distinctBy { it.id })
        _aviso.value = when (com.size) { 0 -> tr("Playlist {0} criada", p.nome); 1 -> tr("Adicionada a {0}", p.nome); else -> tr("{0} músicas em {1}", com.size, p.nome) }
    }

    /** Põe músicas numa playlist da própria conta do YouTube Music. */
    fun adicionarAPlaylistYt(p: Playlist, ms: List<Musica>) = viewModelScope.launch {
        val id = p.id ?: return@launch
        val videos = ms.mapNotNull { it.videoId }.distinct()
        if (videos.isEmpty()) { _aviso.value = tr("Só músicas do YouTube Music entram nessa playlist."); return@launch }
        runCatching { Yt.adicionarAPlaylist(id, videos) }
            .onSuccess { _aviso.value = if (videos.size == 1) tr("1 música adicionada a {0} no YouTube Music", p.nome) else tr("{0} músicas adicionadas a {1} no YouTube Music", videos.size, p.nome) }
            .onFailure { _aviso.value = tr("Não deu para adicionar. Confira a conexão e se a playlist é sua.") }
    }

    fun apagarPlaylistYt(id: String) = viewModelScope.launch {
        runCatching { Yt.apagarPlaylist(id) }
            .onSuccess { _biblioteca.update { b -> b.copy(playlists = b.playlists.filter { it.id != id }) }; _aviso.value = tr("Playlist apagada do YouTube Music") }
            .onFailure { _aviso.value = tr("Não deu para apagar no YouTube Music.") }
    }

    fun renomearPlaylistYt(id: String, nome: String) = viewModelScope.launch {
        val n = nome.trim().ifBlank { return@launch }
        runCatching { Yt.renomearPlaylist(id, n) }
            .onSuccess {
                _biblioteca.update { b -> b.copy(playlists = b.playlists.map { if (it.id == id) it.copy(nome = n) else it }) }
                _playlist.update { a -> if (a?.id == id) a.copy(nome = n) else a }
            }
            .onFailure { _aviso.value = tr("Não deu para renomear no YouTube Music.") }
    }

    fun adicionarAPlaylist(p: PlaylistApp, ms: List<Musica>) = viewModelScope.launch {
        val n = Armazem.adicionar(p.id, ms)
        _aviso.value = when {
            n == 0 -> tr("Já estavam em {0}", p.nome)
            n == 1 -> tr("1 música adicionada a {0}", p.nome)
            else -> tr("{0} músicas adicionadas a {1}", n, p.nome)
        }
        _playlist.update { a -> if (a?.id == p.id) a.copy(musicas = Armazem.playlists.value.firstOrNull { it.id == p.id }?.musicas ?: a.musicas) else a }
    }

    fun renomearPlaylist(id: String, nome: String) = viewModelScope.launch {
        val n = nome.trim().ifBlank { return@launch }
        Armazem.renomear(id, n)
        _playlist.update { a -> if (a?.id == id) a.copy(nome = n) else a }
    }

    fun apagarPlaylist(p: PlaylistApp) = viewModelScope.launch { Armazem.apagarPlaylist(p.id) }

    /** Tira músicas de uma playlist da conta do YouTube Music (as que têm o id da música dentro da playlist). */
    fun removerDaPlaylistYt(playlistId: String, ms: List<Musica>) = viewModelScope.launch {
        val itens = ms.filter { it.videoId != null && it.setVideoId != null }
        if (itens.isEmpty()) { _aviso.value = if (ms.size == 1) tr("Não deu para identificar essa música na playlist. Abra a playlist de novo e tente outra vez.") else tr("Não deu para identificar essas músicas na playlist. Abra a playlist de novo e tente outra vez."); return@launch }
        val tiradas = runCatching { Yt.removerDaPlaylist(playlistId, itens.map { it.videoId!! to it.setVideoId!! }) }.getOrDefault(emptyList()).toSet()
        _playlist.update { a -> a?.takeIf { it.id == playlistId }?.copy(musicas = a.musicas.filter { it.videoId !in tiradas }) ?: a }
        _aviso.value = when {
            tiradas.size == ms.size -> if (ms.size == 1) tr("Música tirada da playlist.") else tr("{0} músicas tiradas da playlist.", ms.size)
            tiradas.isEmpty() -> tr("O YouTube Music não deixou tirar. Confira a internet e se a playlist é sua.")
            else -> tr("Tirei {0} de {1} músicas. As outras não saíram.", tiradas.size, ms.size)
        }
    }

    fun removerDaPlaylist(playlistId: String, ms: List<Musica>) = viewModelScope.launch {
        val ids = ms.map { it.id }.toSet()
        Armazem.removerDaPlaylist(playlistId, ids)
        _playlist.update { a -> a?.takeIf { it.id == playlistId }?.copy(musicas = a.musicas.filter { it.id !in ids }) ?: a }
    }

    suspend fun pesquisarMusicas(q: String): List<Musica> = Yt.buscar(q)

    fun limparBuscas() = viewModelScope.launch { Armazem.limparBuscas(); _aviso.value = tr("Buscas recentes apagadas.") }

    // ---------- Backup ----------

    fun exportarBackup(uri: Uri) = viewModelScope.launch {
        runCatching {
            val o = org.json.JSONObject().put("app", "Kiri Music").put("formato", 1).put("criadoEm", System.currentTimeMillis())
                .put("ajustes", repo.exportar()).put("dados", Armazem.exportar())
            withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use { it.write(o.toString().toByteArray()) }
            }
        }.onSuccess { _aviso.value = tr("Backup salvo.") }.onFailure { _aviso.value = tr("Não deu para salvar o backup.") }
    }

    fun importarBackup(uri: Uri) = viewModelScope.launch {
        runCatching {
            val texto = withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
            }
            val o = org.json.JSONObject(texto)
            require(o.optString("app") == "Kiri Music")
            o.optJSONObject("ajustes")?.let { repo.importar(it) }
            Armazem.importar(o.optJSONObject("dados") ?: org.json.JSONObject()).also { mostrarCurtidasDoAparelho() }
        }.onSuccess { n -> _aviso.value = if (n > 0) tr("Backup restaurado: {0} playlists.", n) else tr("Backup restaurado.") }
            .onFailure { _aviso.value = tr("Este arquivo não é um backup do Kiri.") }
    }

    // ---------- Atalhos do ícone do app ----------

    private val _pedidoBusca = MutableStateFlow(false)
    val pedidoBusca = _pedidoBusca.asStateFlow()
    fun pedirBusca() { _pedidoBusca.value = true }
    fun buscaAtendida() { _pedidoBusca.value = false }

    fun tocarCurtidas() = viewModelScope.launch {
        pronto.await()
        // Com conta, as curtidas vêm da internet; e o tocador leva um instante para abrir.
        withTimeoutOrNull(10_000) {
            _biblioteca.first { !it.carregando }
            while (controle == null) delay(100)
        }
        val lista = _biblioteca.value.curtidas
        if (lista.isEmpty()) _aviso.value = tr("Nenhuma música curtida ainda.") else tocar(lista.shuffled(), 0, tr("Gostei"))
    }

    // ---------- Links abertos de fora (YouTube e YouTube Music) ----------

    /** Tela para abrir depois de um link (a interface observa e navega). */
    private val _navegar = MutableStateFlow<String?>(null)
    val navegar = _navegar.asStateFlow()
    fun navegou() { _navegar.value = null }

    private val _amigo = MutableStateFlow<Retro?>(null)
    val amigo = _amigo.asStateFlow()

    /** Abre a comparação com o código de retrospectiva de um amigo. Devolve falso se o código não abrir. */
    fun abrirCodigoAmigo(texto: String): Boolean {
        val r = Retro.deCodigo(texto) ?: return false
        _amigo.value = r
        _navegar.value = "amigo"
        return true
    }

    /** Link `watch_videos?video_ids=...`, o mesmo que o código QR de uma playlist do app abre. */
    private fun abrirMusicasCompartilhadas(ids: List<String>) {
        if (ids.isEmpty()) { _aviso.value = tr("Esse link não tem músicas."); return }
        val id = "compartilhada"
        _playlist.value = PlaylistAberta(id, tr("Playlist compartilhada"), null, tr("Link do YouTube"))
        _navegar.value = "playlist"
        viewModelScope.launch {
            val achadas = ids.take(50).chunked(8).flatMap { grupo ->
                coroutineScope { grupo.map { v -> async { runCatching { Yt.radio(v).firstOrNull { it.videoId == v } }.getOrNull() } }.awaitAll().filterNotNull() }
            }
            _playlist.update { a ->
                a?.takeIf { it.id == id }?.copy(musicas = achadas, carregando = false, erro = if (achadas.isEmpty()) tr("Não deu para abrir essas músicas.") else null) ?: a
            }
        }
    }

    fun abrirLink(texto: String) {
        if (Retro.PREFIXO in texto) { if (!abrirCodigoAmigo(texto)) _aviso.value = tr("Esse código de retrospectiva não abriu."); return }
        val url = Regex("https?://\\S+").find(texto)?.value ?: return
        val u = runCatching { url.toUri() }.getOrNull() ?: return
        val host = u.host.orEmpty().removePrefix("www.").removePrefix("m.")
        val video = when {
            host == "youtu.be" -> u.pathSegments.firstOrNull()
            u.path?.startsWith("/shorts/") == true -> u.pathSegments.getOrNull(1)
            else -> u.getQueryParameter("v")
        }
        val lista = u.getQueryParameter("list")
        when {
            !host.contains("youtube.com") && host != "youtu.be" -> _aviso.value = tr("Este link não é do YouTube.")
            u.path == "/watch_videos" -> abrirMusicasCompartilhadas(u.getQueryParameter("video_ids").orEmpty().split(',').filter { it.length == 11 }.distinct())
            video != null -> viewModelScope.launch {
                val fila = runCatching { Yt.radio(video) }.getOrDefault(emptyList())
                // Com o app abrindo pelo link, o tocador pode ainda não ter conectado.
                repeat(50) { if (controle == null) delay(100) }
                val i = fila.indexOfFirst { it.videoId == video }
                if (fila.isEmpty()) _aviso.value = tr("Não deu para abrir este link.")
                else { tocar(fila, i.coerceAtLeast(0), tr("Rádio de {0}", fila[i.coerceAtLeast(0)].titulo)); _navegar.value = "player" }
            }
            lista != null -> {
                abrirPlaylist(Playlist(tr("Playlist"), "", 0, com.isaacconst.kiri.dados.Origem.YtMusic, 0, id = lista))
                _navegar.value = "playlist"
                viewModelScope.launch {
                    val (nome, capa) = runCatching { Yt.infoPlaylist(lista) }.getOrNull() ?: return@launch
                    _playlist.update { a -> a?.takeIf { it.id == lista }?.copy(nome = nome, capaUrl = capa ?: a.capaUrl) ?: a }
                }
            }
            u.path?.startsWith("/browse/MPRE") == true -> {
                abrirAlbum(ItemYt(com.isaacconst.kiri.dados.TipoItem.Album, u.pathSegments[1], tr("Álbum"), "", null)); _navegar.value = "playlist"
            }
            u.path?.startsWith("/channel/") == true -> {
                abrirArtista(ItemYt(com.isaacconst.kiri.dados.TipoItem.Artista, u.pathSegments[1], tr("Artista"), "", null)); _navegar.value = "artista"
            }
            else -> _aviso.value = tr("Não reconheci este link.")
        }
    }

    fun cacheAudioMb(): Float = CacheAudio.tamanhoBytes(getApplication()) / 1_048_576f
    fun limparCacheAudio() = viewModelScope.launch(Dispatchers.IO) {
        CacheAudio.limpar(getApplication()); _aviso.value = tr("Áudio guardado apagado.")
    }

    fun letrasGuardadasMb(): Float = CacheLetras.tamanhoBytes() / 1_048_576f
    fun limparLetras() { CacheLetras.limpar(); _aviso.value = tr("Letras guardadas apagadas.") }

    fun abrirPlaylistApp(p: PlaylistApp) {
        _playlist.value = PlaylistAberta(p.id, p.nome, p.musicas.firstOrNull()?.capaUrl, p.origem.rotulo, musicas = p.musicas, carregando = false)
    }

    /** Abre uma lista pronta (Baixadas ou No aparelho) na tela de playlist. */
    fun abrirLista(id: String, nome: String, musicas: List<Musica>) {
        _playlist.value = PlaylistAberta(id, nome, musicas.firstOrNull()?.capaUrl, musicas = musicas, carregando = false)
    }

    // ---------- Início, álbum, artista e rádio ----------

    fun carregarInicio(chip: ChipYt? = null) = viewModelScope.launch {
        _inicio.update { it.copy(carregando = true, chip = chip?.titulo, erro = false) }
        runCatching { Yt.inicio(chip?.params) }
            .onSuccess { p ->
                _inicio.update { it.copy(pagina = if (chip == null) p else p.copy(chips = it.pagina?.chips ?: p.chips), carregando = false) }
                // Só o Início sem filtro é guardado para a próxima abertura.
                if (chip == null) runCatching { Armazem.salvarInicio(p, Textos.atual) }
            }
            .onFailure { _inicio.update { it.copy(carregando = false, erro = true) } }
    }

    fun abrirAlbum(item: ItemYt) {
        _playlist.value = PlaylistAberta(item.id, item.titulo, item.capaUrl, item.subtitulo, ehAlbum = true)
        viewModelScope.launch {
            runCatching { Yt.album(item.id) }
                .onSuccess { r ->
                    _playlist.update { a ->
                        if (a?.id != item.id) a
                        else if (r == null) a.copy(carregando = false, erro = tr("Não deu para abrir o álbum."))
                        else a.copy(nome = r.first.titulo, subtitulo = r.first.subtitulo, capaUrl = r.first.capaUrl ?: a.capaUrl, musicas = r.second, carregando = false)
                    }
                }
                .onFailure { _playlist.update { a -> a?.takeIf { it.id == item.id }?.copy(carregando = false, erro = tr("Não deu para abrir o álbum.")) ?: a } }
        }
    }

    /** Abre um podcast como uma lista de episódios. */
    fun abrirPodcast(item: ItemYt) {
        _playlist.value = PlaylistAberta(item.id, item.titulo, item.capaUrl, item.subtitulo, ehPodcast = true)
        viewModelScope.launch {
            runCatching { Yt.podcast(item.id) }
                .onSuccess { r ->
                    _playlist.update { a ->
                        if (a?.id != item.id) a
                        else if (r == null) a.copy(carregando = false, erro = tr("Não deu para abrir o podcast."))
                        else a.copy(nome = r.first.titulo, subtitulo = r.first.subtitulo, capaUrl = r.first.capaUrl ?: a.capaUrl, musicas = r.second, carregando = false)
                    }
                }
                .onFailure { _playlist.update { a -> a?.takeIf { it.id == item.id }?.copy(carregando = false, erro = tr("Não deu para abrir o podcast.")) ?: a } }
        }
    }

    fun abrirArtista(item: ItemYt) {
        _artista.value = EstadoArtista(item.id, item.titulo)
        viewModelScope.launch {
            runCatching { Yt.artista(item.id) }
                .onSuccess { p -> _artista.update { a -> a?.takeIf { it.id == item.id }?.copy(pagina = p, carregando = false, erro = if (p == null) tr("Não deu para abrir o artista.") else null) ?: a } }
                .onFailure { _artista.update { a -> a?.takeIf { it.id == item.id }?.copy(carregando = false, erro = tr("Não deu para abrir o artista.")) ?: a } }
        }
    }

    /**
     * Toca as músicas do artista aberto: a lista completa das mais ouvidas quando o YouTube Music a dá,
     * senão as da página. Com [aleatorio], começa misturado.
     */
    fun tocarArtista(aleatorio: Boolean) {
        val a = _artista.value ?: return
        val secao = a.pagina?.secoes?.firstOrNull { s -> s.itens.any { it.musica?.tocavel == true } } ?: return
        if (a.preparando) return
        _artista.value = a.copy(preparando = true)
        viewModelScope.launch {
            val todas = secao.maisId?.let { id -> runCatching { Yt.musicasDaPlaylist(id.removePrefix("VL"), 200) }.getOrNull() }.orEmpty()
            val musicas = todas.filter { it.tocavel }.ifEmpty { secao.itens.mapNotNull { it.musica }.filter { it.tocavel } }
            _artista.update { it?.takeIf { x -> x.id == a.id }?.copy(preparando = false) ?: it }
            // Saiu da página ou abriu outro artista enquanto carregava: não começa a tocar do nada.
            if (_artista.value?.id != a.id || musicas.isEmpty()) return@launch
            val nome = a.pagina.nome
            tocar(if (aleatorio) musicas.shuffled() else musicas, 0, nome)
            if (aleatorio != _tocador.value.aleatorio) alternarAleatorio()
        }
    }

    /** Toca uma música e completa a fila com o rádio dela. */
    fun tocarRadio(m: Musica) {
        tocar(listOf(m), 0, tr("Rádio de {0}", Romaji.paraMostrar(m.titulo, m.artista)))
        val video = m.videoId ?: return
        val geracao = geracaoFila
        trabalhoFila = viewModelScope.launch {
            val extras = comIndicadorDeFila { musicasDoModo(m).filter { it.videoId != video } }
            if (extras.isNotEmpty() && geracao == geracaoFila) anexarAutomaticas(extras)
        }
    }

    private var pausadoParaEscutar = false

    /** Pausa a música do app enquanto o microfone escuta, para ela não se misturar com a que se quer achar. */
    fun pausarParaEscutar() {
        val c = controle
        pausadoParaEscutar = real && c != null && c.playWhenReady
        if (pausadoParaEscutar) c?.pause()
    }

    /** Fechou a escuta sem escolher outra música: volta a tocar o que estava tocando. */
    fun voltarDaEscuta() {
        if (!pausadoParaEscutar) return
        pausadoParaEscutar = false
        controle?.play()
    }

    /** Coloca músicas para tocar logo depois da atual (ou começa a tocar, se nada toca). */
    fun tocarDepois(ms: List<Musica>) {
        val novas = ms.filter { it.tocavel }.distinctBy { it.id }
        if (novas.isEmpty()) return
        val e = _tocador.value
        if (e.fila.isEmpty() || !real) { tocar(novas, 0, tr("Selecionadas")); return }
        postasNaFila += novas.map { it.id }
        inserirNaFila((e.indice + 1).coerceAtMost(e.fila.size), novas)
        _aviso.value = if (novas.size == 1) tr("Vai tocar depois desta.") else tr("{0} músicas vão tocar depois desta.", novas.size)
    }

    /** Músicas que a pessoa pôs na fila nesta sessão: num rádio, as próximas entram depois delas. */
    private val postasNaFila = HashSet<String>()

    /**
     * No fim das músicas escolhidas: antes das que o Kiri pôs sozinho para a música não parar.
     * Numa fila sem elas (álbum, playlist), no fim de tudo.
     */
    fun adicionarAFila(ms: List<Musica>) {
        val novas = ms.filter { it.tocavel }.distinctBy { it.id }
        if (novas.isEmpty()) return
        val e = _tocador.value
        if (e.fila.isEmpty() || !real) { tocar(novas, 0, tr("Selecionadas")); return }
        val proxima = (e.indice + 1).coerceAtMost(e.fila.size)
        val pos = if (ehRadio(e.origem)) {
            var i = proxima
            while (i < e.fila.size && e.fila[i].id in postasNaFila) i++
            i
        } else e.fila.indices.firstOrNull { it > e.indice && e.fila[it].id in e.automaticas } ?: e.fila.size
        postasNaFila += novas.map { it.id }
        inserirNaFila(pos, novas)
        _aviso.value = if (novas.size == 1) tr("Adicionada à fila.") else tr("{0} músicas adicionadas à fila.", novas.size)
    }

    private fun inserirNaFila(pos: Int, novas: List<Musica>) {
        val e = _tocador.value
        val c = controle
        if (filaNoTocador() && c != null) { c.addMediaItems(pos.coerceAtMost(c.mediaItemCount), novas.map { it.paraItem() }); espelharFila(e.fila + novas) }
        else _tocador.update { t -> t.copy(fila = t.fila.toMutableList().apply { addAll(pos, novas) }) }
        salvarFila()
    }

    fun removerDaFila(indice: Int) = removerPosicoes(listOf(indice))

    /** Arrasta uma música da fila de [de] para [para]. */
    fun moverNaFila(de: Int, para: Int) {
        val e = _tocador.value
        if (de == para || de !in e.fila.indices || para !in e.fila.indices) return
        val c = controle
        if (filaNoTocador() && c != null) { c.moveMediaItem(de, para); espelharFila() }
        else _tocador.update { t ->
            val nova = t.fila.toMutableList().apply { add(para, removeAt(de)) }
            val i = when {
                t.indice == de -> para
                de < t.indice && para >= t.indice -> t.indice - 1
                de > t.indice && para <= t.indice -> t.indice + 1
                else -> t.indice
            }
            t.copy(fila = nova, indice = i)
        }
        salvarFila()
    }

    fun salvarFilaComoPlaylist(nome: String, noYt: Boolean = false) = criarPlaylist(nome, _tocador.value.fila.filter { it.tocavel }, noYt)

    fun limparProximas() {
        val e = _tocador.value
        removerPosicoes((e.indice + 1 until e.fila.size).toList())
    }

    // ---------- Descobrir ----------

    private val _sorteando = MutableStateFlow(false)
    val sorteando = _sorteando.asStateFlow()

    /** O gosto de agora: o histórico e as curtidas (as do YouTube Music e as marcadas no app). */
    private fun gostoAtual(): Gosto {
        val historico = Armazem.historico.value
        val marcadas = historico.map { it.musica }.filter { it.id in _curtidas.value }
        return Gosto(historico, (_biblioteca.value.curtidas + marcadas).distinctBy { it.id })
    }

    private var tarefaDescobrir: Job? = null
    private val _baseadoEm = MutableStateFlow(emptySet<String>())
    /** Os artistas escolhidos nos filtros do Descobrir; vazio usa os favoritos. Vale até o app fechar. */
    val baseadoEm = _baseadoEm.asStateFlow()

    fun artistasParaFiltro(): List<String> = gostoAtual().nomesFavoritos(10)

    private fun filtroDescoberta() = FiltroDescoberta(ajustes.value.tetoViews.toLong(), _baseadoEm.value)

    /** Monta uma lista de descoberta e a abre como uma playlist (com tocar tudo, misturar e filtrar). */
    fun descobrir(modo: ModoDescobrir, filtro: FiltroDescoberta = filtroDescoberta()) {
        val id = "descobrir:${modo.name}"
        _playlist.value = PlaylistAberta(id, modo.titulo, null, modo.descricao)
        // Trocar de filtro no meio de uma busca não pode deixar a antiga chegar por último.
        tarefaDescobrir?.cancel()
        tarefaDescobrir = viewModelScope.launch {
            val r = runCatching {
                Descobrir.gerar(modo, gostoAtual(), filtro) { mix ->
                    _playlist.update { a ->
                        if (a?.id != id) a else a.copy(subtitulo = mix.resumo.ifBlank { modo.descricao }, capaUrl = mix.musicas.firstOrNull()?.capaUrl, musicas = mix.musicas)
                    }
                }
            }
            ensureActive()
            _playlist.update { a ->
                if (a?.id != id) a
                else r.fold(
                    { mix -> a.copy(subtitulo = mix.resumo.ifBlank { modo.descricao }, capaUrl = mix.musicas.firstOrNull()?.capaUrl, musicas = mix.musicas, carregando = false, erro = mix.aviso) },
                    { a.copy(carregando = false, erro = tr("Não deu para montar a lista agora. Confira a conexão e tente de novo.")) },
                )
            }
        }
    }

    fun filtrarDescoberta(modo: ModoDescobrir, teto: Long, artistas: Set<String>) {
        _baseadoEm.value = artistas
        salvarAjustes { it.copy(tetoViews = teto.toInt()) }
        descobrir(modo, FiltroDescoberta(teto, artistas))
    }

    /** Escolhe um jeito de descobrir ao acaso, monta a lista e já começa a tocar. */
    fun sortearEDescobrir() {
        if (_sorteando.value) return
        _sorteando.value = true
        viewModelScope.launch {
            val modo = listOf(ModoDescobrir.Surpreenda, ModoDescobrir.Surpreenda, ModoDescobrir.Parecidas, ModoDescobrir.ArtistasNovos, ModoDescobrir.PoucoConhecidos).random()
            val mix = runCatching { Descobrir.gerar(modo, gostoAtual(), FiltroDescoberta(ajustes.value.tetoViews.toLong())) }.getOrNull()
            _sorteando.value = false
            when {
                mix == null -> _aviso.value = tr("Não deu para montar a lista agora. Confira a conexão.")
                mix.musicas.isEmpty() -> _aviso.value = mix.aviso ?: tr("Não achei nada novo agora. Tente de novo.")
                else -> { tocar(mix.musicas, 0, tr("Descobrir: {0}", modo.titulo)); _aviso.value = tr("Tocando: {0}", modo.titulo) }
            }
        }
    }

    /** Abre a página do artista: pelo id, quando se sabe, ou achando o nome na busca. */
    fun verArtista(artista: ArtistaRef, pronto: () -> Unit) = viewModelScope.launch {
        val id = artista.id
        if (id != null) {
            abrirArtista(ItemYt(com.isaacconst.kiri.dados.TipoItem.Artista, id, artista.nome, "", null))
            pronto()
            return@launch
        }
        val nome = artista.nome
        val a = runCatching { Yt.buscarItens(nome, SearchFilter.ARTISTS) }.getOrDefault(emptyList())
            .let { l -> l.firstOrNull { it.titulo.equals(nome, ignoreCase = true) } ?: l.firstOrNull() }
        if (a == null) { _aviso.value = tr("Não achei a página de {0}.", nome); return@launch }
        abrirArtista(a)
        pronto()
    }

    private fun ligarRelogio() {
        relogio?.cancel()
        if (!_tocador.value.tocando || real) return
        relogio = viewModelScope.launch {
            var antes = System.currentTimeMillis()
            while (isActive) {
                delay(100)
                val agora = System.currentTimeMillis()
                val passo = agora - antes
                antes = agora
                val e = _tocador.value
                val musica = e.atual ?: break
                if (musica.tocavel) break
                if (e.timerFimMs != null && agora >= e.timerFimMs) {
                    _tocador.update { it.copy(tocando = false, timerFimMs = null) }
                    break
                }
                val nova = e.posicaoMs + passo
                if (nova < musica.duracaoMs) _tocador.update { it.copy(posicaoMs = nova) }
                else when {
                    e.repetir == Repetir.Uma -> _tocador.update { it.copy(posicaoMs = 0) }
                    e.indice == e.fila.lastIndex && e.repetir == Repetir.Nao && !e.aleatorio -> {
                        _tocador.update { it.copy(tocando = false, posicaoMs = 0, indice = 0) }
                        break
                    }
                    else -> proxima()
                }
            }
        }
    }

    override fun onCleared() {
        desligarClipe()
        fecharAudicao()
        controle?.release()
        super.onCleared()
    }
}

private fun MediaItem.paraMusica(): Musica = Musica(
    id = mediaId,
    titulo = mediaMetadata.title?.toString().orEmpty(),
    artista = mediaMetadata.artist?.toString().orEmpty(),
    capa = 0,
    duracaoMs = 0,
    videoId = mediaId.takeUnless { it.startsWith("local:") },
    capaUrl = mediaMetadata.artworkUri?.toString(),
    // O controller nem sempre recebe a URI; a do aparelho sai do próprio id.
    arquivo = localConfiguration?.uri?.takeIf { it.scheme != FonteYt.ESQUEMA }?.toString()
        ?: mediaId.removePrefix("local:").takeIf { mediaId.startsWith("local:") }?.let { "content://media/external/audio/media/$it" },
)

/** A fila de rádio se reconhece pelo nome da origem, em português, inglês ou espanhol (o idioma pode ter mudado no meio). */
private fun ehRadio(origem: String) = origem.startsWith("Rádio") || origem.startsWith("Radio")
