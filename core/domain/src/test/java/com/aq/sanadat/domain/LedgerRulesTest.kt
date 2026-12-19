package com.aq.sanadat.domain

import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertFailsWith

class LedgerRulesTest {
    @Test fun acceptsBalancedEntryUsingExactDecimals() {
        LedgerRules.validate(listOf(
            JournalLineDraft("1110", BigDecimal("12.30"), BigDecimal.ZERO),
            JournalLineDraft("4100", BigDecimal.ZERO, BigDecimal("12.30"))
        ))
    }

    @Test fun rejectsUnbalancedEntry() {
        assertFailsWith<IllegalArgumentException> {
            LedgerRules.validate(listOf(
                JournalLineDraft("1110", BigDecimal("12.30"), BigDecimal.ZERO),
                JournalLineDraft("4100", BigDecimal.ZERO, BigDecimal("12.29"))
            ))
        }
    }

    @Test fun rejectsLineWithDebitAndCreditTogether() {
        assertFailsWith<IllegalArgumentException> {
            LedgerRules.validate(listOf(
                JournalLineDraft("1110", BigDecimal("5"), BigDecimal("5")),
                JournalLineDraft("4100", BigDecimal.ZERO, BigDecimal("5"))
            ))
        }
    }
}
