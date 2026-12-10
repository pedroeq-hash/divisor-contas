package br.divisorcontas.core

import java.security.SecureRandom
import java.time.LocalDate

// Erro de quem usa o app (campo vazio, valor errado...): a mensagem vai direto para a tela
class EntradaInvalida(mensagem: String) : Exception(mensagem)

// O que o form de compra manda (criação e edição). Valores ficam como texto até validar.
data class LinhaItem(val description: String = "", val amount: String = "", val participantIds: Set<String> = emptySet())
data class FormCompra(val payerId: String?, val date: LocalDate, val store: String, val items: List<LinhaItem>)

// As regras que no app Ruby ficavam no app.rb: cada operação lê, altera e grava o arquivo.
class Divisor(
    private val store: JsonStore,
    private val novoId: () -> String = ::idAleatorio,
    private val hoje: () -> LocalDate = LocalDate::now,
) {
    var estado: Estado = store.load()
        private set

    fun tab(id: String) = estado.tabs.find { it.id == id }
    fun abertas() = estado.tabs.filter { it.isOpen }
    fun historico() = estado.tabs.sortedWith(
        compareBy<Tab> { if (it.isOpen) 0 else 1 }.thenByDescending { it.closedAt ?: it.createdAt })
    fun contasDe(pessoa: Person) = estado.tabs.filter { pessoa in it.members }

    fun addPerson(nome: String): Person = alterar { e ->
        val limpo = nome.trim()
        if (limpo.isEmpty() || e.people.any { it.name.equals(limpo, ignoreCase = true) }) falhar("Nome vazio ou já cadastrado.")
        Person(novoId(), limpo).also { e.people += it }
    }

    // Troca o Person por um novo com o mesmo id; ao recarregar, as contas pegam o nome novo
    fun renamePerson(id: String, nome: String) = alterar { e ->
        val limpo = nome.trim()
        val posicao = e.people.indexOfFirst { it.id == id }
        if (posicao < 0) falhar("Pessoa não encontrada.")
        val outra = e.people.any { it.id != id && it.name.equals(limpo, ignoreCase = true) }
        if (limpo.isEmpty() || outra) falhar("Nome vazio ou já usado por outra pessoa.")
        e.people[posicao] = Person(id, limpo)
    }

    fun deletePerson(id: String) = alterar { e ->
        val pessoa = e.people.find { it.id == id } ?: falhar("Pessoa não encontrada.")
        val contas = e.tabs.filter { pessoa in it.members }.map { it.name }
        if (contas.isNotEmpty()) {
            falhar("${pessoa.name} participa de: ${contas.joinToString(", ")}. Só dá para excluir quem não está em nenhuma conta.")
        }
        e.people.remove(pessoa)
    }

    fun createTab(nome: String, memberIds: Collection<String>): Tab = alterar { e ->
        val membros = e.people.filter { it.id in memberIds }
        if (nome.isBlank() || membros.isEmpty()) falhar("A conta precisa de nome e de pelo menos um membro.")
        Tab(novoId(), nome.trim(), membros).also { e.tabs += it }
    }

    fun addPurchase(tabId: String, form: FormCompra): Purchase = alterar { e ->
        val tab = achar(e, tabId)
        compraDoForm(tab, novoId(), form).also(tab::addPurchase)
    }

    fun replacePurchase(tabId: String, purchaseId: String, form: FormCompra) = alterar { e ->
        val tab = achar(e, tabId)
        tab.replacePurchase(compraDoForm(tab, purchaseId, form))
    }

    fun removePurchase(tabId: String, purchaseId: String) = alterar { e -> achar(e, tabId).removePurchase(purchaseId) }

    fun closeTab(tabId: String) = alterar { e -> achar(e, tabId).close() }

    fun exportar(): String = EstadoJson.encode(estado)

    // Substitui tudo pelo backup; se o arquivo for inválido, nada muda
    fun importar(texto: String) {
        val novo = try {
            EstadoJson.decode(texto)
        } catch (e: IllegalArgumentException) {
            throw EntradaInvalida(e.message ?: "Backup inválido.")
        }
        store.save(novo)
        estado = store.load()
    }

    // Altera o estado e grava; recarrega do arquivo para todos os objetos verem a mesma versão.
    // Se algo falhar no meio, volta para o que está gravado.
    private fun <T> alterar(bloco: (Estado) -> T): T {
        try {
            val resultado = bloco(estado)
            store.save(estado)
            return resultado
        } catch (e: IllegalArgumentException) {
            throw EntradaInvalida(e.message ?: "Operação inválida.")
        } finally {
            estado = store.load()
        }
    }

    private fun achar(e: Estado, tabId: String) = e.tabs.find { it.id == tabId } ?: falhar("Conta não encontrada.")

    // Monta uma Purchase com os campos do form
    private fun compraDoForm(tab: Tab, id: String, form: FormCompra): Purchase {
        val porId = tab.members.associateBy { it.id }
        val pagador = form.payerId?.let(porId::get) ?: falhar("Escolha quem pagou.")

        val linhas = form.items.filter { it.amount.isNotBlank() }
        if (linhas.isEmpty()) falhar("Informe pelo menos um item com valor.")

        val itens = linhas.map { linha ->
            val participantes = tab.members.filter { it.id in linha.participantIds }
            val descricao = linha.description.trim()
            if (participantes.isEmpty()) falhar("Marque quem participa de \"${descricao.ifEmpty { "item" }}\".")
            val valor = parseValor(linha.amount)
            if (!valor.isPositive) falhar("Valor precisa ser maior que zero.")
            Item(descricao.ifEmpty { "Item" }, valor, participantes)
        }
        return Purchase(id, pagador, form.date, itens, form.store.trim().ifEmpty { null })
    }

    companion object {
        // Campo de valor que preenche da direita para a esquerda: os dígitos digitados são
        // centavos ("25" → "R$ 0,25"). Recebe o texto do campo depois da tecla.
        fun digitarValor(texto: String): String {
            val digitos = texto.filter(Char::isDigit).trimStart('0').take(10)
            return if (digitos.isEmpty()) "" else Money(digitos.toLong()).toString()
        }

        // Aceita "12", "12,5", "12,50", "12.50", "R$ 1.234,56"
        fun parseValor(texto: String): Money {
            var limpo = texto.replace(Regex("""R\$|\s"""), "")
            if (limpo.contains(",")) limpo = limpo.replace(".", "")
            limpo = limpo.replace(Regex("""[.,](\d)$""")) { ",${it.groupValues[1]}0" }
            return try {
                Money.parse(limpo)
            } catch (e: IllegalArgumentException) {
                throw EntradaInvalida("Valor inválido: \"$texto\"")
            }
        }

        // Frase curta para o cartão da conta: quem deve o quê
        fun resumo(tab: Tab): String {
            val transferencias = tab.transfers()
            return when (transferencias.size) {
                0 -> if (tab.purchases.isEmpty()) "Nenhuma compra ainda" else "Tudo quite"
                1 -> transferencias.first().let { "${it.from} paga ${it.amount} a ${it.to}" }
                else -> "${transferencias.size} transferências para quitar"
            }
        }

        // Texto para colar no WhatsApp do grupo
        fun textoTransferencias(tab: Tab) =
            (listOf("Conta ${tab.name}: para quitar") + tab.transfers().map { "• ${it.from} paga ${it.amount} a ${it.to}" })
                .joinToString("\n")

        // Compra já lançada com a mesma loja, data e total (ex.: o mesmo QR lido duas vezes).
        // Form com valor que não dá para ler fica para a validação normal do lançamento.
        fun compraParecida(tab: Tab, form: FormCompra): Purchase? {
            val total = try {
                form.items.filter { it.amount.isNotBlank() }.map { parseValor(it.amount) }.sum()
            } catch (e: EntradaInvalida) {
                return null
            }
            val loja = form.store.trim().lowercase()
            return tab.purchases.find {
                it.date == form.date && it.total == total && it.store.orEmpty().trim().lowercase() == loja
            }
        }

        fun rascunhoVazio(tab: Tab, hoje: LocalDate) =
            FormCompra(null, hoje, "", listOf(LinhaItem(participantIds = tab.members.map { it.id }.toSet())))

        fun rascunhoDe(compra: Purchase) = FormCompra(
            payerId = compra.payer.id,
            date = compra.date,
            store = compra.store.orEmpty(),
            items = compra.items.map { LinhaItem(it.description, it.amount.toString(), it.participants.map { p -> p.id }.toSet()) },
        )

        // Form preenchido com a nota lida (não grava nada) e, se for o caso, o aviso de desconto
        fun rascunhoDaNota(tab: Tab, nota: NfceReader.Nota, hoje: LocalDate): Pair<FormCompra, String?> {
            val todos = tab.members.map { it.id }.toSet()
            val rascunho = FormCompra(null, nota.date ?: hoje, nota.store.orEmpty(),
                nota.items.map { LinhaItem(it.description, it.amount.toString(), todos) })
            val soma = nota.items.map { it.amount }.sum()
            val aviso = if (nota.total != null && nota.total != soma) {
                "Os itens somam $soma, mas o valor pago foi ${nota.total} (desconto ou acréscimo). Ajuste algum item antes de lançar."
            } else null
            return rascunho to aviso
        }
    }
}

private fun falhar(mensagem: String): Nothing = throw EntradaInvalida(mensagem)

private fun idAleatorio(): String {
    val bytes = ByteArray(4).also { SecureRandom().nextBytes(it) }
    return bytes.joinToString("") { "%02x".format(it) }
}
