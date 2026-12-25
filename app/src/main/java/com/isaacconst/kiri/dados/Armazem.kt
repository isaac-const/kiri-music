package com.isaacconst.kiri.dados

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/** Guarda em arquivos JSON as playlists do app, as baixadas, as tocadas e buscas recentes e a última fila. */
object Armazem {
    private lateinit var pasta: File
    private val _playlists = MutableStateFlow<List<PlaylistApp>>(emptyList())
    val playlists = _playlists.asStateFlow()
    private val _baixadas = MutableStateFlow<List<Musica>>(emptyList())
    val baixadas = _baixadas.asStateFlow()
    private val _recentes = MutableStateFlow<List<Musica>>(emptyList())
    val recentes = _recentes.asStateFlow()
    private val _buscas = MutableStateFlow<List<String>>(emptyList())
    val buscas = _buscas.asStateFlow()

    /** Uma vez que a música foi ouvida: quando começou e quanto tempo tocou. */
    data class Audicao(val musica: Musica, val em: Long, val ouvidoMs: Long)
    private val _historico = MutableStateFlow<List<Audicao>>(emptyList())
    /** Mais recente primeiro, até 3000. */
    val historico = _historico.asStateFlow()

    private val _curtidas = MutableStateFlow<List<Musica>>(emptyList())
    /** Curtidas feitas sem conta (ou em músicas do aparelho): só existem aqui. A mais nova primeiro. */
    val curtidas = _curtidas.asStateFlow()

    suspend fun curtir(m: Musica, sim: Boolean) {
        val antes = _curtidas.value
        _curtidas.update { l -> l.filter { it.id != m.id }.let { if (sim) listOf(m.copy(letra = emptyList())) + it else it } }
        if (_curtidas.value != antes) salvarCurtidas()
    }

    private suspend fun salvarCurtidas() = escrever("curtidas.json", _curtidas.value.map(::paraJson))

    /** A fila que tocava quando o app foi fechado. */
    data class FilaSalva(val musicas: List<Musica>, val indice: Int, val posicaoMs: Long, val origem: String, val automaticas: List<String> = emptyList())

    private val trava = Mutex()
    private var iniciado = false

    /** Lê os arquivos uma vez só: o app e o serviço do tocador (aberto sozinho pelo carro) chamam. */
    suspend fun iniciar(context: Context) = trava.withLock {
        if (!iniciado) { carregar(context.applicationContext); iniciado = true }
    }

    private suspend fun carregar(context: Context) = withContext(Dispatchers.IO) {
        pasta = context.filesDir
        _playlists.value = ler("playlists.json") { o ->
            PlaylistApp(o.getString("id"), o.getString("nome"), musicas(o.getJSONArray("musicas")), runCatching { Origem.valueOf(o.getString("origem")) }.getOrDefault(Origem.NoApp))
        }
        // Só valem arquivos inteiros; vazios (de um download cortado) e restos ".part" são apagados.
        val lidas = ler("baixadas.json") { paraMusica(it) }
        val boas = lidas.filter { m -> m.arquivo?.let { File(it).length() > 32_768 } == true }
        _baixadas.value = boas
        val pasta = File(context.filesDir, "baixadas")
        val usados = boas.mapNotNull { it.videoId }.toSet()
        pasta.listFiles()?.forEach { f -> if (f.name.endsWith(".part") || f.name.substringBefore('.') !in usados) f.delete() }
        if (boas.size != lidas.size) salvarBaixadas()
        _recentes.value = ler("recentes.json") { paraMusica(it) }
        _curtidas.value = ler("curtidas.json") { paraMusica(it) }
        _buscas.value = ler("buscas.json") { it.getString("q") }
        _historico.value = ler("historico.json") { Audicao(paraMusica(it), it.getLong("em"), it.optLong("ouvidoMs")) }
    }

    /** Cria ou atualiza a audição que começou em [em] (o tempo ouvido cresce enquanto toca). */
    suspend fun registrarAudicao(m: Musica, em: Long, ouvidoMs: Long, gravar: Boolean) {
        if (!m.tocavel) return
        _historico.update { l ->
            val i = l.indexOfFirst { it.em == em && it.musica.id == m.id }
            if (i >= 0) l.toMutableList().also { it[i] = it[i].copy(ouvidoMs = ouvidoMs) }
            else (listOf(Audicao(m.copy(letra = emptyList()), em, ouvidoMs)) + l).take(3000)
        }
        if (gravar) salvarHistorico()
    }

    suspend fun removerAudicao(a: Audicao) {
        _historico.update { l -> l.filterNot { it.em == a.em && it.musica.id == a.musica.id } }
        salvarHistorico()
    }

    suspend fun limparHistorico() {
        _historico.value = emptyList()
        salvarHistorico()
    }

    private suspend fun salvarHistorico() = escrever("historico.json", _historico.value.map { a ->
        paraJson(a.musica).put("em", a.em).put("ouvidoMs", a.ouvidoMs)
    })

    /** Tudo o que o usuário criou no app, para o backup. */
    fun exportar(): JSONObject = JSONObject()
        .put("playlists", JSONArray(_playlists.value.map { p ->
            JSONObject().put("id", p.id).put("nome", p.nome).put("origem", p.origem.name).put("musicas", JSONArray(p.musicas.map(::paraJson)))
        }))
        .put("recentes", JSONArray(_recentes.value.map(::paraJson)))
        .put("curtidas", JSONArray(_curtidas.value.map(::paraJson)))
        .put("buscas", JSONArray(_buscas.value))
        .put("historico", JSONArray(_historico.value.map { a -> paraJson(a.musica).put("em", a.em).put("ouvidoMs", a.ouvidoMs) }))

    /** Junta o backup ao que já existe: playlists com o mesmo id são trocadas, o histórico é somado. */
    suspend fun importar(o: JSONObject): Int {
        fun lista(nome: String) = o.optJSONArray(nome) ?: JSONArray()
        val pls = lista("playlists").let { a -> (0 until a.length()).mapNotNull { i ->
            runCatching { a.getJSONObject(i).let { x -> PlaylistApp(x.getString("id"), x.getString("nome"), musicas(x.getJSONArray("musicas")),
                runCatching { Origem.valueOf(x.getString("origem")) }.getOrDefault(Origem.NoApp)) } }.getOrNull()
        } }
        _playlists.update { atuais -> atuais.filter { p -> pls.none { it.id == p.id } } + pls }
        salvarPlaylists()
        val curtidas = musicas(lista("curtidas"))
        _curtidas.update { atuais -> (atuais + curtidas).distinctBy { it.id } }
        salvarCurtidas()
        val hist = lista("historico").let { a -> (0 until a.length()).mapNotNull { i ->
            runCatching { a.getJSONObject(i).let { x -> Audicao(paraMusica(x), x.getLong("em"), x.optLong("ouvidoMs")) } }.getOrNull()
        } }
        _historico.update { l -> (l + hist).distinctBy { it.musica.id + "@" + it.em }.sortedByDescending { it.em }.take(3000) }
        salvarHistorico()
        if (_recentes.value.isEmpty()) {
            _recentes.value = musicas(lista("recentes")).take(30)
            escrever("recentes.json", _recentes.value.map(::paraJson))
        }
        val bs = lista("buscas").let { a -> (0 until a.length()).map { a.getString(it) } }
        _buscas.update { (it + bs).distinct().take(10) }
        escrever("buscas.json", _buscas.value.map { JSONObject().put("q", it) })
        return pls.size
    }

    fun filaSalva(): FilaSalva? = runCatching {
        val o = JSONObject(File(pasta, "fila.json").readText())
        FilaSalva(
            musicas(o.getJSONArray("musicas")), o.getInt("indice"), o.getLong("posicaoMs"), o.optString("origem"),
            o.optJSONArray("automaticas")?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty(),
        )
    }.getOrNull()?.takeIf { it.musicas.isNotEmpty() }

    suspend fun salvarFila(f: FilaSalva) = withContext(Dispatchers.IO) {
        // Guarda no máximo 200 músicas em volta da atual, para o arquivo não crescer com rádios longos.
        val ini = (f.indice - 50).coerceAtLeast(0)
        val parte = f.musicas.subList(ini, (ini + 200).coerceAtMost(f.musicas.size))
        val o = JSONObject().put("indice", f.indice - ini).put("posicaoMs", f.posicaoMs).put("origem", f.origem)
            .put("musicas", JSONArray(parte.map(::paraJson))).put("automaticas", JSONArray(f.automaticas))
        val tmp = File(pasta, "fila.json.tmp")
        tmp.writeText(o.toString())
        tmp.renameTo(File(pasta, "fila.json"))
    }

    /** Apaga a fila guardada: ao fechar o mini player, o app abre sem música nenhuma. */
    suspend fun limparFila() = withContext(Dispatchers.IO) {
        File(pasta, "fila.json").delete()
        File(pasta, "fila.json.tmp").delete()
    }

    suspend fun registrarTocada(m: Musica) {
        if (!m.tocavel || _recentes.value.firstOrNull()?.id == m.id) return
        _recentes.update { l -> (listOf(m.copy(letra = emptyList())) + l.filter { it.id != m.id }).take(30) }
        escrever("recentes.json", _recentes.value.map(::paraJson))
    }

    suspend fun registrarBusca(q: String) {
        val t = q.trim().takeIf { it.length >= 2 } ?: return
        _buscas.update { l -> (listOf(t) + l.filter { !it.equals(t, ignoreCase = true) }).take(10) }
        escrever("buscas.json", _buscas.value.map { JSONObject().put("q", it) })
    }

    suspend fun limparBuscas() {
        _buscas.value = emptyList()
        escrever("buscas.json", emptyList())
    }

    suspend fun esquecerBusca(q: String) {
        _buscas.update { l -> l - q }
        escrever("buscas.json", _buscas.value.map { JSONObject().put("q", it) })
    }

    fun baixada(videoId: String?): Musica? = videoId?.let { v -> _baixadas.value.firstOrNull { it.videoId == v } }

    suspend fun criarPlaylist(nome: String, musicas: List<Musica> = emptyList(), origem: Origem = Origem.NoApp): PlaylistApp {
        val p = PlaylistApp("app:" + UUID.randomUUID(), nome, musicas.map { it.copy(letra = emptyList()) }, origem)
        _playlists.update { it + p }
        salvarPlaylists()
        return p
    }

    /** Adiciona as que ainda não estão na playlist; devolve quantas entraram. */
    suspend fun adicionar(playlistId: String, ms: List<Musica>): Int {
        var novas = 0
        _playlists.update { l ->
            l.map { p ->
                if (p.id != playlistId) p
                else {
                    val ja = p.musicas.map { it.id }.toSet()
                    val add = ms.filter { it.id !in ja }.distinctBy { it.id }.map { it.copy(letra = emptyList()) }
                    novas = add.size
                    p.copy(musicas = p.musicas + add)
                }
            }
        }
        if (novas > 0) salvarPlaylists()
        return novas
    }

    suspend fun removerDaPlaylist(playlistId: String, ids: Set<String>) {
        _playlists.update { l -> l.map { if (it.id == playlistId) it.copy(musicas = it.musicas.filter { x -> x.id !in ids }) else it } }
        salvarPlaylists()
    }

    suspend fun renomear(playlistId: String, nome: String) {
        _playlists.update { l -> l.map { if (it.id == playlistId) it.copy(nome = nome) else it } }
        salvarPlaylists()
    }

    suspend fun apagarPlaylist(id: String) {
        _playlists.update { l -> l.filter { it.id != id } }
        salvarPlaylists()
    }

    suspend fun registrarBaixada(m: Musica) {
        _baixadas.update { l -> listOf(m) + l.filter { it.id != m.id } }
        salvarBaixadas()
    }

    suspend fun esquecerBaixada(id: String) {
        _baixadas.update { l -> l.filter { it.id != id } }
        salvarBaixadas()
    }

    private suspend fun salvarPlaylists() = escrever("playlists.json", _playlists.value.map { p ->
        JSONObject().put("id", p.id).put("nome", p.nome).put("origem", p.origem.name).put("musicas", JSONArray(p.musicas.map(::paraJson)))
    })

    private suspend fun salvarBaixadas() = escrever("baixadas.json", _baixadas.value.map(::paraJson))

    private fun paraJson(m: Musica) = JSONObject().put("id", m.id).put("titulo", m.titulo).put("artista", m.artista)
        .put("duracaoMs", m.duracaoMs).put("videoId", m.videoId).put("capaUrl", m.capaUrl).put("arquivo", m.arquivo)
        .put("artistas", JSONArray(m.artistas.map { JSONObject().put("n", it.nome).put("i", it.id) }))

    private fun paraMusica(o: JSONObject) = Musica(
        id = o.getString("id"), titulo = o.getString("titulo"), artista = o.optString("artista"), capa = 0,
        duracaoMs = o.optLong("duracaoMs"), videoId = o.optString("videoId").ifBlank { null }.takeIf { it != "null" },
        capaUrl = o.optString("capaUrl").ifBlank { null }.takeIf { it != "null" }, arquivo = o.optString("arquivo").ifBlank { null }.takeIf { it != "null" },
        artistas = o.optJSONArray("artistas")?.let { a ->
            (0 until a.length()).mapNotNull { k -> a.optJSONObject(k)?.let { x -> x.optString("n").takeIf { it.isNotBlank() }?.let { n -> ArtistaRef(n, x.optString("i").ifBlank { null }) } } }
        }.orEmpty(),
    )

    /** O último Início do YouTube Music: abre na hora, e o novo entra quando chegar. Só vale no mesmo idioma. */
    fun inicioSalvo(idioma: String): PaginaInicio? = runCatching {
        val o = JSONObject(File(pasta, "inicio.json").readText())
        if (o.getString("idioma") != idioma) return null
        fun <T> JSONArray.cada(ler: (JSONObject) -> T) = (0 until length()).map { ler(getJSONObject(it)) }
        fun JSONObject.texto(chave: String) = if (has(chave)) getString(chave) else null
        PaginaInicio(
            o.getJSONArray("chips").cada { ChipYt(it.getString("titulo"), it.texto("params")) },
            o.getJSONArray("secoes").cada { s ->
                SecaoYt(s.getString("titulo"), s.getJSONArray("itens").cada { i ->
                    ItemYt(TipoItem.valueOf(i.getString("tipo")), i.getString("id"), i.getString("titulo"), i.optString("subtitulo"), i.texto("capaUrl"), i.optJSONObject("musica")?.let(::paraMusica))
                }, s.texto("maisId"))
            },
        )
    }.getOrNull()

    suspend fun salvarInicio(p: PaginaInicio, idioma: String) = withContext(Dispatchers.IO) {
        val o = JSONObject().put("idioma", idioma)
            .put("chips", JSONArray(p.chips.map { JSONObject().put("titulo", it.titulo).put("params", it.params) }))
            .put("secoes", JSONArray(p.secoes.map { s ->
                JSONObject().put("titulo", s.titulo).put("maisId", s.maisId).put("itens", JSONArray(s.itens.map { i ->
                    JSONObject().put("tipo", i.tipo.name).put("id", i.id).put("titulo", i.titulo).put("subtitulo", i.subtitulo)
                        .put("capaUrl", i.capaUrl).put("musica", i.musica?.let(::paraJson))
                }))
            }))
        val tmp = File(pasta, "inicio.json.tmp")
        tmp.writeText(o.toString())
        tmp.renameTo(File(pasta, "inicio.json"))
    }

    /** Ao sair da conta, o Início dela não fica para trás. */
    fun apagarInicio() { File(pasta, "inicio.json").delete() }

    private fun musicas(a: JSONArray) = (0 until a.length()).map { paraMusica(a.getJSONObject(it)) }

    private fun <T> ler(nome: String, ler: (JSONObject) -> T): List<T> = runCatching {
        val a = JSONArray(File(pasta, nome).readText())
        (0 until a.length()).mapNotNull { runCatching { ler(a.getJSONObject(it)) }.getOrNull() }
    }.getOrDefault(emptyList())

    private suspend fun escrever(nome: String, itens: List<JSONObject>) = withContext(Dispatchers.IO) {
        val tmp = File(pasta, "$nome.tmp")
        tmp.writeText(JSONArray(itens).toString())
        tmp.renameTo(File(pasta, nome))
    }
}
