package br.divisorcontas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import android.content.Intent
import androidx.compose.material.icons.filled.Share
import br.divisorcontas.core.Divisor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.divisorcontas.core.Tab

@Composable
fun TelaConta(ctx: Contexto, tabId: String) {
    val tab = ctx.estado.tabs.find { it.id == tabId } ?: return TelaNaoEncontrada(ctx, "Conta não encontrada.")
    var confirmarFechar by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { Topo(ctx, "Conta", tab.name) { MenuConta(ctx, tab) { confirmarFechar = true } } },
        bottomBar = {
            if (tab.isOpen) {
                Surface(tonalElevation = 3.dp) {
                    Button(onClick = { ctx.ir(Tela.NovaCompra(tab.id)) },
                        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
                        Icon(Icons.Filled.Add, null)
                        Text("Nova compra")
                    }
                }
            }
        },
    ) { margens ->
        Conteudo(margens) {
            Cartao {
                Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Sutil("Total da conta")
                    Text(tab.total.toString(), fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    Sutil("${plural(tab.purchases.size, "compra", "compras")} · ${tab.members.joinToString(", ")}")
                    if (tab.isClosed) Selo("Fechada em ${dataBr(tab.closedAt)}", TipoSelo.NEUTRO)
                }
            }

            RotuloSecao("Para quitar")
            val transferencias = tab.transfers()
            if (transferencias.isEmpty()) {
                CaixaVazia(if (tab.purchases.isEmpty()) "Nenhuma compra ainda." else "Tudo quite.")
            } else {
                Cartao {
                    Column {
                        transferencias.forEachIndexed { i, t ->
                            if (i > 0) HorizontalDivider()
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(t.from.name, fontWeight = FontWeight.SemiBold)
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, "paga para", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(t.to.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text(t.amount.toString(), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                val context = LocalContext.current
                TextButton(onClick = {
                    // Abre a folha de compartilhar do Android: WhatsApp, copiar, etc.
                    val envio = Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, Divisor.textoTransferencias(tab))
                    context.startActivity(Intent.createChooser(envio, "Enviar transferências"))
                }, modifier = Modifier.align(Alignment.End)) {
                    Icon(Icons.Filled.Share, null)
                    Text("Enviar", modifier = Modifier.padding(start = 8.dp))
                }
            }

            RotuloSecao("Saldos")
            Saldos(tab)

            RotuloSecao("Compras")
            if (tab.purchases.isEmpty()) CaixaVazia("Nenhuma compra lançada.")
            tab.purchases.sortedByDescending { it.date }.forEach { c ->
                Cartao(if (tab.isOpen) ({ ctx.ir(Tela.EditarCompra(tab.id, c.id)) }) else null) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(c.store ?: c.items.first().description, fontWeight = FontWeight.SemiBold, maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                            Sutil("${diaMes(c.date)} · pago por ${c.payer} · ${plural(c.items.size, "item", "itens")}")
                        }
                        Text(c.total.toString(), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
                        if (tab.isOpen) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (confirmarFechar) {
        val faltam = tab.transfers().size
        AlertDialog(
            onDismissRequest = { confirmarFechar = false },
            title = { Text("Fechar a conta ${tab.name}?") },
            text = {
                Text("Ela vai para o histórico e não aceita mais compras." +
                    if (faltam > 0) " Ainda ${if (faltam == 1) "falta 1 transferência" else "faltam $faltam transferências"} para quitar." else "")
            },
            dismissButton = { TextButton(onClick = { confirmarFechar = false }) { Text("Cancelar") } },
            confirmButton = {
                TextButton(onClick = { confirmarFechar = false; ctx.fazer { ctx.divisor.closeTab(tab.id) } }) {
                    Text("Fechar conta", color = MaterialTheme.colorScheme.error)
                }
            },
        )
    }
}

@Composable
private fun MenuConta(ctx: Contexto, tab: Tab, fechar: () -> Unit) {
    var aberto by remember { mutableStateOf(false) }
    IconButton(onClick = { aberto = true }) { Icon(Icons.Filled.MoreVert, "Mais ações da conta") }
    DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
        DropdownMenuItem(text = { Text("Duplicar conta") }, onClick = { aberto = false; ctx.ir(Tela.NovaConta(tab.id)) })
        if (tab.isOpen) {
            DropdownMenuItem(text = { Text("Fechar conta", color = MaterialTheme.colorScheme.error) },
                onClick = { aberto = false; fechar() })
        }
    }
}

// Quem recebe (verde), quem deve (laranja) e quem está quite, do maior saldo para o menor
@Composable
private fun Saldos(tab: Tab) {
    val cores = MaterialTheme.colorScheme
    Cartao {
        Column {
            tab.balances().entries.sortedByDescending { it.value.cents }.forEachIndexed { i, (pessoa, saldo) ->
                if (i > 0) HorizontalDivider()
                val (tipo, cor) = when {
                    saldo.isPositive -> "recebe" to cores.primary
                    saldo.isNegative -> "deve" to cores.tertiary
                    else -> "quite" to cores.onSurfaceVariant
                }
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(pessoa.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(tipo, color = cor, modifier = Modifier.padding(end = 12.dp))
                    Text((if (saldo.isNegative) -saldo else saldo).toString(), fontWeight = FontWeight.SemiBold, color = cor)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TelaNovaConta(ctx: Contexto, modeloId: String?) {
    val modelo = modeloId?.let { id -> ctx.estado.tabs.find { it.id == id } }
    val pessoas = ctx.estado.people
    val nomeInicial = remember { modelo?.name.orEmpty() }
    val membrosIniciais = remember { modelo?.members?.map { it.id }?.toSet() ?: pessoas.map { it.id }.toSet() }
    var nome by remember { mutableStateOf(nomeInicial) }
    var membros by remember { mutableStateOf(membrosIniciais) }
    val sair = confirmarSaida(ctx, nome != nomeInicial || membros != membrosIniciais)

    Scaffold(
        topBar = { Topo(ctx, "Contas", if (modelo != null) "Duplicar conta" else "Nova conta", sair) },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Button(
                    onClick = {
                        var criada: Tab? = null
                        if (ctx.fazer { criada = ctx.divisor.createTab(nome, membros) }) ctx.trocar(Tela.Conta(criada!!.id))
                    },
                    enabled = pessoas.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                ) { Text("Criar conta") }
            }
        },
    ) { margens ->
        Conteudo(margens) {
            OutlinedTextField(nome, { nome = it }, label = { Text("Nome da conta") }, placeholder = { Text("Casa, Rolê de sexta...") },
                supportingText = { Text("Ex.: Casa, Rolê de sexta, Viagem") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            RotuloSecao("Quem participa")
            if (pessoas.isEmpty()) Sutil("Ninguém cadastrado ainda.")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pessoas.forEach { p ->
                    FilterChip(selected = p.id in membros, onClick = { membros = if (p.id in membros) membros - p.id else membros + p.id },
                        label = { Text(p.name) })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Sutil("Falta alguém?")
                TextButton(onClick = { ctx.ir(Tela.Pessoas) }) { Text("Cadastre em Pessoas") }
            }
        }
    }
}
