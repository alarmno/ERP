package com.aq.sanadat.domain

import java.math.BigDecimal

data class JournalLineDraft(val accountCode: String, val debit: BigDecimal, val credit: BigDecimal)

object LedgerRules {
    fun validate(lines: List<JournalLineDraft>) {
        require(lines.size >= 2) { "A journal entry requires at least two lines" }
        require(lines.all { it.debit.signum() >= 0 && it.credit.signum() >= 0 }) { "Debit and credit must be non-negative" }
        require(lines.all { (it.debit.signum() == 0) xor (it.credit.signum() == 0) }) {
            "Each line must contain either a debit or a credit, not both or neither"
        }
        val debit = lines.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.debit) }
        val credit = lines.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.credit) }
        require(debit.compareTo(credit) == 0) { "Journal entry is not balanced: debit=$debit credit=$credit" }
        require(debit.signum() > 0) { "Journal entry total must be positive" }
    }
}
