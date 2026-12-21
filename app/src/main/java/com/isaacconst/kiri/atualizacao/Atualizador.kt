package com.isaacconst.kiri.atualizacao

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import com.isaacconst.kiri.BuildConfig
import com.isaacconst.kiri.yt.Cofre
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Uma versão publicada como release no GitHub, com o APK anexado. */
data class VersaoNova(val nome: String, val notas: String, val tamanho: Long, val urlApk: String, val sha256: String?)

sealed interface EstadoAtualizacao {
    data object Ocioso : EstadoAtualizacao
    data object Procurando : EstadoAtualizacao
    data object EmDia : EstadoAtualizacao
    data class Disponivel(val versao: VersaoNova, val aviso: String? = null) : EstadoAtualizacao
    data class Baixando(val versao: VersaoNova, val progresso: Float) : EstadoAtualizacao
    /** O APK está pronto e o Android pede a confirmação da instalação. */
    data class Instalando(val versao: VersaoNova) : EstadoAtualizacao
    /** O Android precisa que o Kiri possa instalar apps. */
    data class SemPermissao(val versao: VersaoNova) : EstadoAtualizacao
    data class Erro(val texto: String, val versao: VersaoNova? = null) : EstadoAtualizacao
}

/**
 * Atualização pelo próprio app: lê o último release do GitHub, baixa o APK e entrega ao instalador
 * do Android. Num repositório privado, usa um token de leitura guardado cifrado no aparelho.
 * O Android só aceita o APK se vier assinado com a mesma chave do app instalado.
 */
object Atualizador {
    private const val REPO = "isaac-const/kiri-music"
    private const val SEIS_HORAS = 6 * 60 * 60 * 1000L
    private val base get() = BuildConfig.API_ATUALIZACAO.trimEnd('/')

    private val _estado = MutableStateFlow<EstadoAtualizacao>(EstadoAtualizacao.Ocioso)
    val estado: StateFlow<EstadoAtualizacao> = _estado.asStateFlow()

    private val _comToken = MutableStateFlow(false)
    val comToken: StateFlow<Boolean> = _comToken.asStateFlow()

    private val _avisar = MutableStateFlow(true)
    val avisar: StateFlow<Boolean> = _avisar.asStateFlow()

    private fun prefs(c: Context) = c.getSharedPreferences("atualizacao", Context.MODE_PRIVATE)

    /** Lê o que está salvo e apaga APKs baixados antes. */
    fun iniciar(c: Context) {
        _comToken.value = !prefs(c).getString("token", null).isNullOrBlank()
        _avisar.value = prefs(c).getBoolean("avisar", true)
        File(c.cacheDir, "atualizacao").deleteRecursively()
    }

    private fun token(c: Context): String? = prefs(c).getString("token", null)?.let(Cofre::decifrar)?.takeIf { it.isNotBlank() }

    fun salvarToken(c: Context, texto: String) {
        val t = texto.trim()
        if (t.isEmpty()) return
        prefs(c).edit().putString("token", Cofre.cifrar(t)).apply()
        _comToken.value = true
    }

    fun removerToken(c: Context) {
        prefs(c).edit().remove("token").apply()
        _comToken.value = false
    }

    fun mudarAvisar(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean("avisar", v).apply()
        _avisar.value = v
    }

    fun versaoInstalada(c: Context): String =
        runCatching { c.packageManager.getPackageInfo(c.packageName, 0).versionName }.getOrNull().orEmpty()

    /** Procura sozinho ao abrir o app, no máximo a cada 6 horas e só se o aviso estiver ligado. */
    suspend fun procurarSePreciso(c: Context) {
        if (!_avisar.value) return
        if (System.currentTimeMillis() - prefs(c).getLong("ultima", 0L) < SEIS_HORAS) return
        procurar(c, manual = false)
    }

    /** Pergunta ao GitHub pelo último release. Na busca automática, erros ficam em silêncio. */
    suspend fun procurar(c: Context, manual: Boolean) = withContext(Dispatchers.IO) {
        when (_estado.value) {
            is EstadoAtualizacao.Procurando, is EstadoAtualizacao.Baixando, is EstadoAtualizacao.Instalando -> return@withContext
            else -> {}
        }
        if (manual) _estado.value = EstadoAtualizacao.Procurando
        prefs(c).edit().putLong("ultima", System.currentTimeMillis()).apply()
        val tem = token(c) != null
        try {
            val con = abrir("$base/repos/$REPO/releases/latest", token(c), "application/vnd.github+json")
            try {
                val codigo = con.responseCode
                if (codigo !in 200..299) {
                    if (manual) _estado.value = EstadoAtualizacao.Erro(erroDaApi(codigo, tem))
                    return@withContext
                }
                val corpo = con.inputStream.bufferedReader().use { it.readText() }
                _estado.value = interpretar(c, JSONObject(corpo), manual)
            } finally {
                con.disconnect()
            }
        } catch (e: Exception) {
            if (manual) _estado.value = EstadoAtualizacao.Erro(if (e is IOException) "Sem conexão com o GitHub." else "Não deu para ler a resposta do GitHub.")
        }
    }

    private fun erroDaApi(codigo: Int, comToken: Boolean) = when (codigo) {
        401 -> "O token foi recusado. Ele pode ter expirado: crie outro e cole de novo."
        403 -> "O GitHub recusou o pedido. Se o token tem permissão de leitura, tente de novo mais tarde."
        404 -> if (comToken) "Não achei nenhum release. Confira se o token dá leitura ao repositório kiri-music."
        else "Não achei nenhum release. Se o repositório for privado, cole um token de leitura abaixo."
        else -> "O GitHub respondeu com erro ($codigo)."
    }

    private fun interpretar(c: Context, j: JSONObject, manual: Boolean): EstadoAtualizacao {
        val nome = j.optString("tag_name").removePrefix("v").removePrefix("V").trim()
        if (nome.isEmpty()) return if (manual) EstadoAtualizacao.Erro("O release não tem versão.") else EstadoAtualizacao.Ocioso
        if (!ehMaior(nome, versaoInstalada(c))) return EstadoAtualizacao.EmDia
        val assets = j.optJSONArray("assets")
        val apk = (0 until (assets?.length() ?: 0)).map { assets!!.getJSONObject(it) }.firstOrNull { it.optString("name").endsWith(".apk") }
            ?: return if (manual) EstadoAtualizacao.Erro("A versão $nome não tem um APK anexado.") else EstadoAtualizacao.Ocioso
        val digest = apk.optString("digest").takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:")
        return EstadoAtualizacao.Disponivel(VersaoNova(nome, j.optString("body").trim(), apk.optLong("size"), apk.getString("url"), digest))
    }

    /** Compara versões do tipo 0.9.1: números separados por ponto, ignorando sufixos como -beta. */
    internal fun ehMaior(nova: String, atual: String): Boolean {
        fun partes(v: String) = v.substringBefore('-').split('.').map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val a = partes(nova); val b = partes(atual)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    private fun abrir(url: String, token: String?, aceita: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = 30_000
            instanceFollowRedirects = false
            setRequestProperty("Accept", aceita)
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "Kiri-Music-App")
            if (token != null) setRequestProperty("Authorization", "Bearer $token")
        }

    /** Baixa o APK, confere e entrega ao instalador do Android. */
    suspend fun baixarEInstalar(c: Context, v: VersaoNova) = withContext(Dispatchers.IO) {
        if (_estado.value is EstadoAtualizacao.Baixando) return@withContext
        if (!c.packageManager.canRequestPackageInstalls()) { _estado.value = EstadoAtualizacao.SemPermissao(v); return@withContext }
        _estado.value = EstadoAtualizacao.Baixando(v, 0f)
        try {
            val pasta = File(c.cacheDir, "atualizacao").apply { deleteRecursively(); mkdirs() }
            val apk = File(pasta, "kiri-${v.nome}.apk")
            baixar(c, v, apk)
            conferir(c, v, apk)
            instalar(c, v, apk)
        } catch (e: Exception) {
            File(c.cacheDir, "atualizacao").deleteRecursively()
            _estado.value = EstadoAtualizacao.Erro(
                when (e) {
                    is IOException -> "O download falhou: ${e.message ?: "sem conexão"}."
                    else -> e.message ?: "Não deu para atualizar."
                },
                v,
            )
        }
    }

    /** O GitHub manda o arquivo por um redirecionamento: o token vai só ao primeiro endereço. */
    private fun baixar(c: Context, v: VersaoNova, destino: File) {
        var url = v.urlApk
        var token = token(c)
        var con: HttpURLConnection
        var saltos = 0
        while (true) {
            con = abrir(url, token, "application/octet-stream")
            if (con.responseCode in 300..399 && saltos++ < 4) {
                val para = con.getHeaderField("Location") ?: throw IOException("redirecionamento sem destino")
                con.disconnect()
                url = URL(URL(url), para).toString()
                token = null
                continue
            }
            break
        }
        try {
            if (con.responseCode !in 200..299) throw IOException(erroDaApi(con.responseCode, token(c) != null))
            val total = con.contentLengthLong.takeIf { it > 0 } ?: v.tamanho
            var feitos = 0L
            con.inputStream.use { ent ->
                destino.outputStream().use { sai ->
                    val buf = ByteArray(64 * 1024)
                    var ultimo = 0f
                    while (true) {
                        val n = ent.read(buf)
                        if (n < 0) break
                        sai.write(buf, 0, n)
                        feitos += n
                        if (total > 0) {
                            val p = (feitos.toFloat() / total).coerceIn(0f, 1f)
                            if (p - ultimo >= .01f) { ultimo = p; _estado.update { if (it is EstadoAtualizacao.Baixando) it.copy(progresso = p) else it } }
                        }
                    }
                    sai.flush()
                }
            }
        } finally {
            con.disconnect()
        }
    }

    /** Tamanho, SHA-256 do release, pacote, assinatura e número da versão: tudo antes de abrir o instalador. */
    private fun conferir(c: Context, v: VersaoNova, apk: File) {
        if (v.tamanho > 0 && apk.length() != v.tamanho) throw IOException("o arquivo veio incompleto")
        v.sha256?.let { esperado ->
            val md = MessageDigest.getInstance("SHA-256")
            apk.inputStream().use { ent -> val b = ByteArray(64 * 1024); while (true) { val n = ent.read(b); if (n < 0) break; md.update(b, 0, n) } }
            val obtido = md.digest().joinToString("") { "%02x".format(it) }
            if (!obtido.equals(esperado, ignoreCase = true)) throw IllegalStateException("O arquivo baixado não bate com o publicado. Tente de novo.")
        }
        val pm = c.packageManager
        val novo = pm.getPackageArchiveInfo(apk.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
            ?: throw IllegalStateException("O arquivo baixado não é um APK válido.")
        if (novo.packageName != c.packageName) throw IllegalStateException("O APK do release é de outro app.")
        val atual = pm.getPackageInfo(c.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        if (novo.longVersionCode <= atual.longVersionCode) throw IllegalStateException("O APK do release não é mais novo que o instalado.")
        val a = atual.signingInfo?.apkContentsSigners?.map { it.toCharsString() }?.toSet()
        val n = novo.signingInfo?.apkContentsSigners?.map { it.toCharsString() }?.toSet()
        if (a.isNullOrEmpty() || a != n) throw IllegalStateException("O APK foi assinado com outra chave e o Android não aceitaria a troca.")
    }

    private fun instalar(c: Context, v: VersaoNova, apk: File) {
        val instalador = c.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(c.packageName)
            if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = instalador.createSession(params)
        instalador.openSession(id).use { s ->
            apk.inputStream().use { ent -> s.openWrite("kiri.apk", 0, apk.length()).use { sai -> ent.copyTo(sai); s.fsync(sai) } }
            val intent = Intent(c, ReceptorInstalacao::class.java).setPackage(c.packageName)
            val pendente = PendingIntent.getBroadcast(c, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
            _estado.value = EstadoAtualizacao.Instalando(v)
            s.commit(pendente.intentSender)
        }
    }

    /** Chamado pelo receptor quando o Android responde sobre a instalação. */
    internal fun resultado(c: Context, status: Int, mensagem: String?) {
        val v = (_estado.value as? EstadoAtualizacao.Instalando)?.versao
        when (status) {
            PackageInstaller.STATUS_SUCCESS -> _estado.value = EstadoAtualizacao.EmDia
            PackageInstaller.STATUS_FAILURE_ABORTED ->
                _estado.value = if (v != null) EstadoAtualizacao.Disponivel(v, "Instalação cancelada.") else EstadoAtualizacao.Ocioso
            else -> _estado.value = EstadoAtualizacao.Erro("O Android não instalou: ${mensagem ?: "erro $status"}.", v)
        }
        File(c.cacheDir, "atualizacao").deleteRecursively()
    }

    /** Volta ao aviso de versão nova depois de abrir a tela de permissão. */
    fun voltarDaPermissao() {
        _estado.update { if (it is EstadoAtualizacao.SemPermissao) EstadoAtualizacao.Disponivel(it.versao) else it }
    }

    /** Sai de "instalando" quando o Android não abriu a confirmação (por exemplo, o app estava em segundo plano). */
    fun cancelarInstalacao() {
        _estado.update { if (it is EstadoAtualizacao.Instalando) EstadoAtualizacao.Disponivel(it.versao) else it }
    }

    fun limparErro() {
        _estado.update { if (it is EstadoAtualizacao.Erro) it.versao?.let { v -> EstadoAtualizacao.Disponivel(v) } ?: EstadoAtualizacao.Ocioso else it }
    }
}
