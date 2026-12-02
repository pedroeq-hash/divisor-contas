package br.divisorcontas

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.divisorcontas.core.Divisor
import br.divisorcontas.core.EntradaInvalida
import br.divisorcontas.core.Estado
import br.divisorcontas.core.FormCompra
import java.time.LocalDate
import android.util.Log
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment

// Uma tela por rota do app.rb
sealed interface Tela {
    data object Contas : Tela
    data object Pessoas : Tela
    data object Historico : Tela
    data class Conta(val tabId: String) : Tela
    data class NovaConta(val modeloId: String? = null) : Tela
    data class NovaCompra(val tabId: String, val rascunho: FormCompra? = null, val aviso: String? = null) : Tela
    data class EditarCompra(val tabId: String, val purchaseId: String) : Tela
}

const val LOG = "Divisor"

// Cada tela vira um texto curto. O form de uma nota já lida não é guardado (volta a nova compra vazia).
private fun codificar(tela: Tela): String = when (tela) {
    Tela.Contas -> "contas"
    Tela.Pessoas -> "pessoas"
    Tela.Historico -> "historico"
    is Tela.Conta -> "conta|${tela.tabId}"
    is Tela.NovaConta -> "novaconta|${tela.modeloId.orEmpty()}"
    is Tela.NovaCompra -> "novacompra|${tela.tabId}"
    is Tela.EditarCompra -> "editar|${tela.tabId}|${tela.purchaseId}"
}

private fun decodificar(texto: String): Tela {
    val partes = texto.split("|")
    return when (partes[0]) {
        "pessoas" -> Tela.Pessoas
        "historico" -> Tela.Historico
        "conta" -> Tela.Conta(partes[1])
        "novaconta" -> Tela.NovaConta(partes[1].ifEmpty { null })
        "novacompra" -> Tela.NovaCompra(partes[1])
        "editar" -> Tela.EditarCompra(partes[1], partes[2])
        else -> Tela.Contas
    }
}

private val SalvarPilha = listSaver<SnapshotStateList<Tela>, String>(
    save = { pilha -> pilha.map(::codificar) },
    restore = { salvos -> salvos.map(::decodificar).toMutableStateList() },
)

// Nome curto da tela para o registro (sem os dados do form)
private fun descrever(tela: Tela) = when (tela) {
    is Tela.NovaCompra -> "NovaCompra(${tela.tabId}, nota=${tela.rascunho != null})"
    else -> tela.toString()
}

// O que toda tela recebe: o estado atual e como agir sobre ele
class Contexto(
    val divisor: Divisor,
    val estado: Estado,
    val ir: (Tela) -> Unit,
    val voltar: () -> Unit,
    val trocar: (Tela) -> Unit,
    // Roda uma operação do Divisor; erro de entrada vira o diálogo de erro. Devolve se deu certo.
    val fazer: (() -> Unit) -> Boolean,
    val avisar: (String) -> Unit,
    val tema: EscolhaTema,
    val mudarTema: (EscolhaTema) -> Unit,
)

@Composable
fun App(divisor: Divisor) {
    val context = LocalContext.current
    var tema by remember { mutableStateOf(lerTema(context)) }
    Tema(tema) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Navegacao(divisor, tema) { escolha ->
                salvarTema(context, escolha)
                tema = escolha
            }
        }
    }
}

@Composable
private fun Navegacao(divisor: Divisor, tema: EscolhaTema, mudarTema: (EscolhaTema) -> Unit) {
    // Salva a pilha: o Android (Samsung, com a câmera aberta) às vezes encerra o app para liberar memória,
    // e na volta ele tem de reabrir na mesma tela para receber a foto
    val pilha = rememberSaveable(saver = SalvarPilha) { mutableStateListOf<Tela>(Tela.Contas) }
    var estado by remember { mutableStateOf(divisor.estado) }
    var erro by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    val ctx = Contexto(
        divisor = divisor,
        estado = estado,
        ir = { pilha.add(it) },
        voltar = { if (pilha.size > 1) pilha.removeAt(pilha.lastIndex) },
        trocar = { pilha[pilha.lastIndex] = it },
        fazer = { acao ->
            try {
                acao()
                true
            } catch (e: EntradaInvalida) {
                erro = e.message
                false
            } finally {
                estado = divisor.estado
            }
        },
        avisar = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() },
        tema = tema,
        mudarTema = mudarTema,
    )

    BackHandler(enabled = pilha.size > 1) {
        Log.i(LOG, "voltar do sistema")
        ctx.voltar()
    }

    // Registro para depurar pelo cabo: adb logcat -s Divisor
    LaunchedEffect(pilha.toList()) { Log.i(LOG, "telas: ${pilha.joinToString(" > ") { descrever(it) }}") }
    LaunchedEffect(erro) { erro?.let { Log.i(LOG, "erro mostrado: $it") } }

    when (val tela = pilha.last()) {
        Tela.Contas, Tela.Pessoas, Tela.Historico -> TelaPrincipal(ctx, tela) { escolhida ->
            pilha.clear()
            pilha.add(escolhida)
        }
        is Tela.Conta -> TelaConta(ctx, tela.tabId)
        is Tela.NovaConta -> TelaNovaConta(ctx, tela.modeloId)
        is Tela.NovaCompra -> TelaNovaCompra(ctx, tela)
        is Tela.EditarCompra -> TelaEditarCompra(ctx, tela)
    }

    erro?.let { mensagem ->
        AlertDialog(
            onDismissRequest = { erro = null },
            confirmButton = { TextButton(onClick = { erro = null }) { Text("Entendi") } },
            title = { Text("Não deu certo") },
            text = { Text(mensagem) },
        )
    }
}

// Contas / Pessoas / Histórico, com as abas embaixo e o menu de backup em cima
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TelaPrincipal(ctx: Contexto, tela: Tela, mudarAba: (Tela) -> Unit) {
    val titulo = when (tela) {
        Tela.Pessoas -> "Pessoas"
        Tela.Historico -> "Histórico"
        else -> "Contas"
    }
    Scaffold(
        topBar = { TopAppBar(title = { Text(titulo) }, actions = { MenuBackup(ctx) }) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(tela == Tela.Contas, { mudarAba(Tela.Contas) },
                    icon = { Icon(Icons.AutoMirrored.Filled.List, null) }, label = { Text("Contas") })
                NavigationBarItem(tela == Tela.Pessoas, { mudarAba(Tela.Pessoas) },
                    icon = { Icon(Icons.Filled.Person, null) }, label = { Text("Pessoas") })
                NavigationBarItem(tela == Tela.Historico, { mudarAba(Tela.Historico) },
                    icon = { Icon(Icons.Filled.DateRange, null) }, label = { Text("Histórico") })
            }
        },
    ) { margens ->
        when (tela) {
            Tela.Pessoas -> TelaPessoas(ctx, margens)
            Tela.Historico -> TelaHistorico(ctx, margens)
            else -> TelaContas(ctx, margens)
        }
    }
}

// Exportar e importar o state.json: desinstalar o app apaga os dados, então o backup é a garantia
@Composable
private fun MenuBackup(ctx: Contexto) {
    val context = LocalContext.current
    var aberto by remember { mutableStateOf(false) }
    var paraImportar by remember { mutableStateOf<String?>(null) }
    var escolherTema by remember { mutableStateOf(false) }

    val exportar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        context.contentResolver.openOutputStream(uri)?.use { it.write(ctx.divisor.exportar().toByteArray(Charsets.UTF_8)) }
        ctx.avisar("Backup salvo")
    }
    val importar = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        paraImportar = context.contentResolver.openInputStream(uri)?.use { String(it.readBytes(), Charsets.UTF_8) }
    }

    IconButton(onClick = { aberto = true }) { Icon(Icons.Filled.MoreVert, "Mais opções") }
    DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
        DropdownMenuItem(text = { Text("Exportar backup") }, onClick = {
            aberto = false
            exportar.launch("divisor-contas-${LocalDate.now()}.json")
        })
        DropdownMenuItem(text = { Text("Importar backup") }, onClick = {
            aberto = false
            importar.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
        })
        HorizontalDivider()
        DropdownMenuItem(text = { Text("Tema: ${ctx.tema.nome.lowercase()}") }, onClick = {
            aberto = false
            escolherTema = true
        })
    }

    if (escolherTema) {
        AlertDialog(
            onDismissRequest = { escolherTema = false },
            title = { Text("Tema") },
            text = {
                Column {
                    EscolhaTema.entries.forEach { opcao ->
                        Row(Modifier.fillMaxWidth().clickable { ctx.mudarTema(opcao); escolherTema = false }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = ctx.tema == opcao, onClick = { ctx.mudarTema(opcao); escolherTema = false })
                            Text(opcao.nome)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { escolherTema = false }) { Text("Fechar") } },
        )
    }

    paraImportar?.let { texto ->
        AlertDialog(
            onDismissRequest = { paraImportar = null },
            title = { Text("Importar backup?") },
            text = { Text("Todas as pessoas e contas deste celular serão trocadas pelas do arquivo.") },
            dismissButton = { TextButton(onClick = { paraImportar = null }) { Text("Cancelar") } },
            confirmButton = {
                TextButton(onClick = {
                    paraImportar = null
                    if (ctx.fazer { ctx.divisor.importar(texto) }) ctx.avisar("Backup importado")
                }) { Text("Importar") }
            },
        )
    }
}

// Cabeçalho das telas internas: voltar + contexto + título (+ menu opcional), como o _topo.erb
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Topo(ctx: Contexto, contexto: String, titulo: String, voltar: () -> Unit = ctx.voltar, menu: @Composable () -> Unit = {}) {
    TopAppBar(
        navigationIcon = { IconButton(onClick = voltar) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
        title = {
            Column {
                Text(contexto, style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Text(titulo, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        actions = { menu() },
    )
}

// Voltar de um form: com algo preenchido, pergunta antes de descartar (botão do topo e voltar do sistema).
// Devolve a função que o botão de voltar do topo deve chamar.
@Composable
fun confirmarSaida(ctx: Contexto, alterado: Boolean): () -> Unit {
    var perguntar by remember { mutableStateOf(false) }
    BackHandler(enabled = alterado) { perguntar = true }
    if (perguntar) {
        AlertDialog(
            onDismissRequest = { perguntar = false },
            title = { Text("Sair sem salvar?") },
            text = { Text("O que você preencheu nesta tela vai ser perdido.") },
            dismissButton = { TextButton(onClick = { perguntar = false }) { Text("Continuar editando") } },
            confirmButton = {
                TextButton(onClick = { perguntar = false; ctx.voltar() }) {
                    Text("Sair", color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                }
            },
        )
    }
    return { if (alterado) perguntar = true else ctx.voltar() }
}

// Coluna rolável com a margem do Scaffold e o respiro lateral das telas
@Composable
fun Conteudo(margens: PaddingValues, conteudo: @Composable ColumnScope.() -> Unit) {
    Column(
        // Com edge-to-edge o adjustResize não encolhe a tela; o imePadding desconta o teclado
        Modifier.padding(margens).consumeWindowInsets(margens).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        content = conteudo,
    )
}
