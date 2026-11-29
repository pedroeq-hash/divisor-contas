package br.divisorcontas.core

import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.temporal.ChronoUnit

// Identidade: igualdade só pelo id (o nome pode mudar)
class Person(val id: String, val name: String) {
    override fun equals(other: Any?) = other is Person && other.id == id
    override fun hashCode() = id.hashCode()
    override fun toString() = name
}

class Item(val description: String, val amount: Money, val participants: List<Person>) {
    init {
        require(amount.isPositive) { "amount precisa ser Money positivo" }
        require(participants.isNotEmpty()) { "participants não pode estar vazio" }
    }

    fun shares(): Map<Person, Money> = participants.zip(amount.split(participants.size)).toMap()
}

class Purchase(
    val id: String,
    val payer: Person,
    val date: LocalDate,
    val items: List<Item>,
    val store: String? = null,
) {
    init {
        require(items.isNotEmpty()) { "a compra precisa de pelo menos um item" }
    }

    val total get() = items.map { it.amount }.sum()

    // Quanto cada participante deve nesta compra
    fun shares(): Map<Person, Money> = somar(items.map { it.shares() })

    val participants get() = items.flatMap { it.participants }.distinct()
}

class Ledger(val purchases: List<Purchase>) {
    val people get() = (purchases.map { it.payer } + purchases.flatMap { it.participants }).distinct()

    // Saldo de cada pessoa: quanto pagou menos quanto consumiu (soma = zero)
    fun balances(): Map<Person, Money> {
        val credito = purchases.map { mapOf(it.payer to it.total) }
        val debito = purchases.map { compra -> compra.shares().mapValues { -it.value } }
        return somar(credito + debito)
    }
}

data class Transfer(val from: Person, val to: Person, val amount: Money) {
    override fun toString() = "$from → $to: $amount"
}

class Settlement(val balances: Map<Person, Money>) {
    init {
        require(balances.values.sum().isZero) { "Soma de saldos diferente de zero" }
    }

    // Guloso: o maior devedor paga ao maior credor até zerar todo mundo
    val transfers: List<Transfer> by lazy {
        val saldos = LinkedHashMap(balances)
        val lista = mutableListOf<Transfer>()
        while (saldos.values.any { !it.isZero }) {
            val credor = saldos.entries.maxBy { it.value }.key
            val devedor = saldos.entries.minBy { it.value }.key
            val valor = Money(minOf(saldos.getValue(credor).cents, -saldos.getValue(devedor).cents))
            lista += Transfer(from = devedor, to = credor, amount = valor)
            saldos[credor] = saldos.getValue(credor) - valor
            saldos[devedor] = saldos.getValue(devedor) + valor
        }
        lista
    }
}

enum class TabStatus { OPEN, CLOSED }

class Tab(
    val id: String,
    val name: String,
    val members: List<Person>,
    status: TabStatus = TabStatus.OPEN,
    purchases: List<Purchase> = emptyList(),
    val createdAt: OffsetDateTime? = agora(),
    closedAt: OffsetDateTime? = null,
) {
    init {
        require(members.isNotEmpty()) { "a conta precisa de pelo menos um membro" }
    }

    var status = status
        private set
    var closedAt = closedAt
        private set
    private val compras = purchases.toMutableList()
    val purchases: List<Purchase> get() = compras.toList()

    val isOpen get() = status == TabStatus.OPEN
    val isClosed get() = status == TabStatus.CLOSED

    fun addPurchase(purchase: Purchase) {
        validarCompra(purchase)
        compras += purchase
    }

    fun replacePurchase(purchase: Purchase) {
        validarCompra(purchase)
        val posicao = compras.indexOfFirst { it.id == purchase.id }
        require(posicao >= 0) { "compra não encontrada" }
        compras[posicao] = purchase
    }

    fun removePurchase(purchaseId: String) {
        require(!isClosed) { "conta fechada não pode ser alterada" }
        compras.removeAll { it.id == purchaseId }
    }

    val total get() = compras.map { it.total }.sum()

    // Saldo de todos os membros, inclusive quem não tem movimento (zero)
    fun balances(): Map<Person, Money> = members.associateWith { Money.ZERO } + Ledger(compras).balances()

    fun transfers() = Settlement(balances()).transfers

    fun close(at: OffsetDateTime = agora()) {
        require(!isClosed) { "conta já está fechada" }
        status = TabStatus.CLOSED
        closedAt = at
    }

    private fun validarCompra(purchase: Purchase) {
        require(!isClosed) { "conta fechada não aceita compras" }
        require(purchase.payer in members) { "quem pagou não é membro da conta" }
        val fora = purchase.participants - members.toSet()
        require(fora.isEmpty()) { "não são membros da conta: ${fora.joinToString(", ")}" }
    }
}

fun agora(): OffsetDateTime = OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS)

// Soma vários mapas pessoa → valor, mantendo a ordem em que cada pessoa aparece
private fun somar(mapas: List<Map<Person, Money>>): Map<Person, Money> {
    val total = LinkedHashMap<Person, Money>()
    mapas.forEach { mapa -> mapa.forEach { (pessoa, valor) -> total[pessoa] = (total[pessoa] ?: Money.ZERO) + valor } }
    return total
}
