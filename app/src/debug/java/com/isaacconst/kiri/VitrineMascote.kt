package com.isaacconst.kiri

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.isaacconst.kiri.ui.HumorMascote
import com.isaacconst.kiri.ui.Mascote

/** Só no APK de teste: todos os humores lado a lado, para conferir e gravar as animações. */
class VitrineMascote : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val claro = intent.getBooleanExtra("claro", false)
        setContent {
            MaterialTheme(if (claro) lightColorScheme() else darkColorScheme()) {
                Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).safeDrawingPadding().padding(8.dp), verticalArrangement = Arrangement.SpaceEvenly) {
                    val nomes = mapOf(
                        HumorMascote.Carregando to "Carregando", HumorMascote.Procurando to "Procurando", HumorMascote.Erro to "Deu erro",
                        HumorMascote.SemConexao to "Sem internet", HumorMascote.Dormindo to "Tela vazia", HumorMascote.Confuso to "Nada encontrado",
                        HumorMascote.Feliz to "Comemorando",
                    )
                    HumorMascote.entries.chunked(2).forEach { par ->
                        Row(Modifier.fillMaxWidth()) {
                            par.forEach { h ->
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Mascote(h, Modifier.fillMaxWidth(.82f))
                                    Text(nomes.getValue(h), color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            if (par.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
