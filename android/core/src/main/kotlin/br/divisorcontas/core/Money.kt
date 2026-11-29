package br.divisorcontas.core

// Value object: dinheiro sempre em centavos inteiros, nunca Double.
data class Money(val cents: Long) : Comparable<Money> {
    operator fun plus(other: Money) = Money(cents + other.cents)
    operator fun minus(other: Money) = Money(cents - other.cents)
    operator fun unaryMinus() = Money(-cents)
    operator fun times(n: Int) = Money(cents * n)
    override fun compareTo(other: Money) = cents.compareTo(other.cents)

    val isPositive get() = cents > 0
    val isZero get() = cents == 0L
    val isNegative get() = cents < 0

    // Divide em n parcelas que somam o total; os centavos que sobram vão para as primeiras
    fun split(n: Int): List<Money> {
        val parcela = cents / n
        val resto = cents % n
        return List(n) { idx -> if (idx < resto) Money(parcela + 1) else Money(parcela) }
    }

    override fun toString(): String {
        val absoluto = kotlin.math.abs(cents)
        val texto = "R$ ${absoluto / 100},${(absoluto % 100).toString().padStart(2, '0')}"
        return if (cents < 0) "-$texto" else texto
    }

    companion object {
        val ZERO = Money(0)
        private val FORMATO = Regex("""\A([0-9]+\.[0-9]{2}|[0-9]+,[0-9]{2}|[0-9]+)\z""")

        // "12,34", "12.34" ou "12"
        fun parse(texto: String): Money {
            require(FORMATO.matches(texto)) { "valor inválido: $texto" }
            val partes = texto.split('.', ',')
            val inteiro = partes[0].toLong()
            val decimal = partes.getOrNull(1)?.toLong() ?: 0
            return Money(inteiro * 100 + decimal)
        }
    }
}

fun Iterable<Money>.sum(): Money = fold(Money.ZERO, Money::plus)
