package com.isaacconst.kiri

import android.content.Intent
import android.os.Bundle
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
        setContent { KiriApp(vm) }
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
        val texto = when (i?.action) {
            Intent.ACTION_VIEW -> i.dataString
            Intent.ACTION_SEND -> i.getStringExtra(Intent.EXTRA_TEXT)
            else -> null
        } ?: return
        vm.abrirLink(texto)
    }
}
