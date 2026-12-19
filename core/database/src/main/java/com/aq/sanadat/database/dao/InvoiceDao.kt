package com.aq.sanadat.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.aq.sanadat.database.entity.InvoiceEntity
import com.aq.sanadat.database.entity.InvoiceLineEntity

@Dao
abstract class InvoiceDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertInvoice(invoice: InvoiceEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertLines(lines: List<InvoiceLineEntity>)

    @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1")
    abstract suspend fun findInvoice(id: String): InvoiceEntity?

    @Query("SELECT * FROM invoice_lines WHERE invoiceId = :invoiceId ORDER BY id")
    abstract suspend fun findLines(invoiceId: String): List<InvoiceLineEntity>

    @Transaction
    open suspend fun insertDraft(invoice: InvoiceEntity, lines: List<InvoiceLineEntity>) {
        require(invoice.status == "DRAFT") { "New invoices must start as drafts" }
        require(lines.isNotEmpty()) { "An invoice must contain at least one line" }
        require(lines.all { it.invoiceId == invoice.id }) { "Invoice line ownership mismatch" }
        insertInvoice(invoice)
        insertLines(lines)
    }
}
