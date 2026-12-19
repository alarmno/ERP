package com.aq.sanadat.domain

import java.math.BigDecimal
import java.math.RoundingMode

/** Exact decimal arithmetic for persisted monetary values. Never use Double for money. */
@JvmInline
value class Money private constructor(val amount: BigDecimal) : Comparable<Money> {
    override fun compareTo(other: Money): Int = amount.compareTo(other.amount)
    operator fun plus(other: Money) = of(amount.add(other.amount))
    operator fun minus(other: Money) = of(amount.subtract(other.amount))
    fun canonical(scale: Int = 4): String = amount.setScale(scale, RoundingMode.HALF_EVEN).stripTrailingZeros().toPlainString()

    companion object {
        val ZERO = Money(BigDecimal.ZERO)
        fun of(value: BigDecimal): Money = Money(value)
        fun parse(value: String): Money = Money(value.toBigDecimal())
    }
}
