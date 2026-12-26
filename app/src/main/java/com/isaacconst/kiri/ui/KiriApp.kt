package com.isaacconst.kiri.ui

import com.isaacconst.kiri.idioma.txt
import com.isaacconst.kiri.idioma.tr
import kotlinx.coroutines.flow.first
import com.isaacconst.kiri.dados.EstiloMini
import androidx.compose.ui.unit.Dp
import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.EaseOutQuart
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.outlined.Settings
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.compose.foundation.background
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.isaacconst.kiri.KiriViewModel
import com.isaacconst.kiri.PlaylistAberta
import com.isaacconst.kiri.ui.telas.iconesDoSistema
import com.isaacconst.kiri.ui.telas.canvasNaTela
import com.isaacconst.kiri.ui.telas.AcoesPlayer
import com.isaacconst.kiri.ui.telas.TelaAparencia
import com.isaacconst.kiri.ui.telas.TelaAjustesLetras
import com.isaacconst.kiri.ui.telas.TelaBiblioteca
import com.isaacconst.kiri.ui.telas.TelaConfiguracoes
import com.isaacconst.kiri.ui.telas.TelaConta
import com.isaacconst.kiri.ui.telas.TelaExplorar
import com.isaacconst.kiri.ui.telas.TelaInicio
import com.isaacconst.kiri.ui.telas.TelaLetras
import com.isaacconst.kiri.ui.telas.TelaPlayer
import com.isaacconst.kiri.ui.telas.ClipeTelaCheia
import com.isaacconst.kiri.descobrir.ModoDescobrir
import com.isaacconst.kiri.ui.telas.TelaPlaylist
import com.isaacconst.kiri.ui.telas.FiltrosDescobrir
import com.isaacconst.kiri.ui.telas.TelaArtista
import com.isaacconst.kiri.ui.telas.TelaCategoria
import com.isaacconst.kiri.ui.telas.TelaJukebox
import com.isaacconst.kiri.ui.telas.TelaRetro
import com.isaacconst.kiri.dados.naJanelaDaRetro
import com.isaacconst.kiri.ui.telas.TelaDescobrir
import com.isaacconst.kiri.ui.telas.FolhaVoz
import com.isaacconst.kiri.ui.telas.TelaAmigo
import com.isaacconst.kiri.dados.ItemYt
import com.isaacconst.kiri.dados.TipoItem
import com.isaacconst.kiri.dados.Playlist
import com.isaacconst.kiri.atualizacao.Atualizador
import com.isaacconst.kiri.dados.Origem
import com.isaacconst.kiri.ui.telas.TelaAtualizacao
import com.isaacconst.kiri.ui.telas.haAtualizacao
import com.isaacconst.kiri.ui.telas.resumoAtualizacao
import com.isaacconst.kiri.ui.telas.TelaLogin
import com.isaacconst.kiri.ui.telas.BibliotecaLocal
import com.isaacconst.kiri.dados.ArtistaRef
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.ui.telas.TelaAdicionarMusicas
import com.isaacconst.kiri.ui.telas.TelaReproducao
import com.isaacconst.kiri.jukebox.Jukebox
import com.isaacconst.kiri.tocador.Ponte
import com.isaacconst.kiri.ui.telas.EspacoUsado
import com.isaacconst.kiri.ui.telas.TelaArmazenamento
import com.isaacconst.kiri.ui.telas.TelaBackup
import com.isaacconst.kiri.ui.telas.TelaEqualizador
import com.isaacconst.kiri.ui.telas.TelaEstatisticas
import com.isaacconst.kiri.ui.telas.TelaHistorico
import com.isaacconst.kiri.ui.telas.TelaPrivacidade
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import android.content.Context
import android.content.Intent
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember

private data class Destino(val rota: String, val nome: String, val icone: ImageVector, val iconeAtivo: ImageVector)

private val destinos = listOf(
    Destino("inicio", txt("Início"), Icons.Outlined.Home, Icons.Rounded.Home),
    Destino("explorar", txt("Explorar"), Icons.Outlined.Explore, Icons.Rounded.Explore),
    Destino("biblioteca", txt("Biblioteca"), Icons.Outlined.LibraryMusic, Icons.Rounded.LibraryMusic),
    Destino("configuracoes", txt("Ajustes"), Icons.Outlined.Settings, Icons.Rounded.Settings),
)

private const val DURACAO = 340

/** Ícone da aba, com uma bolinha quando há aviso (versão nova do app). */
@Composable
private fun IconeAba(d: Destino, ativa: Boolean, aviso: Boolean) {
    if (aviso) androidx.compose.material3.BadgedBox(badge = { androidx.compose.material3.Badge() }) { Icon(if (ativa) d.iconeAtivo else d.icone, null) }
    else Icon(if (ativa) d.iconeAtivo else d.icone, null)
}

/** Troca de abas: a tela nova desliza para o lado da aba escolhida, sem esmaecer. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.entraAba(): EnterTransition {
    val de = destinos.indexOfFirst { it.rota == initialState.destination.route }
    val para = destinos.indexOfFirst { it.rota == targetState.destination.route }
    val dir = if (para >= de) AnimatedContentTransitionScope.SlideDirection.Start else AnimatedContentTransitionScope.SlideDirection.End
    return slideIntoContainer(dir, tween(DURACAO, easing = EaseOutQuart))
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.saiAba(): ExitTransition {
    val de = destinos.indexOfFirst { it.rota == initialState.destination.route }
    val para = destinos.indexOfFirst { it.rota == targetState.destination.route }
    val dir = if (para >= de) AnimatedContentTransitionScope.SlideDirection.Start else AnimatedContentTransitionScope.SlideDirection.End
    return slideOutOfContainer(dir, tween(DURACAO, easing = EaseOutQuart))
}

/** Cada tela leva seu próprio fundo, para a que sai não aparecer por trás da que entra. */
private val ROLAM_SOB_A_BARRA = setOf(
    "configuracoes", "aparencia", "reproducao", "equalizador", "letras-ajustes", "conta", "armazenamento", "privacidade", "backup", "atualizacao", "estatisticas",
    "playlist", "descobrir", "inicio", "explorar", "biblioteca", "artista", "categoria", "historico",
)

private fun NavGraphBuilder.tela(rota: String, conteudo: @Composable () -> Unit) =
    composable(rota) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
            conteudo()
            // Nas páginas em que o cabeçalho rola junto, o texto não passa por baixo do relógio.
            if (rota in ROLAM_SOB_A_BARRA) Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(MaterialTheme.colorScheme.surface))
        }
    }

private fun entraEntre(a: String?, b: String?) = destinos.any { it.rota == a } && destinos.any { it.rota == b }

@Composable
fun KiriApp(vm: KiriViewModel = viewModel()) {
    val ajustes by vm.ajustes.collectAsStateWithLifecycle()
    val estado by vm.tocador.collectAsStateWithLifecycle()
    val sementes by vm.sementes.collectAsStateWithLifecycle()
    val curtidas by vm.curtidas.collectAsStateWithLifecycle()
    val conta by vm.conta.collectAsStateWithLifecycle()
    val bibliotecaYt by vm.biblioteca.collectAsStateWithLifecycle()
    val playlistAberta by vm.playlist.collectAsStateWithLifecycle()
    val busca by vm.busca.collectAsStateWithLifecycle()
    val aviso by vm.aviso.collectAsStateWithLifecycle()
    val infoLetra by vm.infoLetra.collectAsStateWithLifecycle()
    val clipe by vm.clipe.collectAsStateWithLifecycle()
    val telaCheia by vm.telaCheia.collectAsStateWithLifecycle()
    val inicioYt by vm.inicio.collectAsStateWithLifecycle()
    val artistaAberto by vm.artista.collectAsStateWithLifecycle()
    val playlistsApp by vm.playlistsApp.collectAsStateWithLifecycle()
    val baixadas by vm.baixadas.collectAsStateWithLifecycle()
    val progresso by vm.progressoDownloads.collectAsStateWithLifecycle()
    val aparelho by vm.aparelho.collectAsStateWithLifecycle()
    val espacoMb = remember(baixadas.size) { vm.espacoDownloadsMb(baixadas.size) }
    val recentes by vm.recentes.collectAsStateWithLifecycle()
    val buscasRecentes by vm.buscasRecentes.collectAsStateWithLifecycle()
    val historico by vm.historico.collectAsStateWithLifecycle()
    val infoEq by Ponte.eq.collectAsStateWithLifecycle()
    val sessaoAudio by Ponte.sessaoAudio.collectAsStateWithLifecycle()
    val navegar by vm.navegar.collectAsStateWithLifecycle()
    val climas by vm.climas.collectAsStateWithLifecycle()
    val sorteando by vm.sorteando.collectAsStateWithLifecycle()
    val amigo by vm.amigo.collectAsStateWithLifecycle()
    val categoria by vm.categoria.collectAsStateWithLifecycle()
    val atualizacao by vm.atualizacao.collectAsStateWithLifecycle()
    val avisarAtualizacao by vm.avisarAtualizacao.collectAsStateWithLifecycle()
    val ha = haAtualizacao(atualizacao)
    // "Depois" vale para aquela versão até o app ser fechado.
    var versaoAdiada by rememberSaveable { mutableStateOf("") }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_START) { vm.procurarAtualizacaoAoAbrir() }
    var menuDe by remember { mutableStateOf<Musica?>(null) }
    var escolhendo by remember { mutableStateOf<List<Musica>?>(null) }
    var cantarolando by remember { mutableStateOf(false) }
    LaunchedEffect(cantarolando) { if (cantarolando) vm.pausarParaEscutar() else vm.voltarDaEscuta() }
    val selecao = remember { Selecao() }
    val contexto = LocalContext.current
    val avisos = remember { SnackbarHostState() }
    LaunchedEffect(aviso) { aviso?.let { avisos.showSnackbar(it); vm.avisoVisto() } }
    // Enquanto a cor da música nova não fica pronta, o tema fica com a anterior: cair para a cor fixa e depois
    // ir para a da capa seriam duas animações do app inteiro a cada troca.
    val paletaFixa = Paleta(ajustes.sementeFixa())
    val ultimaPaleta = remember { arrayOfNulls<Paleta>(1) }
    val atual = estado.atual
    val paletaAlvo = when {
        !ajustes.corDaMusica || atual == null || (atual.capaUrl == null && atual.capa == 0) -> paletaFixa
        else -> sementes[atual.chaveCapa]
    }
    val paleta = paletaAlvo ?: ultimaPaleta[0] ?: paletaFixa
    SideEffect { if (paletaAlvo != null) ultimaPaleta[0] = paletaAlvo }

    var playerAberto by rememberSaveable { mutableStateOf(false) }
    // O vídeo do clipe só vive com o player aberto e a tela à vista; o som segue como está (girar a tela não conta).
    LaunchedEffect(playerAberto) { if (!playerAberto) vm.desligarClipe() }
    val atividade = LocalContext.current as? android.app.Activity
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_STOP) {
        if (atividade?.isChangingConfigurations != true) vm.desligarClipe()
    }
    var letraAberta by rememberSaveable { mutableStateOf(false) }
    var focarBusca by rememberSaveable { mutableStateOf(false) }
    val porNaFila = remember(vm) { { m: Musica -> vm.adicionarAFila(listOf(m)) } }
    var abaBiblioteca by rememberSaveable { mutableStateOf(0) }
    val nav = rememberNavController()
    var escolhendoArtista by remember { mutableStateOf<List<ArtistaRef>?>(null) }
    // Toca no nome do artista (player, letra ou menu): abre a página dele; com vários, pergunta qual.
    val abrirArtistaDe: (Musica) -> Unit = { m ->
        val l = m.artistasParaAbrir
        if (l.size > 1) escolhendoArtista = l
        else l.firstOrNull()?.let { a -> vm.verArtista(a) { playerAberto = false; letraAberta = false; nav.navigate("artista") } }
    }
    val pilha by nav.currentBackStackEntryAsState()
    val rota = pilha?.destination?.route ?: "inicio"
    val principal = destinos.any { it.rota == rota }
    LaunchedEffect(rota) { selecao.sair() }
    // Link aberto de outro app: vai para a tela certa.
    LaunchedEffect(navegar) {
        val r = navegar ?: return@LaunchedEffect
        letraAberta = false
        playerAberto = r == "player"
        if (r == "player") Unit
        else if (destinos.any { it.rota == r }) nav.navigate(r) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true }
        else nav.navigate(r)
        vm.navegou()
    }

    fun irPara(r: String) = nav.navigate(r) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
    // Atalho "Buscar" do ícone do app.
    val pedidoBusca by vm.pedidoBusca.collectAsStateWithLifecycle()
    LaunchedEffect(pedidoBusca) {
        if (!pedidoBusca) return@LaunchedEffect
        nav.currentBackStackEntryFlow.first()
        playerAberto = false; letraAberta = false; focarBusca = true
        irPara("explorar")
        vm.buscaAtendida()
    }
    fun abrirItem(i: ItemYt) = when (i.tipo) {
        TipoItem.Musica -> i.musica?.let(vm::tocarRadio) ?: Unit
        TipoItem.Album -> { vm.abrirAlbum(i); nav.navigate("playlist") }
        TipoItem.Playlist -> { vm.abrirPlaylist(Playlist(i.titulo, i.subtitulo, 0, Origem.YtMusic, 0, id = i.id, capaUrl = i.capaUrl)); nav.navigate("playlist") }
        TipoItem.Artista -> { vm.abrirArtista(i); nav.navigate("artista") }
        TipoItem.Podcast -> { vm.abrirPodcast(i); nav.navigate("playlist") }
    }

    val vista = LocalView.current
    val escuro = ajustes.escuro()
    // Com o canvas no fundo do player (e nada por cima dele), os ícones do sistema ficam claros mesmo no tema claro.
    val videoNoTopo = canvasNaTela.value && playerAberto && !letraAberta
    val iconesClaros = iconesDoSistema.value ?: (escuro || videoNoTopo)
    SideEffect {
        (vista.context as? Activity)?.window?.let { w ->
            WindowCompat.getInsetsController(w, vista).apply { isAppearanceLightStatusBars = !iconesClaros; isAppearanceLightNavigationBars = !iconesClaros }
        }
    }
    val destino = remember(conta != null, ajustes.playlistNoYt) { DestinoPlaylist(conta != null, ajustes.playlistNoYt) }
    // Playlists da biblioteca do YouTube Music que são da própria conta (as que dá para editar).
    val minhasYt = remember(bibliotecaYt.playlists, conta) { bibliotecaYt.playlists.filter { it.ehDe(conta?.nome) } }
    // Tirar músicas de uma playlist da conta pede confirmação: vale no YouTube Music, em todos os aparelhos.
    var removendoYt by remember { mutableStateOf<Pair<String, List<Musica>>?>(null) }
    fun tirarDaPlaylist(id: String, ms: List<Musica>) { if (id.startsWith("app:")) vm.removerDaPlaylist(id, ms) else removendoYt = id to ms }
    KiriTema(ajustes, paleta) { CompositionLocalProvider(LocalSelecao provides selecao, LocalDestinoPlaylist provides destino, LocalPorNaFila provides porNaFila, LocalNomesRomaji provides ajustes.nomesRomaji) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val largo = maxWidth >= 600.dp
                val comBarra = principal || rota == "playlist" || rota == "artista" || rota == "categoria" || rota == "amigo" || rota == "historico" || rota == "estatisticas" || rota == "descobrir"
                val selecionando = selecao.ativa && comBarra
                val temMini = estado.atual != null && comBarra && !selecionando
                val baixo = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val rodape = PaddingValues(bottom = (if (selecionando) 128.dp else if (temMini) when (ajustes.estiloMini) { EstiloMini.Barra -> 76.dp; EstiloMini.Expressivo -> 104.dp; else -> 84.dp } else 16.dp) + (if (!largo && principal) 80.dp else 0.dp) + baixo)
                BackHandler(selecionando) { selecao.sair() }
                Row(Modifier.fillMaxSize()) {
                    if (largo && principal) NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                        Spacer(Modifier.weight(1f))
                        destinos.forEach { d ->
                            val sel = rota == d.rota
                            NavigationRailItem(
                                sel, { irPara(d.rota) }, { IconeAba(d, sel, d.rota == "configuracoes" && ha) }, label = { Text(tr(d.nome)) },
                                colors = NavigationRailItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer, selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        NavHost(
                            nav, startDestination = "inicio",
                            // Entre abas a tela desliza para o lado; páginas de detalhe entram pela direita e a anterior recua um pouco.
                            enterTransition = {
                                if (entraEntre(initialState.destination.route, targetState.destination.route)) entraAba()
                                else slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(DURACAO, easing = EaseOutQuart))
                            },
                            exitTransition = {
                                if (entraEntre(initialState.destination.route, targetState.destination.route)) saiAba()
                                else slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(DURACAO, easing = EaseOutQuart), targetOffset = { it / 4 })
                            },
                            popEnterTransition = {
                                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(DURACAO, easing = EaseOutQuart), initialOffset = { it / 4 })
                            },
                            popExitTransition = {
                                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(DURACAO, easing = EaseOutQuart))
                            },
                        ) {
                            tela("inicio") {
                                TelaInicio(
                                    rodape, aoBuscar = { focarBusca = true; irPara("explorar") }, aoAbrirAjustes = { irPara("configuracoes") },
                                    yt = inicioYt, fotoConta = conta?.foto, aoAbrirItem = ::abrirItem, aoChip = { vm.carregarInicio(it) },
                                    recentes = recentes, aoHistorico = { nav.navigate("historico") },
                                    aoRetro = if (historico.size >= 10 && naJanelaDaRetro()) ({ nav.navigate("retro") }) else null,
                                    logado = conta != null, aoConectar = { nav.navigate("login") }, aoRecarregar = { vm.carregarInicio() },
                                )
                            }
                            tela("descobrir") {
                                LaunchedEffect(Unit) { vm.carregarClimas() }
                                TelaDescobrir(
                                    rodape, sorteando, aoVoltar = { nav.popBackStack() },
                                    aoModo = { vm.descobrir(it); nav.navigate("playlist") },
                                    aoClima = { climas.flatMap { it.itens }.randomOrNull()?.let { c -> vm.abrirCategoria(c); nav.navigate("categoria") } },
                                    aoSortear = vm::sortearEDescobrir,
                                )
                            }
                            tela("explorar") {
                                LaunchedEffect(Unit) { vm.carregarClimas() }
                                TelaExplorar(
                                    rodape, focarBusca, busca, vm::buscarOnline,
                                    aoTocarMusica = { m, fila -> if (m.videoId != null) vm.tocarRadio(m) else vm.tocar(fila, fila.indexOf(m), tr("Busca")) },
                                    aoTocarFila = { m, fila -> vm.tocar(fila, fila.indexOf(m).coerceAtLeast(0), tr("Episódios")) },
                                    aoFiltrar = vm::filtrarBusca, aoMais = vm::buscarMais,
                                    aoTocarDepois = { menuDe = it }, aoAbrirItem = ::abrirItem,
                                    recentes = buscasRecentes, aoEsquecerBusca = { vm.esquecerBusca(it) },
                                    climas = climas, aoAbrirClima = { vm.abrirCategoria(it); nav.navigate("categoria") },
                                    aoDescobrir = { nav.navigate("descobrir") },
                                    aoVoz = { cantarolando = true },
                                )
                            }
                            tela("biblioteca") {
                                TelaBiblioteca(
                                    rodape, conta, bibliotecaYt,
                                    aoAbrirPlaylist = { vm.abrirPlaylist(it); nav.navigate("playlist") },
                                    aoConectar = { nav.navigate("login") }, aoRecarregar = { vm.carregarBiblioteca() }, aoAbrirItem = ::abrirItem,
                                    local = BibliotecaLocal(
                                        playlistsApp, baixadas, progresso.size, espacoMb, aparelho, estado.atual?.id,
                                        aoNovaPlaylist = { nome, noYt -> vm.criarPlaylist(nome, emptyList(), noYt) },
                                        aoAbrirPlaylistApp = { vm.abrirPlaylistApp(it); nav.navigate("playlist") },
                                        aoCarregarAparelho = { vm.carregarAparelho() },
                                        aoTocar = { fila, i, nome -> vm.tocar(fila, i, nome) },
                                        aoSegurar = { menuDe = it },
                                        grade = ajustes.bibliotecaGrade, aoMudarGrade = { g -> vm.salvarAjustes { it.copy(bibliotecaGrade = g) } },
                                    ),
                                    aba = abaBiblioteca, aoAba = { abaBiblioteca = it },
                                )
                            }
                            tela("playlist") {
                                val p = playlistAberta
                                val doApp = p?.id?.startsWith("app:") == true
                                val minhaYt = p != null && !doApp && minhasYt.any { it.id == p.id }
                                TelaPlaylist(
                                    p, estado.atual?.id, rodape, aoVoltar = { nav.popBackStack() }, aoSegurar = { menuDe = it },
                                    aoBaixarTudo = { p?.let { vm.baixar(it.musicas) } },
                                    aoApagar = when {
                                        doApp -> { { playlistsApp.firstOrNull { it.id == p?.id }?.let(vm::apagarPlaylist); nav.popBackStack() } }
                                        minhaYt -> { { p?.let { vm.apagarPlaylistYt(it.id) }; nav.popBackStack() } }
                                        else -> null
                                    },
                                    apagarNoYt = minhaYt,
                                    aoSelecionar = { selecao.comecar() },
                                    aoRenomear = when {
                                        doApp && p != null -> { { n -> vm.renomearPlaylist(p.id, n) } }
                                        minhaYt && p != null -> { { n -> vm.renomearPlaylistYt(p.id, n) } }
                                        else -> null
                                    },
                                    aoAdicionarMusicas = if (doApp) { { nav.navigate("adicionar") } } else null,
                                    qr = qrDaPlaylist(p),
                                    filtros = ModoDescobrir.entries.firstOrNull { p?.id == "descobrir:${it.name}" && (it == ModoDescobrir.PoucoConhecidos || it == ModoDescobrir.ArtistasNovos) }?.let { modo ->
                                        {
                                            val artistas by vm.baseadoEm.collectAsStateWithLifecycle()
                                            FiltrosDescobrir(
                                                comTeto = modo == ModoDescobrir.PoucoConhecidos, teto = ajustes.tetoViews.toLong(), escolhidos = artistas,
                                                favoritos = vm::artistasParaFiltro,
                                            ) { teto, nomes -> vm.filtrarDescoberta(modo, teto, nomes) }
                                        }
                                    },
                                ) { fila, i, misturar ->
                                    vm.tocar(fila, i, playlistAberta?.nome.orEmpty())
                                    if (misturar != estado.aleatorio) vm.alternarAleatorio()
                                }
                            }
                            tela("adicionar") {
                                val p = playlistAberta
                                val alvo = playlistsApp.firstOrNull { it.id == p?.id }
                                if (p == null || alvo == null) LaunchedEffect(Unit) { nav.popBackStack() }
                                else CompositionLocalProvider(LocalPorNaFila provides null) { TelaAdicionarMusicas(
                                    p.nome, p.musicas.map { it.id }.toSet(),
                                    fontes = listOf(tr("Tocadas recentemente") to recentes, tr("Gostei") to bibliotecaYt.curtidas, tr("Baixadas") to baixadas, tr("No aparelho") to aparelho.orEmpty()),
                                    pesquisar = vm::pesquisarMusicas, aoVoltar = { nav.popBackStack() },
                                ) { ms -> vm.adicionarAPlaylist(alvo, ms); nav.popBackStack() } }
                            }
                            tela("reproducao") { TelaReproducao(ajustes, aoVoltar = { nav.popBackStack() }, aoMudar = { vm.salvarAjustes(it) }) }
                            tela("equalizador") { TelaEqualizador(ajustes, infoEq, sessaoAudio, aoVoltar = { nav.popBackStack() }, aoMudar = { vm.salvarAjustes(it) }) }
                            tela("armazenamento") {
                                var recontar by remember { mutableStateOf(0) }
                                val espaco by produceState<EspacoUsado?>(null, recontar, baixadas.size) {
                                    value = withContext(Dispatchers.IO) { EspacoUsado(vm.cacheAudioMb(), vm.letrasGuardadasMb(), vm.espacoDownloadsMb(baixadas.size).toFloat()) }
                                }
                                TelaArmazenamento(
                                    ajustes, espaco, aoVoltar = { nav.popBackStack() }, aoMudar = { vm.salvarAjustes(it) },
                                    aoLimparCache = { vm.limparCacheAudio().invokeOnCompletion { recontar++ } },
                                    aoLimparLetras = { vm.limparLetras(); recontar++ },
                                    aoVerDownloads = { abaBiblioteca = 1; irPara("biblioteca") },
                                )
                            }
                            tela("privacidade") {
                                TelaPrivacidade(
                                    ajustes, historico.size, buscasRecentes.size, aoVoltar = { nav.popBackStack() }, aoMudar = { vm.salvarAjustes(it) },
                                    aoVerHistorico = { nav.navigate("historico") }, aoVerEstatisticas = { nav.navigate("estatisticas") },
                                    aoLimparHistorico = { vm.limparHistorico() }, aoLimparBuscas = { vm.limparBuscas() },
                                )
                            }
                            tela("historico") {
                                TelaHistorico(
                                    historico, estado.atual?.id, rodape, aoVoltar = { nav.popBackStack() },
                                    aoTocar = { fila, i -> vm.tocar(fila, i, tr("Histórico")) }, aoSegurar = { menuDe = it },
                                    aoRemover = { vm.removerDoHistorico(it) }, aoEstatisticas = { nav.navigate("estatisticas") },
                                )
                            }
                            tela("estatisticas") {
                                TelaEstatisticas(historico, rodape, aoVoltar = { nav.popBackStack() }, aoRetro = { nav.navigate("retro") }) { fila, i -> vm.tocar(fila, i, tr("Mais ouvidas")) }
                            }
                            tela("retro") {
                                TelaRetro(
                                    historico, conta?.nome?.substringBefore(' ')?.ifBlank { null } ?: tr("Você"), aoVoltar = { nav.popBackStack() },
                                    aoTocar = { fila, origem -> vm.tocar(fila, 0, origem) }, aoCodigoAmigo = vm::abrirCodigoAmigo,
                                )
                            }
                            tela("jukebox") {
                                val jb by vm.jukebox.collectAsStateWithLifecycle()
                                val freq by vm.frequenciaJukebox.collectAsStateWithLifecycle()
                                DisposableEffect(Unit) { onDispose { vm.cancelarJukebox() } }
                                TelaJukebox(
                                    jb, estado.tocando, freq, vm::posicaoAgoraMs, aoVoltar = { nav.popBackStack() },
                                    aoTocarPausar = vm::tocarPausar, aoSaltar = vm::saltarJukebox, aoSaltarAgora = vm::saltarJukeboxAgora,
                                    aoFrequencia = vm::frequenciaDoJukebox, aoTentarDeNovo = vm::tentarJukeboxDeNovo,
                                )
                            }
                            tela("amigo") {
                                TelaAmigo(
                                    historico, conta?.nome?.substringBefore(' ')?.ifBlank { null } ?: tr("Você"), amigo, rodape, aoVoltar = { nav.popBackStack() },
                                    aoTocar = { fila, origem -> vm.tocar(fila, 0, origem) },
                                )
                            }
                            tela("backup") { TelaBackup(aoVoltar = { nav.popBackStack() }, aoSalvar = vm::exportarBackup, aoRestaurar = vm::importarBackup) }
                            tela("categoria") { TelaCategoria(categoria, rodape, aoVoltar = { nav.popBackStack() }, aoAbrir = ::abrirItem) }
                            tela("artista") { TelaArtista(artistaAberto, rodape, aoVoltar = { nav.popBackStack() }, aoAbrir = ::abrirItem, aoTocar = vm::tocarArtista) }
                            tela("login") { TelaLogin(aoVoltar = { nav.popBackStack() }, aoEntrar = vm::entrar) }
                            tela("configuracoes") {
                                TelaConfiguracoes(conta, rodape, aoVoltar = null, aoAbrirAparencia = { nav.navigate("aparencia") }, aoConectar = { nav.navigate("login") }, aoAbrirConta = { nav.navigate("conta") }, aoAbrirLetras = { nav.navigate("letras-ajustes") }, aoAbrirReproducao = { nav.navigate("reproducao") },
                                    aoAbrirEqualizador = { nav.navigate("equalizador") }, aoAbrirArmazenamento = { nav.navigate("armazenamento") },
                                    aoAbrirPrivacidade = { nav.navigate("privacidade") }, aoAbrirBackup = { nav.navigate("backup") }, aoAbrirRetro = { nav.navigate("retro") },
                                    atualizacao = resumoAtualizacao(atualizacao, Atualizador.versaoInstalada(contexto)), haAtualizacao = ha, aoAbrirAtualizacao = { nav.navigate("atualizacao") },
                                    idioma = ajustes.idioma, aoIdioma = { i -> vm.salvarAjustes { it.copy(idioma = i) } })
                            }
                            tela("conta") {
                                TelaConta(
                                    conta, bibliotecaYt, ajustes, aoVoltar = { nav.popBackStack() }, aoMudar = { vm.salvarAjustes(it) },
                                    aoEntrar = { nav.navigate("login") }, aoAtualizar = vm::carregarBiblioteca, aoSair = vm::sair,
                                )
                            }
                            tela("atualizacao") {
                                TelaAtualizacao(
                                    atualizacao, Atualizador.versaoInstalada(contexto), avisarAtualizacao,
                                    aoVoltar = { nav.popBackStack() }, aoProcurar = vm::procurarAtualizacao, aoAtualizar = vm::baixarAtualizacao, aoCancelarInstalacao = vm::cancelarInstalacao,
                                    aoMudarAvisar = vm::mudarAvisarAtualizacao,
                                )
                            }
                            tela("letras-ajustes") { TelaAjustesLetras(ajustes, aoVoltar = { nav.popBackStack() }, aoMudar = { vm.salvarAjustes(it) }) }
                            tela("aparencia") {
                                LaunchedEffect(Unit) { vm.sementesAparencia() }
                                TelaAparencia(ajustes, sementes, aoVoltar = { nav.popBackStack() }, aoMudar = { vm.salvarAjustes(it) })
                            }
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            selecionando, Modifier.align(Alignment.BottomCenter),
                            enter = slideInVertically(spring(dampingRatio = .8f, stiffness = Spring.StiffnessMediumLow)) { it },
                            exit = slideOutVertically(tween(180)) { it },
                        ) { Column(
                            Modifier.padding(horizontal = 10.dp).widthIn(max = 640.dp)
                                .then(if (largo || !principal) Modifier.navigationBarsPadding().padding(bottom = 12.dp) else Modifier.padding(bottom = 80.dp + baixo + 8.dp)),
                        ) {
                            val podeRemoverDaPlaylist = rota == "playlist" && playlistAberta?.id?.let { it.startsWith("app:") || minhasYt.any { m -> m.id == it } } == true
                            BarraSelecao(
                                selecao, podeRemoverDaPlaylist,
                                aoTocarDepois = { vm.tocarDepois(selecao.itens.toList()); selecao.sair() },
                                aoAdicionar = { escolhendo = selecao.itens.toList() },
                                aoBaixar = { vm.baixar(selecao.itens.toList()); selecao.sair() },
                                aoRemover = { playlistAberta?.id?.let { tirarDaPlaylist(it, selecao.itens.toList()) }; selecao.sair() },
                            )
                        } }
                        // A barra fica colada na navegação, de ponta a ponta; os outros estilos flutuam.
                        val colado = ajustes.estiloMini == EstiloMini.Barra
                        // Sem a navegação do app embaixo, a barra vai até o fim da tela, por trás da área de gestos do sistema.
                        val noFim = colado && (largo || !principal)
                        androidx.compose.animation.AnimatedVisibility(
                            temMini, Modifier.align(Alignment.BottomCenter),
                            enter = slideInVertically(spring(dampingRatio = .75f, stiffness = Spring.StiffnessMediumLow)) { it },
                            exit = slideOutVertically(tween(200)) { it },
                        ) {
                            Column(
                                Modifier.padding(horizontal = if (colado) 0.dp else 10.dp).widthIn(max = if (colado) Dp.Unspecified else 640.dp)
                                    .then(
                                        when {
                                            noFim -> Modifier
                                            largo || !principal -> Modifier.navigationBarsPadding().padding(bottom = 12.dp)
                                            else -> Modifier.padding(bottom = 80.dp + baixo + if (colado) 0.dp else 8.dp)
                                        },
                                    ),
                            ) {
                                MiniPlayer(estado, aoAbrir = { playerAberto = true }, aoTocarPausar = vm::tocarPausar, aoProxima = vm::proxima, aoAnterior = vm::anterior, estilo = ajustes.estiloMini, aoFechar = vm::fecharMini, folgaNoPe = if (noFim) baixo else 0.dp)
                            }
                        }
                        if (!largo && principal) NavigationBar(Modifier.align(Alignment.BottomCenter), containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                            destinos.forEach { d ->
                                val sel = rota == d.rota
                                NavigationBarItem(
                                    sel, { irPara(d.rota) }, { IconeAba(d, sel, d.rota == "configuracoes" && ha) }, label = { Text(tr(d.nome)) },
                                    colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer, selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer),
                                )
                            }
                        }
                    }
                }
                AnimatedVisibility(
                    playerAberto,
                    enter = slideInVertically(spring(dampingRatio = .86f, stiffness = Spring.StiffnessMediumLow)) { it },
                    exit = slideOutVertically(tween(260, easing = androidx.compose.animation.core.FastOutLinearInEasing)) { it },
                ) {
                    BackHandler { playerAberto = false }
                    TelaPlayer(
                        estado, estado.atual?.id?.let(com.isaacconst.kiri.zoeira.Zoeira::idDeVerdade) in curtidas, ajustes.formatoCapa, ajustes.velocidade, ajustes.tom, ajustes.modoFila, clipe, telaCheia, ajustes.canvas, letraAberta, ajustes.botoesPlayer, ajustes.linhaProgresso,
                        esquemaDoCanvas = { paleta.esquema(ajustes, escuro = true) },
                        AcoesPlayer(
                            fechar = { playerAberto = false }, tocarPausar = vm::tocarPausar, proxima = vm::proxima, anterior = vm::anterior,
                            buscar = vm::buscar, aleatorio = vm::alternarAleatorio, repetir = vm::alternarRepetir, curtir = vm::curtir,
                            abrirLetra = { letraAberta = true }, irPara = vm::irPara, timer = vm::definirTimer,
                            mais = { menuDe = estado.atual?.takeIf { it.tocavel } },
                            removerDaFila = vm::removerDaFila, limparProximas = vm::limparProximas,
                            moverNaFila = vm::moverNaFila, salvarFila = { nome, noYt -> vm.salvarFilaComoPlaylist(nome, noYt) }, timerFimDaMusica = vm::timerFimDaMusica,
                            mudarSom = { v, t -> vm.salvarAjustes { it.copy(velocidade = v, tom = t) } },
                            abrirEqualizador = { playerAberto = false; nav.navigate("equalizador") },
                            mudarModoFila = vm::mudarModoFila,
                            verArtista = abrirArtistaDe,
                            alternarClipe = vm::alternarClipe,
                            ampliarClipe = { vm.clipeEmTelaCheia(true) },
                        ),
                    )
                }
                AnimatedVisibility(
                    letraAberta,
                    enter = slideInVertically(spring(dampingRatio = .86f, stiffness = Spring.StiffnessMediumLow)) { it },
                    exit = slideOutVertically(tween(260, easing = androidx.compose.animation.core.FastOutLinearInEasing)) { it },
                ) {
                    BackHandler { letraAberta = false }
                    TelaLetras(
                        estado, ajustes, aoFechar = { letraAberta = false }, aoTocarPausar = vm::tocarPausar, aoBuscarMs = vm::buscarMs,
                        aoAtraso = vm::ajustarAtraso, aoMudarAjustes = { vm.salvarAjustes(it) },
                        info = estado.atual?.id?.let { infoLetra[it] }, aoTrocarFonte = vm::trocarFonteLetra,
                        aoArtista = abrirArtistaDe,
                    )
                }
                (clipe as? com.isaacconst.kiri.tocador.EstadoClipe.Ligado)?.takeIf { telaCheia }?.let { cl ->
                    ClipeTelaCheia(cl, estado, vm::tocarPausar, vm::buscar, aoSair = { vm.clipeEmTelaCheia(false) })
                }
                // Os avisos ficam por cima do player e da letra, para dar para ler o que aconteceu.
                AvisoHost(avisos, Modifier.align(Alignment.TopCenter).statusBarsPadding())
                if (cantarolando) FolhaVoz(
                    aoTexto = { vm.buscarOnline(it); irPara("explorar") },
                    aoFechar = { cantarolando = false },
                )
                menuDe?.let { m ->
                    MenuMusica(
                        m, baixada = baixadas.any { it.videoId != null && it.videoId == m.videoId }, progresso = m.videoId?.let { progresso[it] },
                        playlistAtual = playlistAberta?.id?.takeIf { (it.startsWith("app:") || minhasYt.any { m -> m.id == it }) && rota == "playlist" && !playerAberto },
                        podeSelecionar = !playerAberto && !letraAberta,
                        canvas = if (playerAberto && !letraAberta) ajustes.canvas else null, aoCanvas = vm::ligarCanvas,
                        acoes = AcoesMusica(
                            tocarDepois = vm::tocarDepois, porNaFila = vm::adicionarAFila, radio = vm::tocarRadio, baixar = vm::baixar, apagarDownload = { vm.apagarDownload(it) },
                            escolherPlaylist = { escolhendo = it },
                            remover = { id, ms -> tirarDaPlaylist(id, ms) },
                            selecionar = { selecao.comecar(it) },
                            verArtista = abrirArtistaDe,
                            compartilhar = { mu -> compartilhar(contexto, mu) },
                            jukebox = { mu -> playerAberto = false; letraAberta = false; vm.abrirJukebox(mu) },
                            zoeira = vm::abrirZoeira,
                        ),
                        aoFechar = { menuDe = null },
                    )
                }
                JanelaZoeira(vm)
                removendoYt?.let { (id, ms) ->
                    AlertDialog(
                        onDismissRequest = { removendoYt = null },
                        title = { Text(if (ms.size == 1) tr("Tirar a música da playlist?") else tr("Tirar {0} músicas da playlist?", ms.size)) },
                        text = { Text(if (ms.size == 1) tr("Ela sai desta playlist no YouTube Music, em todos os seus aparelhos. A música continua no YouTube Music.") else tr("Elas saem desta playlist no YouTube Music, em todos os seus aparelhos. As músicas continuam no YouTube Music.")) },
                        confirmButton = { TextButton(onClick = { removendoYt = null; vm.removerDaPlaylistYt(id, ms) }) { Text(tr("Tirar")) } },
                        dismissButton = { TextButton(onClick = { removendoYt = null }) { Text(tr("Cancelar")) } },
                    )
                }
                (atualizacao as? com.isaacconst.kiri.atualizacao.EstadoAtualizacao.Disponivel)?.versao?.takeIf { it.nome != versaoAdiada }?.let { v ->
                    AlertDialog(
                        onDismissRequest = { versaoAdiada = v.nome },
                        title = { Text(tr("Versão {0} disponível", v.nome)) },
                        confirmButton = {
                            TextButton(onClick = {
                                versaoAdiada = v.nome; playerAberto = false; letraAberta = false
                                nav.navigate("atualizacao") { launchSingleTop = true }
                                vm.baixarAtualizacao(v)
                            }) { Text(tr("Baixar e instalar")) }
                        },
                        dismissButton = { TextButton(onClick = { versaoAdiada = v.nome }) { Text(tr("Depois")) } },
                    )
                }
                escolhendoArtista?.let { l ->
                    EscolherArtista(l, aoEscolher = { a -> vm.verArtista(a) { playerAberto = false; letraAberta = false; nav.navigate("artista") } }, aoFechar = { escolhendoArtista = null })
                }
                escolhendo?.let { ms ->
                    EscolherPlaylist(
                        ms, playlistsApp,
                        aoEscolher = { p -> vm.adicionarAPlaylist(p, ms); selecao.sair() },
                        aoNova = { nome, noYt -> vm.criarPlaylist(nome, ms, noYt); selecao.sair() },
                        aoFechar = { escolhendo = null },
                        playlistsYt = minhasYt, aoEscolherYt = { p -> vm.adicionarAPlaylistYt(p, ms); selecao.sair() },
                    )
                }
            }
        }
    } }
}

/**
 * Link e explicação do código QR de uma playlist aberta. Playlist do app vira uma lista temporária do
 * YouTube com até 40 músicas (mais que isso não cabe num código); as do YouTube Music e os álbuns usam o link deles.
 */
private fun qrDaPlaylist(p: PlaylistAberta?): Pair<String, String>? {
    if (p == null || p.id.isBlank() || p.ehPodcast) return null
    if (p.id.startsWith("app:")) {
        val ids = p.musicas.mapNotNull { it.videoId }.distinct()
        if (ids.isEmpty()) return null
        val usadas = ids.take(40)
        val quantas = if (ids.size > 40) tr("as primeiras 40 músicas") else if (usadas.size == 1) tr("a música") else tr("as {0} músicas", usadas.size)
        return "https://www.youtube.com/watch_videos?video_ids=${usadas.joinToString(",")}" to
            tr("Abre {0} do YouTube Music desta playlist, numa lista temporária. O Kiri abre esse link também. Músicas só do aparelho ficam de fora.", quantas)
    }
    if (p.id == "LM" || p.id.startsWith("descobrir:") || p.id == "compartilhada") return null
    if (p.ehAlbum) return "https://music.youtube.com/browse/${p.id}" to tr("Abre o álbum no YouTube Music.")
    return "https://music.youtube.com/playlist?list=${p.id}" to tr("Abre a playlist no YouTube Music. Playlists privadas só abrem para quem é dono.")
}

/** Abre o compartilhar do Android com o link da música no YouTube Music. */
private fun compartilhar(ctx: Context, m: Musica) {
    val link = m.videoId?.let { "https://music.youtube.com/watch?v=$it" } ?: return
    val envio = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, tr("{0} · {1}\n{2}", m.titulo, m.artista, link))
    ctx.startActivity(Intent.createChooser(envio, tr("Compartilhar música")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
