package br.divisorcontas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.divisorcontas.core.Divisor
import br.divisorcontas.core.Person
import br.divisorcontas.core.Tab
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

private val DATA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val DIA_MES = DateTimeFormatter.ofPattern("dd/MM")
fun dataBr(data: OffsetDateTime?) = data?.format(DATA_BR) ?: "?"
fun dataBr(data: LocalDate) = data.format(DATA_BR)
fun diaMes(data: LocalDate) = data.format(DIA_MES)
fun plural(n: Int, um: String, varios: String) = "$n ${if (n == 1) um else varios}"

@Composable
fun RotuloSecao(texto: String) {
    Text(texto.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))
}

@Composable
fun Sutil(texto: String, modifier: Modifier = Modifier) {
    Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
}

// Selo verde (quite/aberta), laranja (deve) ou neutro (fechada)
enum class TipoSelo { OK, DEVE, NEUTRO }

@Composable
fun Selo(texto: String, tipo: TipoSelo) {
    val cores = MaterialTheme.colorScheme
    val (fundo, tinta) = when (tipo) {
        TipoSelo.OK -> cores.primaryContainer to cores.onPrimaryContainer
        TipoSelo.DEVE -> cores.tertiaryContainer to cores.onTertiaryContainer
        TipoSelo.NEUTRO -> cores.surfaceVariant to cores.onSurfaceVariant
    }
    Surface(color = fundo, contentColor = tinta, shape = RoundedCornerShape(50)) {
        Text(texto, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

@Composable
fun Cartao(onClick: (() -> Unit)? = null, conteudo: @Composable () -> Unit) {
    val modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    val cores = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    if (onClick != null) Card(onClick = onClick, modifier = modifier, colors = cores) { conteudo() }
    else Card(modifier = modifier, colors = cores) { conteudo() }
}

@Composable
fun CaixaVazia(texto: String) {
    Cartao { Sutil(texto, Modifier.padding(16.dp)) }
}

@Composable
fun TelaContas(ctx: Contexto, margens: PaddingValues) {
    val abertas = ctx.estado.tabs.filter { it.isOpen }
    Conteudo(margens) {
        if (abertas.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(top = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Nenhuma conta aberta", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Sutil("Crie uma conta, escolha quem participa e comece a lançar as compras.", Modifier.padding(horizontal = 24.dp))
                Spacer(Modifier.height(24.dp))
                Button(onClick = { ctx.ir(Tela.NovaConta()) }) { Text("Criar primeira conta") }
            }
            return@Conteudo
        }
        RotuloSecao("Abertas")
        abertas.forEach { tab -> CartaoConta(tab) { ctx.ir(Tela.Conta(tab.id)) } }
        OutlinedButton(onClick = { ctx.ir(Tela.NovaConta()) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Icon(Icons.Filled.Add, null)
            Text("Nova conta")
        }
    }
}

@Composable
private fun CartaoConta(tab: Tab, onClick: () -> Unit) {
    Cartao(onClick) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row {
                Text(tab.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(tab.total.toString(), fontWeight = FontWeight.SemiBold)
            }
            Sutil("${tab.members.joinToString(", ")} · ${plural(tab.purchases.size, "compra", "compras")}")
            Selo(Divisor.resumo(tab), if (tab.transfers().isEmpty()) TipoSelo.OK else TipoSelo.DEVE)
        }
    }
}

@Composable
fun TelaHistorico(ctx: Contexto, margens: PaddingValues) {
    val tabs = ctx.divisor.historico()
    Conteudo(margens) {
        Sutil("Todas as contas, abertas e fechadas.")
        Spacer(Modifier.height(8.dp))
        if (tabs.isEmpty()) CaixaVazia("Nenhuma conta ainda.")
        tabs.forEach { tab ->
            Cartao({ ctx.ir(Tela.Conta(tab.id)) }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(tab.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false))
                            Selo(if (tab.isOpen) "Aberta" else "Fechada", if (tab.isOpen) TipoSelo.OK else TipoSelo.NEUTRO)
                        }
                        val quando = if (tab.isClosed) "fechada em ${dataBr(tab.closedAt)}" else "aberta desde ${dataBr(tab.createdAt)}"
                        Sutil("${plural(tab.purchases.size, "compra", "compras")} · $quando")
                    }
                    Text(tab.total.toString(), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
fun TelaPessoas(ctx: Contexto, margens: PaddingValues) {
    var nome by remember { mutableStateOf("") }
    Conteudo(margens) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(nome, { nome = it }, placeholder = { Text("Nome da nova pessoa") }, singleLine = true,
                modifier = Modifier.weight(1f))
            Button(onClick = { if (ctx.fazer { ctx.divisor.addPerson(nome) }) nome = "" }) { Text("Adicionar") }
        }
        Spacer(Modifier.height(12.dp))
        if (ctx.estado.people.isEmpty()) {
            CaixaVazia("Ninguém cadastrado ainda. Adicione quem divide as contas com você.")
        } else {
            ctx.estado.people.forEach { pessoa -> LinhaPessoa(ctx, pessoa) }
            Sutil("Só dá para excluir quem não está em nenhuma conta.", Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun LinhaPessoa(ctx: Contexto, pessoa: Person) {
    val contas = ctx.estado.tabs.filter { pessoa in it.members }
    var editando by remember(pessoa.id) { mutableStateOf(false) }
    var novoNome by remember(pessoa.id) { mutableStateOf(pessoa.name) }
    var confirmarExclusao by remember(pessoa.id) { mutableStateOf(false) }

    Cartao {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(pessoa.name, fontWeight = FontWeight.SemiBold)
                    Sutil(if (contas.isEmpty()) "Em nenhuma conta" else "Em ${contas.joinToString(", ") { it.name }}")
                }
                IconButton(onClick = { novoNome = pessoa.name; editando = !editando }) { Icon(Icons.Filled.Edit, "Renomear ${pessoa.name}") }
                if (contas.isEmpty()) {
                    IconButton(onClick = { confirmarExclusao = true }) {
                        Icon(Icons.Filled.Delete, "Excluir ${pessoa.name}", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            if (editando) {
                Column(Modifier.padding(end = 12.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(novoNome, { novoNome = it }, label = { Text("Novo nome") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Sutil("O nome muda em todas as contas, inclusive nas compras antigas.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { editando = false }, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                        Button(onClick = { if (ctx.fazer { ctx.divisor.renamePerson(pessoa.id, novoNome) }) editando = false },
                            modifier = Modifier.weight(1f)) { Text("Salvar") }
                    }
                }
            }
        }
    }

    if (confirmarExclusao) {
        AlertDialog(
            onDismissRequest = { confirmarExclusao = false },
            title = { Text("Excluir ${pessoa.name}?") },
            dismissButton = { TextButton(onClick = { confirmarExclusao = false }) { Text("Cancelar") } },
            confirmButton = {
                TextButton(onClick = { confirmarExclusao = false; ctx.fazer { ctx.divisor.deletePerson(pessoa.id) } }) {
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                }
            },
        )
    }
}

// Texto centralizado para telas de erro simples (conta que não existe mais, por exemplo)
@Composable
fun TelaNaoEncontrada(ctx: Contexto, texto: String) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(texto, textAlign = TextAlign.Center)
        TextButton(onClick = ctx.voltar) { Text("Voltar") }
    }
}
