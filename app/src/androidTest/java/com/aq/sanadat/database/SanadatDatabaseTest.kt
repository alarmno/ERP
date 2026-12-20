package com.aq.sanadat.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aq.sanadat.database.entity.*
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import android.content.Context
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class SanadatDatabaseTest {
    private lateinit var db: SanadatDatabase
    private val companyId = "company-test"

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(), SanadatDatabase::class.java
        ).addCallback(PostedJournalImmutabilityCallback).build()
        kotlinx.coroutines.runBlocking {
            db.openHelper.writableDatabase
            db.openHelper.writableDatabase.execSQL("INSERT INTO currencies(code,nameAr,nameEn,minorUnits,isBase,isActive) VALUES('SAR','ريال','SAR',2,1,1)")
            db.openHelper.writableDatabase.execSQL("INSERT INTO companies(id,legalName,displayName,registrationNumber,taxNumber,baseCurrencyCode,fiscalYearStartMonth,createdAt,updatedAt) VALUES('company-test','Test','Test',NULL,NULL,'SAR',1,1,1)")
            db.openHelper.writableDatabase.execSQL("INSERT INTO roles(id,name,isSystem) VALUES('admin','Administrator',1)")
            db.openHelper.writableDatabase.execSQL("INSERT INTO app_users(id,displayName,email,passwordHash,roleId,isActive,mustChangePassword,lastLoginAt,createdAt) VALUES('user','Test User','test@example.invalid','test-hash','admin',1,1,NULL,1)")
            db.openHelper.writableDatabase.execSQL("INSERT INTO fiscal_periods(id,companyId,name,startsOn,endsOn,status,closedAt,closedByUserId) VALUES('fy','company-test','FY','2026-01-01','2026-12-31','OPEN',NULL,NULL)")
            db.openHelper.writableDatabase.execSQL("INSERT INTO accounts(code,companyId,parentCode,nameAr,nameEn,accountType,normalBalance,isPostable,isSystem,isActive) VALUES('1110','company-test',NULL,'النقدية','Cash','ASSET','DEBIT',1,1,1)")
            db.openHelper.writableDatabase.execSQL("INSERT INTO accounts(code,companyId,parentCode,nameAr,nameEn,accountType,normalBalance,isPostable,isSystem,isActive) VALUES('4100','company-test',NULL,'الإيرادات','Revenue','REVENUE','CREDIT',1,1,1)")
        }
    }

    @After fun tearDown() { db.close() }

    private fun countRows(sql: String): Long =
        db.openHelper.readableDatabase.query(sql).use { cursor ->
            check(cursor.moveToFirst()) { "COUNT query returned no rows: $sql" }
            cursor.getLong(0)
        }

    @Test fun balancedJournalPostsAndBecomesImmutable() = kotlinx.coroutines.runBlocking {
        val id = UUID.randomUUID().toString()
        db.journalDao().insertEntry(JournalEntryEntity(id, companyId, "fy", "JV-1", "2026-12-01", "MANUAL", null, "Test", "DRAFT", "user", 1))
        db.journalDao().insertLines(listOf(
            JournalLineEntity("l1", id, "1110", companyId = companyId, debit = "100.00", currencyCode = "SAR", debitBase = "100.00"),
            JournalLineEntity("l2", id, "4100", companyId = companyId, credit = "100.00", currencyCode = "SAR", creditBase = "100.00")
        ))
        db.journalDao().postBalancedEntry(id, 2)
        assertEquals("POSTED", db.journalDao().findEntry(id)?.status)
        assertThrows(Exception::class.java) {
            kotlinx.coroutines.runBlocking {
                db.journalDao().insertLines(listOf(JournalLineEntity("l3", id, "1110", companyId = companyId, debit = "1", currencyCode = "SAR")))
            }
        }
        Unit
    }

    @Test fun rejectsUnbalancedJournal() = kotlinx.coroutines.runBlocking {
        val id = UUID.randomUUID().toString()
        db.journalDao().insertEntry(JournalEntryEntity(id, companyId, "fy", "JV-2", "2026-12-01", "MANUAL", null, "Bad", "DRAFT", "user", 1))
        db.journalDao().insertLines(listOf(
            JournalLineEntity("l1", id, "1110", companyId = companyId, debit = "100", currencyCode = "SAR"),
            JournalLineEntity("l2", id, "4100", companyId = companyId, credit = "99", currencyCode = "SAR")
        ))
        assertThrows(IllegalArgumentException::class.java) {
            kotlinx.coroutines.runBlocking { db.journalDao().postBalancedEntry(id, 2) }
        }
        assertEquals("DRAFT", db.journalDao().findEntry(id)?.status)
    }
    @Test fun issueUsesSelectedWarehouseBalanceOnly() = kotlinx.coroutines.runBlocking {
        db.openHelper.writableDatabase.execSQL("INSERT INTO warehouses(id,companyId,code,name,address,isDefault,isActive) VALUES('w1','company-test','W1','Warehouse 1',NULL,1,1)")
        db.openHelper.writableDatabase.execSQL("INSERT INTO warehouses(id,companyId,code,name,address,isDefault,isActive) VALUES('w2','company-test','W2','Warehouse 2',NULL,0,1)")
        db.openHelper.writableDatabase.execSQL("INSERT INTO products(id,companyId,sku,name,barcode,categoryId,baseUnit,costingMethod,salePrice,isStockTracked,isActive,createdAt) VALUES('p1','company-test','SKU-1','Product 1',NULL,NULL,'EA','WEIGHTED_AVERAGE','10',1,1,1)")
        db.inventoryDao().putBalance(InventoryBalanceEntity("p1", "w1", "1", "10", "10", 1))
        db.inventoryDao().putBalance(InventoryBalanceEntity("p1", "w2", "10", "100", "10", 1))
        val movement = InventoryMovementEntity("movement-1", "p1", "w1", "SALE", "-2", "10", "20", "INVOICE", "invoice-1", 2, "user")
        assertThrows(IllegalArgumentException::class.java) {
            kotlinx.coroutines.runBlocking { db.inventoryDao().recordIssue(movement, 3) }
        }
        assertEquals("1", db.inventoryDao().balance("p1", "w1")?.quantity)
        assertEquals(0, db.inventoryDao().movementExists("movement-1"))
    }


    private fun assertDatabaseOperationFails(sql: String) {
        var failed = false
        try {
            db.openHelper.writableDatabase.execSQL(sql)
        } catch (_: Exception) {
            failed = true
        }
        assertEquals("Expected SQL operation to fail: $sql", true, failed)
    }

    @Test fun foreignKeysRejectOrphanInventoryRows() {
        assertDatabaseOperationFails("INSERT INTO inventory_balances(productId,warehouseId,quantity,inventoryValue,averageUnitCost,updatedAt) VALUES('missing-product','missing-warehouse','1','1','1',1)")
        assertDatabaseOperationFails("INSERT INTO warehouses(id,companyId,code,name,address,isDefault,isActive) VALUES('orphan-warehouse','missing-company','OX','Orphan',NULL,0,1)")
    }

    @Test fun foreignKeysRestrictReferencedCurrencyDeletion() {
        assertDatabaseOperationFails("DELETE FROM currencies WHERE code='SAR'")
        assertEquals(1, countRows("SELECT COUNT(*) FROM currencies WHERE code='SAR'").toInt())
    }

    @Test fun companyDeletionCascadesUnreferencedMasterData() {
        db.openHelper.writableDatabase.execSQL("INSERT INTO warehouses(id,companyId,code,name,address,isDefault,isActive) VALUES('cascade-w','company-test','CW','Cascade Warehouse',NULL,0,1)")
        db.openHelper.writableDatabase.execSQL("INSERT INTO products(id,companyId,sku,name,barcode,categoryId,baseUnit,costingMethod,salePrice,isStockTracked,isActive,createdAt) VALUES('cascade-p','company-test','CAS-1','Cascade Product',NULL,NULL,'EA','WEIGHTED_AVERAGE','1',1,1,1)")
        db.openHelper.writableDatabase.execSQL("DELETE FROM companies WHERE id='company-test'")
        assertEquals(0, countRows("SELECT COUNT(*) FROM warehouses WHERE id='cascade-w'").toInt())
        assertEquals(0, countRows("SELECT COUNT(*) FROM products WHERE id='cascade-p'").toInt())
    }

}
