package com.aq.sanadat.database

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aq.sanadat.database.SanadatDatabase.Companion.MIGRATION_1_2
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SanadatMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        SanadatDatabase::class.java
    )

    @Test
    fun migration1To2PreservesInvoiceAndLinesAndBackfillsUpdatedAt() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(TEST_DB)

        helper.createDatabase(TEST_DB, 1).apply {
            execSQL("INSERT INTO currencies(code,nameAr,nameEn,minorUnits,isBase,isActive) VALUES('SAR','ريال','SAR',2,1,1)")
            execSQL("INSERT INTO companies(id,legalName,displayName,registrationNumber,taxNumber,baseCurrencyCode,fiscalYearStartMonth,createdAt,updatedAt) VALUES('company-1','Test Company','Test',NULL,NULL,'SAR',1,100,100)")
            execSQL("INSERT INTO roles(id,name,isSystem) VALUES('role-1','Admin',1)")
            execSQL("INSERT INTO app_users(id,displayName,email,passwordHash,roleId,isActive,mustChangePassword,lastLoginAt,createdAt) VALUES('user-1','Tester','migration@example.invalid','test-hash','role-1',1,1,NULL,101)")
            execSQL("INSERT INTO parties(id,companyId,partyType,name,normalizedName,taxNumber,phone,email,address,creditLimit,openingBalance,isActive,createdAt) VALUES('party-1','company-1','CUSTOMER','Customer','customer',NULL,NULL,NULL,NULL,'0','0',1,102)")
            execSQL("INSERT INTO warehouses(id,companyId,code,name,address,isDefault,isActive) VALUES('warehouse-1','company-1','MAIN','Main',NULL,1,1)")
            execSQL("INSERT INTO products(id,companyId,sku,name,barcode,categoryId,baseUnit,costingMethod,salePrice,isStockTracked,isActive,createdAt) VALUES('product-1','company-1','SKU-1','Product',NULL,NULL,'EA','WEIGHTED_AVERAGE','12.50',1,1,103)")
            execSQL("INSERT INTO invoices(id,companyId,documentType,documentNumber,partyId,warehouseId,currencyCode,exchangeRate,documentDate,dueDate,subtotal,discountTotal,taxTotal,grandTotal,paidTotal,status,notes,journalEntryId,createdByUserId,createdAt,postedAt) VALUES('invoice-1','company-1','SALE','INV-1','party-1','warehouse-1','SAR','1','2026-12-01',NULL,'25','0','0','25','0','DRAFT','migration-preserve',NULL,'user-1',1700000000000,NULL)")
            execSQL("INSERT INTO invoice_lines(id,invoiceId,productId,description,quantity,unitCode,unitPrice,discountAmount,taxRate,taxAmount,lineTotal,unitCostSnapshot) VALUES('line-1','invoice-1','product-1','Product line','2','EA','12.50','0','0','0','25','8')")
            close()
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 2, true, MIGRATION_1_2)
        migrated.query("SELECT createdAt, updatedAt FROM invoices WHERE id = 'invoice-1'").use { cursor ->
            check(cursor.moveToFirst())
            assertEquals(1700000000000L, cursor.getLong(0))
            assertEquals(cursor.getLong(0), cursor.getLong(1))
        }
        migrated.query("SELECT COUNT(*) FROM invoice_lines WHERE id = 'line-1' AND invoiceId = 'invoice-1'").use { cursor ->
            check(cursor.moveToFirst())
            assertEquals(1L, cursor.getLong(0))
        }
        migrated.query("PRAGMA foreign_key_check").use { cursor ->
            assertEquals("Migration introduced foreign-key violations", false, cursor.moveToFirst())
        }
        migrated.close()

        val roomDb = Room.databaseBuilder(context, SanadatDatabase::class.java, TEST_DB)
            .addMigrations(MIGRATION_1_2)
            .addCallback(PostedJournalImmutabilityCallback)
            .build()
        try {
            val invoice = kotlinx.coroutines.runBlocking { roomDb.invoiceDao().findInvoice("invoice-1") }
            assertEquals("migration-preserve", invoice?.notes)
            assertEquals(1700000000000L, invoice?.createdAt)
            assertEquals(1700000000000L, invoice?.updatedAt)
            assertEquals(1, kotlinx.coroutines.runBlocking { roomDb.invoiceDao().findLines("invoice-1").size })
        } finally {
            roomDb.close()
            context.deleteDatabase(TEST_DB)
        }
    }

    private companion object {
        const val TEST_DB = "aq_sanadat_migration_test.db"
    }
}
