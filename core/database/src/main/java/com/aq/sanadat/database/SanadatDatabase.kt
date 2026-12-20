package com.aq.sanadat.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.aq.sanadat.database.dao.InventoryDao
import com.aq.sanadat.database.dao.InvoiceDao
import com.aq.sanadat.database.dao.JournalDao
import com.aq.sanadat.database.entity.*

@Database(
    entities = [
        CompanyEntity::class, RoleEntity::class, AppUserEntity::class, CompanyMembershipEntity::class, RolePermissionEntity::class,
        PartyEntity::class, AccountEntity::class, FiscalPeriodEntity::class, CurrencyEntity::class,
        ExchangeRateEntity::class, WarehouseEntity::class, ProductEntity::class, ProductUnitEntity::class,
        InventoryBalanceEntity::class, InventoryMovementEntity::class, InvoiceEntity::class,
        InvoiceLineEntity::class, CashAccountEntity::class, PaymentEntity::class,
        JournalEntryEntity::class, JournalLineEntity::class, TaxCodeEntity::class,
        DocumentSequenceEntity::class, AuditEventEntity::class, AppSettingEntity::class,
        BackupRecordEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class SanadatDatabase : RoomDatabase() {
    abstract fun journalDao(): JournalDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun inventoryDao(): InventoryDao

    companion object {
        @Volatile private var instance: SanadatDatabase? = null

        fun getInstance(context: Context): SanadatDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                SanadatDatabase::class.java,
                "aq_sanadat.db"
            ).addCallback(PostedJournalImmutabilityCallback).build().also { instance = it }
        }
    }
}

/** Installs SQLite guards that prevent mutation of posted journal entries and lines. */
object PostedJournalImmutabilityCallback : RoomDatabase.Callback() {
    private val triggers = listOf(
        """CREATE TRIGGER IF NOT EXISTS prevent_posted_journal_update BEFORE UPDATE ON journal_entries WHEN OLD.status = 'POSTED' BEGIN SELECT RAISE(ABORT, 'Posted journal entries are immutable'); END""",
        """CREATE TRIGGER IF NOT EXISTS prevent_posted_journal_delete BEFORE DELETE ON journal_entries WHEN OLD.status = 'POSTED' BEGIN SELECT RAISE(ABORT, 'Posted journal entries are immutable'); END""",
        """CREATE TRIGGER IF NOT EXISTS prevent_posted_line_insert BEFORE INSERT ON journal_lines WHEN (SELECT status FROM journal_entries WHERE id = NEW.journalEntryId) = 'POSTED' BEGIN SELECT RAISE(ABORT, 'Posted journal lines are immutable'); END""",
        """CREATE TRIGGER IF NOT EXISTS prevent_posted_line_update BEFORE UPDATE ON journal_lines WHEN (SELECT status FROM journal_entries WHERE id = OLD.journalEntryId) = 'POSTED' BEGIN SELECT RAISE(ABORT, 'Posted journal lines are immutable'); END""",
        """CREATE TRIGGER IF NOT EXISTS prevent_posted_line_delete BEFORE DELETE ON journal_lines WHEN (SELECT status FROM journal_entries WHERE id = OLD.journalEntryId) = 'POSTED' BEGIN SELECT RAISE(ABORT, 'Posted journal lines are immutable'); END"""
    )

    override fun onCreate(db: SupportSQLiteDatabase) = createTriggers(db)
    override fun onOpen(db: SupportSQLiteDatabase) = createTriggers(db)
    private fun createTriggers(db: SupportSQLiteDatabase) = triggers.forEach(db::execSQL)
}
