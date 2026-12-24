package com.isaacconst.kiri.yt

import com.isaacconst.kiri.idioma.tr
import android.content.Context
import android.webkit.CookieManager
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.isaacconst.kiri.dados.ArtistaRef
import com.isaacconst.kiri.dados.ContaYt
import com.isaacconst.kiri.idioma.Textos
import com.isaacconst.kiri.dados.LinhaLetra
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.dados.Origem
import com.isaacconst.kiri.dados.Playlist
import com.metrolist.innertubex.InnerTube
import com.metrolist.innertubex.bodyAsJsonObjectLimited
import com.metrolist.innertubex.models.YouTubeClient
import com.metrolist.innertubex.pages.AlbumItem
import com.metrolist.innertubex.pages.ArtistItem
import com.metrolist.innertubex.pages.PlaylistItem
import com.metrolist.innertubex.pages.YTItem
import com.metrolist.innertubex.pages.albumPage
import com.metrolist.innertubex.pages.artistPage
import com.metrolist.innertubex.pages.home
import com.metrolist.innertubex.pages.watchQueue
import com.isaacconst.kiri.dados.ChipYt
import com.isaacconst.kiri.dados.ItemYt
import com.isaacconst.kiri.dados.PaginaArtista
import com.isaacconst.kiri.dados.PaginaInicio
import com.isaacconst.kiri.dados.SecaoYt
import com.isaacconst.kiri.dados.TipoItem
import com.metrolist.innertubex.pages.SearchFilter
import com.metrolist.innertubex.pages.BrowseLink
import com.metrolist.innertubex.pages.PageContinuation
import com.metrolist.innertubex.pages.moodsAndGenres
import com.metrolist.innertubex.pages.moreSearchResults
import com.isaacconst.kiri.dados.Clima
import com.isaacconst.kiri.dados.GrupoClimas
import com.metrolist.innertubex.pages.SongItem
import com.metrolist.innertubex.pages.EpisodeItem
import com.metrolist.innertubex.pages.PodcastItem
import com.metrolist.innertubex.pages.podcastPage
import com.metrolist.innertubex.pages.browsePage
import com.metrolist.innertubex.pages.moreItems
import com.metrolist.innertubex.pages.playlistPage
import com.metrolist.innertubex.pages.searchPage
import com.metrolist.innertubex.pages.syncedLyricsForVideo
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.http.isSuccess
import com.metrolist.innertubex.models.response.CreatePlaylistResponse
import com.metrolist.innertubex.models.YouTubeLocale
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

private val Context.contaYt by preferencesDataStore("conta_yt")

/**
 * Acesso ao YouTube Music pela InnerTube (a API interna que o próprio site usa), por meio da
 * biblioteca InnerTubeX. A sessão é o cookie do login feito na tela do Google dentro do app.
 */
object Yt {
    /** A conexão e a sessão da InnerTube. Juntas num objeto para poderem ser trocadas ([renovar]). */
    private class Rede {
        /**
         * A InnerTubeX manda os corpos dos pedidos com login (conta, curtir) como objetos e espera que o
         * cliente já saiba convertê-los em JSON, como no Metrolist.
         */
        val http = HttpClient(OkHttp) {
            install(ContentNegotiation) {
                json(Json { isLenient = true; ignoreUnknownKeys = true; explicitNulls = false; encodeDefaults = true })
            }
        }

        // Títulos e seções do YouTube Music vêm no idioma do app, com o país do aparelho.
        val innerTube = InnerTube(httpClient = http).apply { locale = localeYt() }
    }

    @Volatile private var rede: Rede? = null

    private fun localeYt() = YouTubeLocale(
        gl = java.util.Locale.getDefault().country.ifBlank { "BR" },
        hl = when (Textos.atual) { "en" -> "en"; "es" -> "es"; else -> "pt-BR" },
    )

    init { Textos.aoMudar { rede?.innerTube?.locale = localeYt() } }
    @Volatile private var cookieAtual: String? = null

    @Synchronized private fun abrirRede() = rede ?: Rede().also { rede = it }

    val http: HttpClient get() = (rede ?: abrirRede()).http
    val innerTube: InnerTube get() = (rede ?: abrirRede()).innerTube

    /** Troca a conexão e a sessão guardadas na memória por novas, mantendo a conta: o que só "Forçar parada" fazia. */
    @Synchronized
    fun renovar() {
        val antiga = rede ?: return
        rede = Rede().also { nova -> cookieAtual?.let { usarCookie(it, nova.innerTube) } }
        antiga.http.close()
    }

    private val _conta = MutableStateFlow<ContaYt?>(null)
    val conta = _conta.asStateFlow()

    private val COOKIE = stringPreferencesKey("cookie")
    private val NOME = stringPreferencesKey("nome")
    private val EMAIL = stringPreferencesKey("email")
    private val FOTO = stringPreferencesKey("foto")

    /** Abre a sessão salva, se houver. */
    suspend fun iniciar(context: Context) = withContext(Dispatchers.IO) {
        val p = context.contaYt.data.first()
        val cookie = p[COOKIE]?.let(Cofre::decifrar)
        if (cookie.isNullOrBlank() || p[NOME] == null) return@withContext
        usarCookie(cookie)
        _conta.value = ContaYt(p[NOME]!!, p[EMAIL], p[FOTO])
    }

    /** Valida o cookie pedindo os dados da conta; só salva se a conta responder. */
    suspend fun entrar(context: Context, cookie: String): Result<ContaYt> = withContext(Dispatchers.IO) {
        runCatching {
            require("SAPISID" in cookie) { tr("Login incompleto") }
            usarCookie(cookie)
            val conta = lerConta() ?: error(tr("Conta não encontrada"))
            context.contaYt.edit {
                it[COOKIE] = Cofre.cifrar(cookie)
                it[NOME] = conta.nome
                conta.email?.let { e -> it[EMAIL] = e } ?: it.remove(EMAIL)
                conta.foto?.let { f -> it[FOTO] = f } ?: it.remove(FOTO)
            }
            _conta.value = conta
            conta
        }.onFailure { android.util.Log.w("KiriYt", "entrar falhou", it); esquecerCookie() }
    }

    suspend fun sair(context: Context) = withContext(Dispatchers.IO) {
        esquecerCookie()
        context.contaYt.edit { it.clear() }
        _conta.value = null
        withContext(Dispatchers.Main) { CookieManager.getInstance().removeAllCookies(null) }
    }

    private fun usarCookie(cookie: String, em: InnerTube = innerTube) {
        cookieAtual = cookie
        em.replaceSession(cookie = cookie, visitorData = null, dataSyncId = null, authUser = "0", useLoginForBrowse = true)
    }

    private fun esquecerCookie() {
        cookieAtual = null
        innerTube.replaceSession(null, null, null, "0", useLoginForBrowse = false)
    }

    private suspend fun lerConta(): ContaYt? {
        val raiz = innerTube.accountMenu(YouTubeClient.WEB_REMIX).bodyAsJsonObjectLimited(1 shl 20)
        val h = achar(raiz, "activeAccountHeaderRenderer") as? JsonObject
            ?: run { android.util.Log.w("KiriYt", "menu da conta sem cabeçalho"); return null }
        fun texto(k: String) = ((h[k] as? JsonObject)?.get("runs") as? JsonArray)
            ?.firstOrNull()?.let { (it as JsonObject)["text"] as? JsonPrimitive }?.contentOrNull
        val foto = ((h["accountPhoto"] as? JsonObject)?.get("thumbnails") as? JsonArray)
            ?.lastOrNull()?.let { (it as JsonObject)["url"] as? JsonPrimitive }?.contentOrNull
        return ContaYt(texto("accountName") ?: return null, texto("email"), foto)
    }

    private fun achar(e: JsonElement, chave: String): JsonElement? = when (e) {
        is JsonObject -> e[chave] ?: e.values.firstNotNullOfOrNull { achar(it, chave) }
        is JsonArray -> e.firstNotNullOfOrNull { achar(it, chave) }
        else -> null
    }

    /** Músicas marcadas com Gostei, página por página, até [limite]. */
    suspend fun curtidas(limite: Int = 1000): List<Musica> = musicasDaPlaylist("LM", limite)

    /** Ajuste "Esconder músicas explícitas": o ViewModel liga e desliga. Vale para o que vem do YouTube Music. */
    @Volatile var esconderExplicitas = false

    private fun List<Musica>.semExplicitas() = if (esconderExplicitas) filterNot { it.explicita } else this

    suspend fun musicasDaPlaylist(id: String, limite: Int = 1000): List<Musica> = withContext(Dispatchers.IO) {
        val pagina = innerTube.playlistPage(id, setLogin = true) ?: return@withContext emptyList()
        val itens = pagina.items.items.filterIsInstance<SongItem>().toMutableList()
        var cont = pagina.items.continuation
        while (cont != null && itens.size < limite) {
            val mais = innerTube.moreItems(cont, setLogin = true)
            val novas = mais.items.filterIsInstance<SongItem>()
            if (novas.isEmpty()) break
            itens += novas
            cont = mais.continuation
        }
        itens.map { it.paraMusica() }.semExplicitas()
    }

    /** Nome e capa de uma playlist aberta por link. */
    suspend fun infoPlaylist(id: String): Pair<String, String?>? = withContext(Dispatchers.IO) {
        innerTube.playlistPage(id, setLogin = true)?.playlist?.let { it.title to it.thumbnail?.let(::capaGrande) }
    }

    /** Playlists salvas na biblioteca da conta (as criadas e as seguidas). */
    suspend fun playlists(): List<Playlist> = withContext(Dispatchers.IO) {
        innerTube.browsePage("FEmusic_liked_playlists", setLogin = true).sections.flatMap { it.items }
            .filterIsInstance<PlaylistItem>()
            .filter { it.playlistId != "LM" && it.playlistId != "SE" }
            .map { Playlist(it.title, it.subtitle ?: it.author?.name.orEmpty(), 0, Origem.YtMusic, 0, id = it.playlistId, capaUrl = it.thumbnail?.let(::capaGrande), autor = it.author?.name) }
    }

    /** Cria uma playlist na conta e põe nela as músicas (os ids dos vídeos); devolve o id da nova playlist. */
    suspend fun criarPlaylist(nome: String, videoIds: List<String>): String = withContext(Dispatchers.IO) {
        val resposta = innerTube.createPlaylist(YouTubeClient.WEB_REMIX, nome)
        check(resposta.status.isSuccess()) { tr("O YouTube Music recusou criar a playlist ({0})", resposta.status.value) }
        val id = resposta.body<CreatePlaylistResponse>().playlistId
        adicionarAPlaylist(id, videoIds)
        id
    }

    /** Põe músicas numa playlist da conta, uma por vez (a biblioteca só aceita um vídeo por pedido). */
    suspend fun adicionarAPlaylist(playlistId: String, videoIds: List<String>) = withContext(Dispatchers.IO) {
        videoIds.forEach { v ->
            val r = innerTube.addToPlaylist(YouTubeClient.WEB_REMIX, playlistId, v)
            check(r.status.isSuccess()) { tr("O YouTube Music recusou adicionar ({0})", r.status.value) }
        }
    }

    /**
     * Tira músicas de uma playlist da conta. Cada item é (id do vídeo, id da música dentro da playlist).
     * Devolve os ids dos vídeos que saíram, para quem chamou atualizar a tela mesmo se algum falhar.
     */
    suspend fun removerDaPlaylist(playlistId: String, itens: List<Pair<String, String>>): List<String> = withContext(Dispatchers.IO) {
        val tiradas = mutableListOf<String>()
        for ((video, set) in itens) {
            val r = runCatching { innerTube.removePlaylistSong(YouTubeClient.WEB_REMIX, playlistId, video, set) }.getOrNull()
            if (r != null && r.status.isSuccess()) tiradas += video else break
        }
        tiradas
    }

    suspend fun apagarPlaylist(playlistId: String) = withContext(Dispatchers.IO) {
        val r = innerTube.deletePlaylist(YouTubeClient.WEB_REMIX, playlistId)
        check(r.status.isSuccess()) { tr("O YouTube Music recusou apagar ({0})", r.status.value) }
    }

    suspend fun renomearPlaylist(playlistId: String, nome: String) = withContext(Dispatchers.IO) {
        val r = innerTube.renamePlaylist(YouTubeClient.WEB_REMIX, playlistId, nome)
        check(r.status.isSuccess()) { tr("O YouTube Music recusou renomear ({0})", r.status.value) }
    }

    /** Artistas e álbuns que combinam com a busca (até 10 de cada). */
    suspend fun buscarItens(termo: String, filtro: SearchFilter): List<ItemYt> = withContext(Dispatchers.IO) {
        innerTube.searchPage(termo, filtro).items.mapNotNull { it.paraItem() }.take(10)
    }

    /** Uma página de resultados com um filtro; [mais] busca a próxima página. */
    suspend fun buscarPagina(termo: String, filtro: SearchFilter): Pair<List<ItemYt>, PageContinuation?> = withContext(Dispatchers.IO) {
        val p = innerTube.searchPage(termo, filtro)
        p.items.mapNotNull { it.paraItem() } to p.continuation
    }

    /**
     * O "melhor resultado" da busca, como no YouTube Music: o cartão do topo (artista, álbum, música ou playlist)
     * e as músicas que vêm dentro dele.
     */
    suspend fun melhorResultado(termo: String): Pair<ItemYt, List<Musica>>? = withContext(Dispatchers.IO) {
        val topo = innerTube.searchPage(termo).sections.firstOrNull() ?: return@withContext null
        val itens = topo.items.mapNotNull { it.paraItem() }
        // O cartão do topo tem o nome do resultado como título da seção; as outras seções são listas soltas.
        val cartao = itens.firstOrNull()?.takeIf { it.titulo == topo.title } ?: return@withContext null
        // As músicas dentro do cartão de um artista não trazem o nome dele (só o texto "Música • 4:22").
        val musicas = itens.drop(1).mapNotNull { it.musica }.map { m -> if (m.artista.isBlank() && cartao.tipo == TipoItem.Artista) m.copy(artista = cartao.titulo) else m }
        cartao to musicas
    }

    /** Episódios de um podcast. */
    suspend fun podcast(browseId: String): Pair<ItemYt, List<Musica>>? = withContext(Dispatchers.IO) {
        val p = innerTube.podcastPage(browseId) ?: return@withContext null
        val capa = p.podcast.thumbnail?.let(::capaGrande)
        val autor = p.podcast.author?.name.orEmpty()
        ItemYt(TipoItem.Podcast, p.podcast.id, p.podcast.title, autor, capa) to
            p.episodes.items.map { e -> e.paraMusica().let { m -> m.copy(capaUrl = m.capaUrl ?: capa, artista = m.artista.ifBlank { autor }) } }
    }

    suspend fun mais(c: PageContinuation): Pair<List<ItemYt>, PageContinuation?> = withContext(Dispatchers.IO) {
        val p = innerTube.moreSearchResults(c)
        p.items.mapNotNull { it.paraItem() } to p.continuation
    }

    /** Sugestões do YouTube Music enquanto a pessoa digita. */
    suspend fun sugestoes(termo: String): List<String> = withContext(Dispatchers.IO) {
        val raiz = innerTube.getSearchSuggestions(YouTubeClient.WEB_REMIX, termo, false).bodyAsJsonObjectLimited(1 shl 20)
        val saida = mutableListOf<String>()
        fun varrer(e: JsonElement) {
            when (e) {
                is JsonObject -> {
                    val r = e["searchSuggestionRenderer"] as? JsonObject
                    if (r != null) {
                        val runs = ((r["suggestion"] as? JsonObject)?.get("runs") as? JsonArray).orEmpty()
                        runs.joinToString("") { ((it as? JsonObject)?.get("text") as? JsonPrimitive)?.contentOrNull.orEmpty() }
                            .takeIf { it.isNotBlank() }?.let(saida::add)
                    } else e.values.forEach(::varrer)
                }
                is JsonArray -> e.forEach(::varrer)
                else -> {}
            }
        }
        varrer(raiz)
        saida.distinct().take(8)
    }

    /** Climas e gêneros do YouTube Music, agrupados como no site. */
    suspend fun climas(): List<GrupoClimas> = withContext(Dispatchers.IO) {
        innerTube.moodsAndGenres().sections.mapNotNull { s ->
            s.items.filterIsInstance<BrowseLink>().map { Clima(it.title, it.id, it.params, it.color) }
                .takeIf { it.isNotEmpty() }?.let { GrupoClimas(s.title.orEmpty(), it) }
        }
    }

    /** Página de um clima ou gênero: playlists, músicas e artistas em seções. */
    suspend fun categoria(c: Clima): List<SecaoYt> = withContext(Dispatchers.IO) {
        innerTube.browsePage(c.id, c.params, false).sections.mapNotNull { s ->
            s.items.mapNotNull { it.paraItem() }.takeIf { it.isNotEmpty() }?.let { SecaoYt(s.title.orEmpty(), it) }
        }
    }

    suspend fun buscar(termo: String): List<Musica> = withContext(Dispatchers.IO) {
        innerTube.searchPage(termo, SearchFilter.SONGS).items.filterIsInstance<SongItem>().map { it.paraMusica() }.semExplicitas()
    }

    /** Letra sincronizada linha a linha, quando o YouTube Music tem. */
    suspend fun letra(videoId: String): List<LinhaLetra> = withContext(Dispatchers.IO) {
        innerTube.syncedLyricsForVideo(videoId)?.lines.orEmpty()
            .filter { it.text.isNotBlank() }
            .map { LinhaLetra(it.startMillis, it.text, "", "") }
    }

    // ---------- Início, álbuns, artistas e rádio ----------

    suspend fun inicio(params: String? = null): PaginaInicio = withContext(Dispatchers.IO) {
        val p = innerTube.home(params)
        PaginaInicio(
            chips = p.chips.map { ChipYt(it.title, it.params) },
            secoes = p.sections.mapNotNull { s -> s.items.mapNotNull { it.paraItem() }.takeIf { it.isNotEmpty() }?.let { SecaoYt(s.title.orEmpty(), it) } },
        )
    }

    /** Álbum: devolve título, artista e ano, capa e as músicas (que herdam a capa do álbum). */
    suspend fun album(browseId: String): Triple<ItemYt, List<Musica>, List<SecaoYt>>? = withContext(Dispatchers.IO) {
        val p = innerTube.albumPage(browseId) ?: return@withContext null
        val capa = p.album.thumbnail?.let(::capaGrande)
        val item = p.album.paraItem()!!
        // Na página do álbum, o lugar do artista traz o número de reproduções: usa o artista do álbum.
        val artistas = p.album.artists.joinToString(", ") { it.name }
        val refs = p.album.artists.map { ArtistaRef(it.name, it.id) }
        val musicas = p.songs.map { it.paraMusica().let { m -> m.copy(capaUrl = m.capaUrl ?: capa, artista = artistas.ifBlank { m.artista }, artistas = refs.ifEmpty { m.artistas }) } }.semExplicitas()
        Triple(item, musicas, p.sections.mapNotNull { s -> s.items.mapNotNull { it.paraItem() }.takeIf { it.isNotEmpty() }?.let { SecaoYt(s.title.orEmpty(), it) } })
    }

    suspend fun artista(browseId: String): PaginaArtista? = withContext(Dispatchers.IO) {
        val p = innerTube.artistPage(browseId) ?: return@withContext null
        PaginaArtista(
            p.artist.title, p.artist.thumbnail?.let(::capaGrande), p.subscriberCountText,
            p.sections.mapNotNull { s -> s.items.mapNotNull { it.paraItem() }.takeIf { it.isNotEmpty() }?.let { SecaoYt(s.title.orEmpty(), it, s.more?.id) } },
        )
    }

    /** Rádio a partir de uma música: a fila automática que o YouTube Music monta. */
    suspend fun radio(videoId: String): List<Musica> = withContext(Dispatchers.IO) {
        innerTube.watchQueue(videoId = videoId, playlistId = "RDAMVM$videoId").items.items.map { it.paraMusica() }.semExplicitas()
    }

    suspend fun albunsSalvos(): List<ItemYt> = withContext(Dispatchers.IO) {
        innerTube.browsePage("FEmusic_liked_albums", setLogin = true).sections.flatMap { it.items }.mapNotNull { it.paraItem() }
    }

    suspend fun artistasSalvos(): List<ItemYt> = withContext(Dispatchers.IO) {
        innerTube.browsePage("FEmusic_library_corpus_track_artists", setLogin = true).sections.flatMap { it.items }.mapNotNull { it.paraItem() }
    }

    /** Marca ou desmarca "Gostei" na conta do YouTube Music. */
    suspend fun curtir(videoId: String, sim: Boolean) = withContext(Dispatchers.IO) {
        if (sim) innerTube.likeVideo(YouTubeClient.WEB_REMIX, videoId) else innerTube.unlikeVideo(YouTubeClient.WEB_REMIX, videoId)
    }

    private fun YTItem.paraItem(): ItemYt? = when (this) {
        is SongItem -> if (explicit && esconderExplicitas) null else ItemYt(TipoItem.Musica, id, title, artists.joinToString(", ") { it.name }, thumbnail?.let(::capaGrande), paraMusica())
        is AlbumItem -> ItemYt(TipoItem.Album, id, title, listOfNotNull(artists.joinToString(", ") { it.name }.ifBlank { null }, year?.toString()).joinToString(" · "), thumbnail?.let(::capaGrande))
        is PlaylistItem -> ItemYt(TipoItem.Playlist, playlistId, title, subtitle ?: author?.name.orEmpty(), thumbnail?.let(::capaGrande))
        is ArtistItem -> ItemYt(TipoItem.Artista, id, title, subtitle.orEmpty(), thumbnail?.let(::capaGrande))
        is PodcastItem -> ItemYt(TipoItem.Podcast, id, title, author?.name.orEmpty(), thumbnail?.let(::capaGrande))
        // Episódio toca como uma música: o "artista" é o podcast e o subtítulo traz a data.
        is EpisodeItem -> paraMusica().let { m -> ItemYt(TipoItem.Musica, id, title, listOfNotNull(m.artista.ifBlank { null }, subtitle).joinToString(" · "), thumbnail?.let(::capaGrande), m) }
        else -> null
    }

    private fun EpisodeItem.paraMusica() = Musica(
        id = id,
        titulo = title,
        artista = author?.name.orEmpty(),
        capa = 0,
        duracaoMs = (durationSeconds ?: 0) * 1000L,
        videoId = id,
        capaUrl = thumbnail?.let(::capaGrande),
        artistas = listOfNotNull(author?.let { ArtistaRef(it.name, it.id) }),
    )

    private fun SongItem.paraMusica() = Musica(
        id = id,
        titulo = title,
        artista = artists.joinToString(", ") { it.name },
        capa = 0,
        duracaoMs = (durationSeconds ?: 0) * 1000L,
        videoId = id,
        capaUrl = thumbnail?.let(::capaGrande),
        artistas = artists.map { ArtistaRef(it.name, it.id) },
        explicita = explicit,
        setVideoId = playlistSetVideoId,
    )

    /** As miniaturas vêm pequenas (60 px); o próprio servidor entrega maior se pedir. */
    fun capaGrande(url: String): String =
        url.replace(Regex("=w\\d+-h\\d+"), "=w544-h544").replace(Regex("=s\\d+"), "=s544")
}
