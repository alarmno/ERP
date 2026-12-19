package com.aq.sanadat.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.aq.sanadat.database.entity.JournalEntryEntity
import com.aq.sanadat.database.entity.JournalLineEntity
import com.aq.sanadat.domain.JournalLineDraft
import com.aq.sanadat.domain.LedgerRules
import java.math.BigDecimal

@Dao
abstract class JournalDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertEntry(entry: JournalEntryEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertLines(lines: List<JournalLineEntity>)

    @Query("SELECT * FROM journal_entries WHERE id = :id LIMIT 1")
    abstract suspend fun findEntry(id: String): JournalEntryEntity?

    @Query("SELECT * FROM journal_lines WHERE journalEntryId = :entryId ORDER BY id")
    abstract suspend fun findLines(entryId: String): List<JournalLineEntity>

    @Query("UPDATE journal_entries SET status = 'POSTED', postedAt = :postedAt WHERE id = :id AND status = 'DRAFT'")
    abstract suspend fun markPosted(id: String, postedAt: Long): Int

    /** Validation and state transition execute in one SQLite transaction. */
    @Transaction
    open suspend fun postBalancedEntry(id: String, postedAt: Long) {
        val entry = findEntry(id) ?: error("Journal entry not found: $id")
        check(entry.status == "DRAFT") { "Only draft journal entries can be posted" }
        val lines = findLines(id)
        LedgerRules.validate(lines.map {
            JournalLineDraft(it.accountCode, BigDecimal(it.debit), BigDecimal(it.credit))
        })
        check(markPosted(id, postedAt) == 1) { "Journal entry state changed during posting" }
    }
}
