package com.isaacconst.kiri.ui.telas

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.isaacconst.kiri.atualizacao.EstadoAtualizacao
import com.isaacconst.kiri.atualizacao.VersaoNova

/** Texto curto para a linha de Atualizações em Ajustes. */
fun resumoAtualizacao(estado: EstadoAtualizacao, versao: String): String = when (estado) {
    is EstadoAtualizacao.Disponivel, is EstadoAtualizacao.SemPermissao -> "Nova versão disponível"
    is EstadoAtualizacao.Baixando -> "Baixando a nova versão"
    is EstadoAtualizacao.Instalando -> "Instalando"
    is EstadoAtualizacao.EmDia -> "Versão $versao, a mais recente"
    else -> "Versão $versao"
}

fun haAtualizacao(estado: EstadoAtualizacao) =
    estado is EstadoAtualizacao.Disponivel || estado is EstadoAtualizacao.SemPermissao || estado is EstadoAtualizacao.Baixando || estado is EstadoAtualizacao.Instalando

@Composable
fun TelaAtualizacao(
    estado: EstadoAtualizacao, versaoAtual: String, comToken: Boolean, avisar: Boolean,
    aoVoltar: () -> Unit, aoProcurar: () -> Unit, aoAtualizar: (VersaoNova) -> Unit, aoCancelarInstalacao: () -> Unit,
    aoSalvarToken: (String) -> Unit, aoRemoverToken: () -> Unit, aoMudarAvisar: (Boolean) -> Unit,
) {
    val ctx = LocalContext.current
    // Voltando da tela de permissão do Android: se o Kiri já pode instalar, segue sozinho.
    LifecycleResumeEffect(estado) {
        if (estado is EstadoAtualizacao.SemPermissao && ctx.packageManager.canRequestPackageInstalls()) aoAtualizar(estado.versao)
        onPauseOrDispose {}
    }
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
        CabecalhoVoltar(aoVoltar)
        Text(
            "Atualizações", Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
            style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold,
        )
        val destaque = haAtualizacao(estado)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = if (destaque) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
            contentColor = if (destaque) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (estado) {
                    is EstadoAtualizacao.Procurando -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                        Text("Procurando uma versão nova", style = MaterialTheme.typography.titleMedium)
                    }
                    is EstadoAtualizacao.EmDia -> {
                        Text("Você está na versão mais recente", style = MaterialTheme.typography.titleMedium)
                        Text("Versão $versaoAtual", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(onClick = aoProcurar, Modifier.heightIn(min = 48.dp)) { Text("Procurar de novo") }
                    }
                    is EstadoAtualizacao.Disponivel -> {
                        Detalhe(estado.versao, versaoAtual)
                        estado.aviso?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                        Button(onClick = { aoAtualizar(estado.versao) }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Baixar e instalar") }
                    }
                    is EstadoAtualizacao.Baixando -> {
                        Text("Baixando a versão ${estado.versao.nome}", style = MaterialTheme.typography.titleMedium)
                        LinearProgressIndicator(progress = { estado.progresso }, Modifier.fillMaxWidth())
                        Text("${(estado.progresso * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                    }
                    is EstadoAtualizacao.Instalando -> {
                        Text("Confirme a instalação", style = MaterialTheme.typography.titleMedium)
                        Text("O Android vai pedir para você aceitar a atualização para a versão ${estado.versao.nome}.", style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = aoCancelarInstalacao, Modifier.heightIn(min = 48.dp)) { Text("O pedido não apareceu") }
                    }
                    is EstadoAtualizacao.SemPermissao -> {
                        Text("Falta uma permissão", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Para instalar a versão ${estado.versao.nome}, o Android precisa deixar o Kiri instalar apps. Ative na tela que vai abrir e volte aqui.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Button(
                            onClick = { ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${ctx.packageName}".toUri())) },
                            Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        ) { Text("Abrir a permissão") }
                    }
                    is EstadoAtualizacao.Erro -> {
                        Text("Não deu certo", style = MaterialTheme.typography.titleMedium)
                        Text(estado.texto, style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = { estado.versao?.let(aoAtualizar) ?: aoProcurar() }, Modifier.heightIn(min = 48.dp)) { Text("Tentar de novo") }
                    }
                    is EstadoAtualizacao.Ocioso -> {
                        Text("Versão $versaoAtual", style = MaterialTheme.typography.titleMedium)
                        Button(onClick = aoProcurar, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Procurar atualização") }
                    }
                }
            }
        }
        Grupo("Avisos") {
            Interruptor("Avisar de versão nova", "Procura ao abrir o app, no máximo a cada 6 horas", avisar, aoMudarAvisar)
        }
        Grupo("Acesso ao repositório privado") {
            if (comToken) {
                LinhaAcao("Token salvo", "Guardado cifrado neste aparelho", "Remover", true, aoRemoverToken)
            } else {
                var token by remember { mutableStateOf("") }
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        token, { token = it.trim() }, Modifier.fillMaxWidth(), label = { Text("Token de leitura do GitHub") }, singleLine = true,
                        visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { if (token.length >= 20) { aoSalvarToken(token); token = "" } }),
                    )
                    Button(onClick = { aoSalvarToken(token); token = "" }, enabled = token.length >= 20, modifier = Modifier.heightIn(min = 48.dp)) { Text("Salvar token") }
                }
            }
        }
        Nota(
            "O repositório do Kiri é privado, então o app precisa de um token só de leitura para ver os releases. No GitHub: Settings, Developer settings, " +
                "Fine-grained tokens, escolha só o repositório kiri-music e a permissão Contents: Read-only. O token fica cifrado aqui e nunca entra no backup.",
        )
    }
}

@Composable
private fun Detalhe(v: VersaoNova, atual: String) {
    Text("Versão ${v.nome} disponível", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    val mb = v.tamanho / 1_048_576f
    Text(
        "Você está na $atual" + if (v.tamanho > 0) ". Download de ${"%.0f".format(mb)} MB." else ".",
        style = MaterialTheme.typography.bodyMedium,
    )
    val notas = v.notas.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(8).joinToString("\n") { it.removePrefix("### ").removePrefix("## ") }
    if (notas.isNotEmpty()) Text(notas, style = MaterialTheme.typography.bodyMedium)
}
