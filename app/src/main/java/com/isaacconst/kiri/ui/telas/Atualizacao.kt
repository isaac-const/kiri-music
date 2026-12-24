package com.isaacconst.kiri.ui.telas

import com.isaacconst.kiri.idioma.tr
import com.isaacconst.kiri.ui.destaqueSobre
import androidx.compose.foundation.layout.width
import com.isaacconst.kiri.ui.HumorMascote
import com.isaacconst.kiri.ui.Mascote
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.isaacconst.kiri.atualizacao.EstadoAtualizacao
import com.isaacconst.kiri.atualizacao.VersaoNova

/** Texto curto para a linha de Atualizações em Ajustes. */
fun resumoAtualizacao(estado: EstadoAtualizacao, versao: String): String = when (estado) {
    is EstadoAtualizacao.Disponivel, is EstadoAtualizacao.SemPermissao -> tr("Nova versão disponível")
    is EstadoAtualizacao.Baixando -> tr("Baixando a nova versão")
    is EstadoAtualizacao.Instalando -> tr("Instalando")
    is EstadoAtualizacao.EmDia -> tr("Versão {0}, a mais recente", versao)
    else -> tr("Versão {0}", versao)
}

fun haAtualizacao(estado: EstadoAtualizacao) =
    estado is EstadoAtualizacao.Disponivel || estado is EstadoAtualizacao.SemPermissao || estado is EstadoAtualizacao.Baixando || estado is EstadoAtualizacao.Instalando

@Composable
fun TelaAtualizacao(
    estado: EstadoAtualizacao, versaoAtual: String, avisar: Boolean,
    aoVoltar: () -> Unit, aoProcurar: () -> Unit, aoAtualizar: (VersaoNova) -> Unit, aoCancelarInstalacao: () -> Unit,
    aoMudarAvisar: (Boolean) -> Unit,
) {
    val ctx = LocalContext.current
    // Voltando da tela de permissão do Android: se o Kiri já pode instalar, segue sozinho.
    LifecycleResumeEffect(estado) {
        if (estado is EstadoAtualizacao.SemPermissao && ctx.packageManager.canRequestPackageInstalls()) aoAtualizar(estado.versao)
        onPauseOrDispose {}
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
        CabecalhoVoltar(aoVoltar)
        Text(
            tr("Atualizações"), Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
            style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold,
        )
        val destaque = haAtualizacao(estado)
        // No cartão destacado, botões e barra usam cores que aparecem sobre o fundo dele, também no alto contraste.
        val c = MaterialTheme.colorScheme
        val (botao, sobreBotao) = c.destaqueSobre(c.primaryContainer, c.onPrimaryContainer)
        MaterialTheme(colorScheme = if (destaque) c.copy(primary = botao, onPrimary = sobreBotao) else c) {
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
                            Text(tr("Procurando uma versão nova"), style = MaterialTheme.typography.titleMedium)
                        }
                        is EstadoAtualizacao.EmDia -> {
                            Mascote(HumorMascote.Feliz, Modifier.width(112.dp).align(Alignment.CenterHorizontally))
                            Text(tr("Você está na versão mais recente"), style = MaterialTheme.typography.titleMedium)
                            Text(tr("Versão {0}", versaoAtual), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(onClick = aoProcurar, Modifier.heightIn(min = 48.dp)) { Text(tr("Procurar de novo")) }
                        }
                        is EstadoAtualizacao.Disponivel -> {
                            Detalhe(estado.versao, versaoAtual)
                            estado.aviso?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                            Button(onClick = { aoAtualizar(estado.versao) }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(tr("Baixar e instalar")) }
                        }
                        is EstadoAtualizacao.Baixando -> {
                            Text(tr("Baixando a versão {0}", estado.versao.nome), style = MaterialTheme.typography.titleMedium)
                            LinearProgressIndicator(progress = { estado.progresso }, Modifier.fillMaxWidth())
                            Text("${(estado.progresso * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                        }
                        is EstadoAtualizacao.Instalando -> {
                            Text(tr("Confirme a instalação"), style = MaterialTheme.typography.titleMedium)
                            Text(tr("O Android vai pedir para você aceitar a atualização para a versão {0}.", estado.versao.nome), style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = aoCancelarInstalacao, Modifier.heightIn(min = 48.dp)) { Text(tr("O pedido não apareceu")) }
                        }
                        is EstadoAtualizacao.SemPermissao -> {
                            Text(tr("Falta uma permissão"), style = MaterialTheme.typography.titleMedium)
                            Text(
                                tr("Para instalar a versão {0}, o Android precisa deixar o Kiri instalar apps. Ative na tela que vai abrir e volte aqui.", estado.versao.nome),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Button(
                                onClick = { ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${ctx.packageName}".toUri())) },
                                Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            ) { Text(tr("Abrir a permissão")) }
                        }
                        is EstadoAtualizacao.Erro -> {
                            Text(tr("Não deu certo"), style = MaterialTheme.typography.titleMedium)
                            Text(estado.texto, style = MaterialTheme.typography.bodyMedium)
                            Button(onClick = { estado.versao?.let(aoAtualizar) ?: aoProcurar() }, Modifier.heightIn(min = 48.dp)) { Text(tr("Tentar de novo")) }
                        }
                        is EstadoAtualizacao.Ocioso -> {
                            Text(tr("Versão {0}", versaoAtual), style = MaterialTheme.typography.titleMedium)
                            Button(onClick = aoProcurar, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(tr("Procurar atualização")) }
                        }
                    }
                }
            }
        }
        Grupo(tr("Avisos")) {
            Interruptor(tr("Avisar de versão nova"), tr("Procura ao abrir o app, no máximo a cada 6 horas"), avisar, aoMudarAvisar)
        }
    }
}

@Composable
private fun Detalhe(v: VersaoNova, atual: String) {
    Text(tr("Versão {0} disponível", v.nome), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    val mb = v.tamanho / 1_048_576f
    Text(
        if (v.tamanho > 0) tr("Você está na {0}. Download de {1} MB.", atual, "%.0f".format(mb)) else tr("Você está na {0}.", atual),
        style = MaterialTheme.typography.bodyMedium,
    )
    val notas = v.notas.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(8).joinToString("\n") { it.removePrefix("### ").removePrefix("## ") }
    if (notas.isNotEmpty()) Text(notas, style = MaterialTheme.typography.bodyMedium)
}
