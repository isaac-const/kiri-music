package com.isaacconst.kiri.tocador

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

/** Timer de dormir: para numa hora ([fimMs]) ou quando a música atual acabar. */
data class Timer(val fimMs: Long? = null, val fimDaMusica: Boolean = false)

/** Bandas que o equalizador do aparelho oferece. */
data class InfoEq(val frequenciasHz: List<Int>, val minMb: Int, val maxMb: Int, val temGrave: Boolean)

/**
 * Liga o app ao [ServicoTocador]. Os dois rodam no mesmo processo, então trocam estado por aqui
 * em vez de comandos da sessão.
 */
object Ponte {
    val timer = MutableStateFlow<Timer?>(null)
    /** Músicas curtidas, para o coração da notificação. */
    val curtidas = MutableStateFlow<Set<String>>(emptySet())
    /** Coração tocado na notificação: o app curte ou descurte a música [String]. */
    val curtir = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val eq = MutableStateFlow<InfoEq?>(null)
    /** Sessão de áudio do tocador, para abrir o equalizador do sistema. */
    val sessaoAudio = MutableStateFlow(0)
    /** Botão do widget da tela inicial tocado (uma das ações de [WidgetTocador]). */
    val comandoWidget = MutableSharedFlow<String>(extraBufferCapacity = 4)
    /** O serviço do tocador está rodando, ou seja, há uma fila a controlar. */
    @Volatile var servicoAtivo = false
}
