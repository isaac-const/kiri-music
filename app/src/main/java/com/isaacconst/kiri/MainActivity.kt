package com.isaacconst.kiri

import com.isaacconst.kiri.idioma.Textos
import androidx.compose.runtime.LaunchedEffect
import com.isaacconst.kiri.idioma.tr
import android.content.Intent
import android.os.Bundle
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.isaacconst.kiri.tocador.WidgetTocador
import com.isaacconst.kiri.ui.KiriApp

class MainActivity : ComponentActivity() {
    private val vm: KiriViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Com "Do sistema", segue o idioma do aparelho também quando ele muda com o app aberto.
        Textos.escolher(vm.ajustes.value.idioma)
        setContent {
            KiriApp(vm)
            LaunchedEffect(Textos.atual) { criarAtalhos() }
        }
        if (savedInstanceState == null) receber(intent)
        // Depois de o Android encerrar o app, o widget fica em branco até alguém o redesenhar.
        WidgetTocador.desenhar(applicationContext)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receber(intent)
    }

    /** Link do YouTube ou YouTube Music aberto ou compartilhado com o Kiri. */
    private fun receber(i: Intent?) {
        // Reabrir pela lista de recentes repete o intent antigo: o atalho não vale de novo.
        if (i != null && i.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) when (i.action) {
            ATALHO_BUSCAR -> return vm.pedirBusca()
            ATALHO_CURTIDAS -> { vm.tocarCurtidas(); return }
        }
        val texto = when (i?.action) {
            Intent.ACTION_VIEW -> i.dataString
            Intent.ACTION_SEND -> i.getStringExtra(Intent.EXTRA_TEXT)
            else -> null
        } ?: return
        vm.abrirLink(texto)
    }

    /** Atalhos de segurar o ícone do app. */
    private fun criarAtalhos() {
        fun atalho(id: String, nome: String, icone: Int, acao: String) = ShortcutInfoCompat.Builder(this, id)
            .setShortLabel(nome)
            .setIcon(IconCompat.createWithResource(this, icone))
            .setIntent(Intent(this, MainActivity::class.java).setAction(acao).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
            .build()
        ShortcutManagerCompat.setDynamicShortcuts(
            this,
            listOf(
                atalho("buscar", tr("Buscar"), R.drawable.ic_atalho_buscar, ATALHO_BUSCAR),
                atalho("curtidas", tr("Tocar curtidas"), R.drawable.ic_atalho_curtidas, ATALHO_CURTIDAS),
            ),
        )
    }

    private companion object {
        const val ATALHO_BUSCAR = "com.isaacconst.kiri.atalho.BUSCAR"
        const val ATALHO_CURTIDAS = "com.isaacconst.kiri.atalho.CURTIDAS"
    }
}
