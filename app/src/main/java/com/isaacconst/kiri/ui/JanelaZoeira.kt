package com.isaacconst.kiri.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.isaacconst.kiri.KiriViewModel
import com.isaacconst.kiri.idioma.tr
import com.isaacconst.kiri.zoeira.EstadoZoeira

/** A janela do "cover com outro som": escolher o som e acompanhar o preparo. */
@Composable
fun JanelaZoeira(vm: KiriViewModel) {
    val estado by vm.zoeira.collectAsStateWithLifecycle()
    var comMusica by rememberSaveable { mutableStateOf(true) }
    // Fica fora do "quando" para a escolha do arquivo chegar mesmo se a tela for recriada.
    val escolher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(vm::escolherSomZoeira) }
    val e = estado ?: return
    AlertDialog(
        onDismissRequest = vm::fecharZoeira,
        // Um toque fora não joga fora o que está sendo preparado.
        properties = DialogProperties(dismissOnClickOutside = e is EstadoZoeira.Escolhendo),
        title = { Text(tr("Cover com outro som")) },
        text = {
            Column {
                when (e) {
                    is EstadoZoeira.Escolhendo -> {
                        Text(tr("Refaz a melodia de {0} tocando o seu som em cada nota.", nomeDaMusica(e.musica)))
                        e.som?.let {
                            Text(it, Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
                        }
                        FilledTonalButton(onClick = { escolher.launch(arrayOf("audio/*")) }, Modifier.padding(top = 8.dp).heightIn(min = 48.dp)) {
                            Icon(Icons.Rounded.AudioFile, null, Modifier.padding(end = 8.dp))
                            Text(if (e.som == null) tr("Escolher um som") else tr("Trocar o som"), maxLines = 1)
                        }
                        Row(
                            Modifier.padding(top = 12.dp).fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(12.dp))
                                .toggleable(comMusica, role = Role.Switch) { comMusica = it },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(tr("Música junto"), style = MaterialTheme.typography.bodyLarge)
                                Text(tr("Toca o que sobra da música, sem a voz."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(comMusica, null)
                        }
                    }
                    is EstadoZoeira.Fazendo -> {
                        Text(e.etapa)
                        LinearProgressIndicator(progress = { e.progresso }, Modifier.fillMaxWidth().padding(top = 12.dp))
                    }
                }
            }
        },
        confirmButton = {
            if (e is EstadoZoeira.Escolhendo) TextButton(onClick = { vm.fazerCover(comMusica) }, enabled = e.som != null) { Text(tr("Fazer o cover")) }
        },
        dismissButton = { TextButton(onClick = vm::fecharZoeira) { Text(tr("Cancelar")) } },
    )
}
