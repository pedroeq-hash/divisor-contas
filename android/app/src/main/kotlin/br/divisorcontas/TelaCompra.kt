package br.divisorcontas

import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import br.divisorcontas.core.Divisor
import br.divisorcontas.core.EntradaInvalida
import br.divisorcontas.core.FormCompra
import br.divisorcontas.core.LinhaItem
import br.divisorcontas.core.Money
import br.divisorcontas.core.NfceReader
import br.divisorcontas.core.Purchase
import br.divisorcontas.core.Tab
import br.divisorcontas.core.sum
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun TelaNovaCompra(ctx: Contexto, tela: Tela.NovaCompra) {
    val tab = ctx.estado.tabs.find { it.id == tela.tabId } ?: return TelaNaoEncontrada(ctx, "Conta não encontrada.")
    if (tab.isClosed) return TelaNaoEncontrada(ctx, "A conta está fechada.")
    val notaLida = tela.rascunho != null
    // A chave troca quando a nota é lida, para o form começar de novo com os itens dela
    val form = remember(tela.rascunho) { EstadoForm(tela.rascunho ?: Divisor.rascunhoVazio(tab, LocalDate.now())) }

    val sair = confirmarSaida(ctx, notaLida || form.alterado)

    FormularioCompra(ctx, tab, form, "Nova compra", "Lançar compra", voltar = sair,
        salvar = { ctx.divisor.addPurchase(tab.id, it) },
        repetidaDe = { Divisor.compraParecida(tab, it) }) {
        if (notaLida) {
            Aviso("Nota lida: ${plural(form.itens.size, "item", "itens")}",
                "Escolha quem pagou e desmarque quem não participa de cada item.", atencao = false)
            tela.aviso?.let { Aviso(null, it, atencao = true) }
        } else {
            LeitorNota(ctx, tab)
        }
    }
}

@Composable
fun TelaEditarCompra(ctx: Contexto, tela: Tela.EditarCompra) {
    val tab = ctx.estado.tabs.find { it.id == tela.tabId } ?: return TelaNaoEncontrada(ctx, "Conta não encontrada.")
    val compra = tab.purchases.find { it.id == tela.purchaseId } ?: return TelaNaoEncontrada(ctx, "Compra não encontrada.")
    if (tab.isClosed) return TelaNaoEncontrada(ctx, "A conta está fechada; a compra não pode ser alterada.")
    val form = remember(compra.id) { EstadoForm(Divisor.rascunhoDe(compra)) }
    var confirmarApagar by remember { mutableStateOf(false) }
    val sair = confirmarSaida(ctx, form.alterado)

    FormularioCompra(ctx, tab, form, "Editar compra", "Salvar", voltar = sair,
        salvar = { ctx.divisor.replacePurchase(tab.id, compra.id, it) },
        rodapeDoForm = {
            OutlinedButton(onClick = { confirmarApagar = true }, modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                Icon(Icons.Filled.Delete, null)
                Text("Apagar compra")
            }
        },
    ) {}

    if (confirmarApagar) {
        AlertDialog(
            onDismissRequest = { confirmarApagar = false },
            title = { Text("Apagar esta compra?") },
            dismissButton = { TextButton(onClick = { confirmarApagar = false }) { Text("Cancelar") } },
            confirmButton = {
                TextButton(onClick = {
                    confirmarApagar = false
                    if (ctx.fazer { ctx.divisor.removePurchase(tab.id, compra.id) }) ctx.voltar()
                }) { Text("Apagar", color = MaterialTheme.colorScheme.error) }
            },
        )
    }
}

// Estado editável do form; vira FormCompra na hora de salvar
private class LinhaEditavel(item: LinhaItem) {
    var descricao by mutableStateOf(item.description)
    var valor by mutableStateOf(item.amount)
    var participantes by mutableStateOf(item.participantIds)
    fun linha() = LinhaItem(descricao, valor, participantes)
}

private class EstadoForm(private val inicial: FormCompra) {
    var pagador by mutableStateOf(inicial.payerId)
    var data by mutableStateOf(inicial.date)
    var loja by mutableStateOf(inicial.store)
    val itens = mutableStateListOf<LinhaEditavel>().apply { addAll(inicial.items.map(::LinhaEditavel)) }
    fun form() = FormCompra(pagador, data, loja, itens.map { it.linha() })
    val alterado get() = form() != inicial

    // Total ao vivo: valor que ainda não dá para ler conta como zero
    val total get() = itens.map { linha ->
        try { Divisor.parseValor(linha.valor).takeIf { it.isPositive } ?: Money.ZERO } catch (e: EntradaInvalida) { Money.ZERO }
    }.sum()
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun FormularioCompra(
    ctx: Contexto,
    tab: Tab,
    form: EstadoForm,
    titulo: String,
    botao: String,
    voltar: () -> Unit,
    salvar: (FormCompra) -> Unit,
    // Só na nova compra: acha compra igual já lançada, para perguntar antes
    repetidaDe: ((FormCompra) -> Purchase?)? = null,
    rodapeDoForm: @Composable () -> Unit = {},
    topoDoForm: @Composable () -> Unit,
) {
    var escolherData by remember { mutableStateOf(false) }
    var avisoParticipante by remember { mutableStateOf(false) }
    var repetida by remember { mutableStateOf<Purchase?>(null) }
    fun salvarEVoltar() { if (ctx.fazer { salvar(form.form()) }) ctx.voltar() }

    Scaffold(
        topBar = { Topo(ctx, "Conta ${tab.name}", titulo, voltar) },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Sutil("Total")
                        Text(form.total.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Button(onClick = {
                        repetida = repetidaDe?.invoke(form.form())
                        if (repetida == null) salvarEVoltar()
                    }) { Text(botao) }
                }
            }
        },
    ) { margens ->
        Conteudo(margens) {
            topoDoForm()

            RotuloSecao("Quem pagou")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tab.members.forEach { m ->
                    FilterChip(selected = form.pagador == m.id, onClick = { form.pagador = m.id }, label = { Text(m.name) })
                }
            }

            Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { escolherData = true }) { Text(dataBr(form.data)) }
                OutlinedTextField(form.loja, { form.loja = it }, label = { Text("Loja (opcional)") },
                    placeholder = { Text("Mercado, iFood...") }, singleLine = true, modifier = Modifier.weight(1f))
            }

            RotuloSecao("Itens (${form.itens.size})")
            form.itens.forEachIndexed { n, item ->
                Cartao {
                    Column(Modifier.padding(start = 12.dp, end = 4.dp, bottom = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Item ${n + 1}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                            if (form.itens.size > 1) {
                                IconButton(onClick = { form.itens.removeAt(n) }) { Icon(Icons.Filled.Close, "Remover item ${n + 1}") }
                            } else Spacer(Modifier.height(48.dp))
                        }
                        Row(Modifier.padding(end = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(item.descricao, { item.descricao = it }, placeholder = { Text("Descrição") },
                                modifier = Modifier.weight(1.6f))
                            // Preenche da direita para a esquerda (dígitos = centavos), cursor sempre no fim
                            OutlinedTextField(TextFieldValue(item.valor, TextRange(item.valor.length)),
                                { item.valor = Divisor.digitarValor(it.text) }, placeholder = { Text("R$ 0,00") }, singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        }
                        FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            tab.members.forEach { m ->
                                val marcado = m.id in item.participantes
                                FilterChip(selected = marcado, label = { Text(m.name) }, onClick = {
                                    // Pelo menos uma pessoa precisa participar do item
                                    if (marcado && item.participantes.size == 1) avisoParticipante = true
                                    else item.participantes = if (marcado) item.participantes - m.id else item.participantes + m.id
                                })
                            }
                        }
                    }
                }
            }
            OutlinedButton(onClick = { form.itens.add(LinhaEditavel(LinhaItem(participantIds = tab.members.map { it.id }.toSet()))) },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Icon(Icons.Filled.Add, null)
                Text("Adicionar item")
            }

            rodapeDoForm()
            Spacer(Modifier.height(16.dp))
        }
    }

    repetida?.let { c ->
        AlertDialog(
            onDismissRequest = { repetida = null },
            title = { Text("Esta compra já foi lançada?") },
            text = {
                Text("Já existe nesta conta ${c.store ?: "uma compra"} de ${dataBr(c.date)}, ${c.total}, paga por ${c.payer}. " +
                    "Se for a mesma nota, lançar de novo conta o valor duas vezes.")
            },
            dismissButton = { TextButton(onClick = { repetida = null }) { Text("Cancelar") } },
            confirmButton = { TextButton(onClick = { repetida = null; salvarEVoltar() }) { Text("Lançar mesmo assim") } },
        )
    }

    if (avisoParticipante) {
        AlertDialog(onDismissRequest = { avisoParticipante = false },
            confirmButton = { TextButton(onClick = { avisoParticipante = false }) { Text("Ok") } },
            text = { Text("Pelo menos uma pessoa precisa participar do item.") })
    }

    if (escolherData) {
        // O DatePicker trabalha com meia-noite em UTC
        val estadoData = rememberDatePickerState(initialSelectedDateMillis = form.data.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { escolherData = false },
            dismissButton = { TextButton(onClick = { escolherData = false }) { Text("Cancelar") } },
            confirmButton = {
                TextButton(onClick = {
                    estadoData.selectedDateMillis?.let { form.data = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    escolherData = false
                }) { Text("Ok") }
            },
        ) { DatePicker(estadoData) }
    }
}

@Composable
private fun Aviso(titulo: String?, texto: String, atencao: Boolean) {
    val cores = MaterialTheme.colorScheme
    Surface(color = if (atencao) cores.tertiaryContainer else cores.primaryContainer,
        contentColor = if (atencao) cores.onTertiaryContainer else cores.onPrimaryContainer,
        shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(if (atencao) Icons.Filled.Warning else Icons.Filled.Check, null)
            Column {
                titulo?.let { Text(it, fontWeight = FontWeight.SemiBold) }
                Text(texto)
            }
        }
    }
}

// "Tem nota fiscal?": foto do QR ou link colado → busca na Sefaz → form preenchido (não grava nada)
@Composable
private fun LeitorNota(ctx: Contexto, tab: Tab) {
    val context = LocalContext.current
    val escopo = rememberCoroutineScope()
    var status by remember { mutableStateOf("") }
    var mostrarLink by remember { mutableStateOf(false) }
    var link by remember { mutableStateOf("") }
    var ocupado by remember { mutableStateOf(false) }

    fun buscar(url: String) {
        if (!NfceReader.urlPermitida(url)) {
            status = ""
            ctx.fazer { throw EntradaInvalida("Este link não é de uma NFC-e de Sergipe. Por enquanto só leio notas da Sefaz-SE.") }
            return
        }
        ocupado = true
        status = "Buscando a nota na Sefaz..."
        escopo.launch {
            val resultado = withContext(Dispatchers.IO) {
                try {
                    Result.success(NfceReader.parse(NfceReader.fetch(url.trim())))
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
            ocupado = false
            status = ""
            resultado.exceptionOrNull()?.let { Log.w(LOG, "nota não lida", it) }
                ?: Log.i(LOG, "nota lida: ${resultado.getOrNull()?.items?.size} itens")
            resultado.onSuccess { nota ->
                val (rascunho, aviso) = Divisor.rascunhoDaNota(tab, nota, LocalDate.now())
                ctx.trocar(Tela.NovaCompra(tab.id, rascunho, aviso))
            }.onFailure { e ->
                ctx.fazer { throw EntradaInvalida("Não consegui ler esta nota: ${e.message} Tente de novo ou lance na mão.") }
            }
        }
    }

    // A foto vai sempre para o mesmo arquivo, então o caminho não depende de nada guardado na memória:
    // se o Android fechar o app enquanto a câmera está aberta, a foto ainda é achada na volta.
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { tirou ->
        Log.i(LOG, "câmera voltou: tirou=$tirou")
        if (!tirou) return@rememberLauncherForActivityResult
        ocupado = true
        status = "Lendo o QR..."
        escopo.launch {
            val lido = withContext(Dispatchers.Default) {
                try {
                    lerQrDaFoto(context, uriDaFoto(context))
                } catch (e: Exception) {
                    Log.e(LOG, "erro ao ler a foto", e)
                    null
                }
            }
            Log.i(LOG, "QR lido: ${lido != null}")
            ocupado = false
            if (lido == null) {
                status = "Não achei o QR na foto. Tente mais perto, com o QR inteiro e nítido, ou use \"Colar link\"."
            } else {
                link = lido
                buscar(lido)
            }
        }
    }

    Cartao {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Tem nota fiscal?", fontWeight = FontWeight.SemiBold)
            Sutil("O app preenche loja, data e itens pela NFC-e.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = !ocupado, modifier = Modifier.weight(1f), onClick = {
                    Log.i(LOG, "abrindo a câmera")
                    camera.launch(uriDaFoto(context))
                }) { Text("Foto do QR") }
                OutlinedButton(enabled = !ocupado, modifier = Modifier.weight(1f), onClick = { mostrarLink = true }) { Text("Colar link") }
            }
            if (mostrarLink) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(link, { link = it }, placeholder = { Text("https://nfce.sefaz.se.gov.br/...") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), modifier = Modifier.weight(1f))
                    Button(enabled = !ocupado && link.isNotBlank(), onClick = { buscar(link) }) { Text("Ler") }
                }
            }
            if (status.isNotEmpty()) Sutil(status)
        }
    }
    Spacer(Modifier.height(4.dp))
}

