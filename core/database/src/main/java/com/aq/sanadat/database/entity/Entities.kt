package com.aq.sanadat.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "companies", indices = [Index(value = ["registrationNumber"], unique = true), Index("baseCurrencyCode")], foreignKeys = [ForeignKey(entity = CurrencyEntity::class, parentColumns = ["code"], childColumns = ["baseCurrencyCode"], onDelete = ForeignKey.RESTRICT)])
data class CompanyEntity(
    @PrimaryKey val id: String,
    val legalName: String,
    val displayName: String,
    val registrationNumber: String? = null,
    val taxNumber: String? = null,
    val baseCurrencyCode: String,
    val fiscalYearStartMonth: Int = 1,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "roles", indices = [Index(value = ["name"], unique = true)])
data class RoleEntity(@PrimaryKey val id: String, val name: String, val isSystem: Boolean = false)

@Entity(tableName = "app_users", indices = [Index("email", unique = true), Index("roleId")], foreignKeys = [
    ForeignKey(entity = RoleEntity::class, parentColumns = ["id"], childColumns = ["roleId"], onDelete = ForeignKey.RESTRICT)
])
data class AppUserEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val email: String,
    val passwordHash: String,
    val roleId: String,
    val isActive: Boolean = true,
    val mustChangePassword: Boolean = true,
    val lastLoginAt: Long? = null,
    val createdAt: Long
)


@Entity(tableName = "company_memberships", primaryKeys = ["companyId", "userId"], indices = [Index("userId"), Index("roleId")], foreignKeys = [
    ForeignKey(entity = CompanyEntity::class, parentColumns = ["id"], childColumns = ["companyId"], onDelete = ForeignKey.CASCADE),
    ForeignKey(entity = AppUserEntity::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = RoleEntity::class, parentColumns = ["id"], childColumns = ["roleId"], onDelete = ForeignKey.RESTRICT)
])
data class CompanyMembershipEntity(val companyId: String, val userId: String, val roleId: String, val isActive: Boolean = true, val joinedAt: Long)

@Entity(tableName = "role_permissions", primaryKeys = ["roleId", "permissionCode"], foreignKeys = [
    ForeignKey(entity = RoleEntity::class, parentColumns = ["id"], childColumns = ["roleId"], onDelete = ForeignKey.CASCADE)
], indices = [Index("permissionCode")])
data class RolePermissionEntity(val roleId: String, val permissionCode: String)

@Entity(tableName = "parties", indices = [Index("companyId"), Index("normalizedName"), Index("partyType"), Index("taxNumber")], foreignKeys = [ForeignKey(entity = CompanyEntity::class, parentColumns = ["id"], childColumns = ["companyId"], onDelete = ForeignKey.CASCADE)])
data class PartyEntity(
    @PrimaryKey val id: String,
    val companyId: String,
    val partyType: String,
    val name: String,
    val normalizedName: String,
    val taxNumber: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val address: String? = null,
    val creditLimit: String = "0",
    val openingBalance: String = "0",
    val isActive: Boolean = true,
    val createdAt: Long
)

@Entity(tableName = "accounts", primaryKeys = ["companyId", "code"], indices = [Index(value = ["companyId", "parentCode"]), Index("accountType")], foreignKeys = [
    ForeignKey(entity = CompanyEntity::class, parentColumns = ["id"], childColumns = ["companyId"], onDelete = ForeignKey.CASCADE),
    ForeignKey(entity = AccountEntity::class, parentColumns = ["companyId", "code"], childColumns = ["companyId", "parentCode"], onDelete = ForeignKey.RESTRICT)
])
data class AccountEntity(
    val code: String,
    val companyId: String,
    val parentCode: String? = null,
    val nameAr: String,
    val nameEn: String? = null,
    val accountType: String,
    val normalBalance: String,
    val isPostable: Boolean = true,
    val isSystem: Boolean = false,
    val isActive: Boolean = true
)

@Entity(tableName = "fiscal_periods", indices = [Index(value = ["companyId", "startsOn", "endsOn"], unique = true)], foreignKeys = [
    ForeignKey(entity = CompanyEntity::class, parentColumns = ["id"], childColumns = ["companyId"], onDelete = ForeignKey.CASCADE)
])
data class FiscalPeriodEntity(
    @PrimaryKey val id: String,
    val companyId: String,
    val name: String,
    val startsOn: String,
    val endsOn: String,
    val status: String = "OPEN",
    val closedAt: Long? = null,
    val closedByUserId: String? = null
)

@Entity(tableName = "currencies", indices = [Index("isBase")])
data class CurrencyEntity(@PrimaryKey val code: String, val nameAr: String, val nameEn: String, val minorUnits: Int = 2, val isBase: Boolean = false, val isActive: Boolean = true)

@Entity(tableName = "exchange_rates", primaryKeys = ["baseCurrencyCode", "quoteCurrencyCode", "effectiveOn"], indices = [Index("quoteCurrencyCode"), Index("effectiveOn")], foreignKeys = [
    ForeignKey(entity = CurrencyEntity::class, parentColumns = ["code"], childColumns = ["baseCurrencyCode"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = CurrencyEntity::class, parentColumns = ["code"], childColumns = ["quoteCurrencyCode"], onDelete = ForeignKey.RESTRICT)
])
data class ExchangeRateEntity(val baseCurrencyCode: String, val quoteCurrencyCode: String, val effectiveOn: String, val rate: String, val source: String, val createdAt: Long)

@Entity(tableName = "warehouses", indices = [Index(value = ["companyId", "code"], unique = true)], foreignKeys = [
    ForeignKey(entity = CompanyEntity::class, parentColumns = ["id"], childColumns = ["companyId"], onDelete = ForeignKey.CASCADE)
])
data class WarehouseEntity(@PrimaryKey val id: String, val companyId: String, val code: String, val name: String, val address: String? = null, val isDefault: Boolean = false, val isActive: Boolean = true)

@Entity(tableName = "products", indices = [Index(value = ["companyId", "sku"], unique = true), Index("barcode"), Index("categoryId")], foreignKeys = [
    ForeignKey(entity = CompanyEntity::class, parentColumns = ["id"], childColumns = ["companyId"], onDelete = ForeignKey.CASCADE)
])
data class ProductEntity(
    @PrimaryKey val id: String,
    val companyId: String,
    val sku: String,
    val name: String,
    val barcode: String? = null,
    val categoryId: String? = null,
    val baseUnit: String,
    val costingMethod: String = "WEIGHTED_AVERAGE",
    val salePrice: String = "0",
    val isStockTracked: Boolean = true,
    val isActive: Boolean = true,
    val createdAt: Long
)

@Entity(tableName = "product_units", primaryKeys = ["productId", "unitCode"], foreignKeys = [
    ForeignKey(entity = ProductEntity::class, parentColumns = ["id"], childColumns = ["productId"], onDelete = ForeignKey.CASCADE)
])
data class ProductUnitEntity(val productId: String, val unitCode: String, val displayName: String, val factorToBase: String, val salePrice: String, val isDefault: Boolean = false)

@Entity(tableName = "inventory_balances", primaryKeys = ["productId", "warehouseId"], indices = [Index("warehouseId")], foreignKeys = [
    ForeignKey(entity = ProductEntity::class, parentColumns = ["id"], childColumns = ["productId"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = WarehouseEntity::class, parentColumns = ["id"], childColumns = ["warehouseId"], onDelete = ForeignKey.RESTRICT)
])
data class InventoryBalanceEntity(val productId: String, val warehouseId: String, val quantity: String = "0", val inventoryValue: String = "0", val averageUnitCost: String = "0", val updatedAt: Long)

@Entity(tableName = "inventory_movements", indices = [Index("productId"), Index("warehouseId"), Index("documentId"), Index("occurredAt"), Index("createdByUserId")], foreignKeys = [
    ForeignKey(entity = ProductEntity::class, parentColumns = ["id"], childColumns = ["productId"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = WarehouseEntity::class, parentColumns = ["id"], childColumns = ["warehouseId"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = AppUserEntity::class, parentColumns = ["id"], childColumns = ["createdByUserId"], onDelete = ForeignKey.RESTRICT)
])
data class InventoryMovementEntity(
    @PrimaryKey val id: String,
    val productId: String,
    val warehouseId: String,
    val movementType: String,
    val quantityDelta: String,
    val unitCost: String,
    val totalCost: String,
    val documentType: String,
    val documentId: String,
    val occurredAt: Long,
    val createdByUserId: String
)

@Entity(tableName = "invoices", indices = [Index(value = ["companyId", "documentType", "documentNumber"], unique = true), Index("partyId"), Index("documentDate"), Index("warehouseId"), Index("currencyCode"), Index("status"), Index("createdByUserId")], foreignKeys = [
    ForeignKey(entity = CompanyEntity::class, parentColumns = ["id"], childColumns = ["companyId"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = PartyEntity::class, parentColumns = ["id"], childColumns = ["partyId"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = WarehouseEntity::class, parentColumns = ["id"], childColumns = ["warehouseId"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = CurrencyEntity::class, parentColumns = ["code"], childColumns = ["currencyCode"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = AppUserEntity::class, parentColumns = ["id"], childColumns = ["createdByUserId"], onDelete = ForeignKey.RESTRICT)
])
data class InvoiceEntity(
    @PrimaryKey val id: String,
    val companyId: String,
    val documentType: String,
    val documentNumber: String,
    val partyId: String,
    val warehouseId: String,
    val currencyCode: String,
    val exchangeRate: String,
    val documentDate: String,
    val dueDate: String? = null,
    val subtotal: String,
    val discountTotal: String,
    val taxTotal: String,
    val grandTotal: String,
    val paidTotal: String = "0",
    val status: String = "DRAFT",
    val notes: String? = null,
    val journalEntryId: String? = null,
    val createdByUserId: String,
    val createdAt: Long,
    val postedAt: Long? = null,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = createdAt
)

@Entity(tableName = "invoice_lines", indices = [Index("invoiceId"), Index("productId")], foreignKeys = [
    ForeignKey(entity = InvoiceEntity::class, parentColumns = ["id"], childColumns = ["invoiceId"], onDelete = ForeignKey.CASCADE),
    ForeignKey(entity = ProductEntity::class, parentColumns = ["id"], childColumns = ["productId"], onDelete = ForeignKey.RESTRICT)
])
data class InvoiceLineEntity(
    @PrimaryKey val id: String,
    val invoiceId: String,
    val productId: String,
    val description: String,
    val quantity: String,
    val unitCode: String,
    val unitPrice: String,
    val discountAmount: String = "0",
    val taxRate: String = "0",
    val taxAmount: String = "0",
    val lineTotal: String,
    val unitCostSnapshot: String = "0"
)

@Entity(tableName = "cash_accounts", indices = [Index(value = ["companyId", "code"], unique = true), Index("currencyCode"), Index(value = ["companyId", "glAccountCode"])], foreignKeys = [
    ForeignKey(entity = CompanyEntity::class, parentColumns = ["id"], childColumns = ["companyId"], onDelete = ForeignKey.CASCADE),
    ForeignKey(entity = CurrencyEntity::class, parentColumns = ["code"], childColumns = ["currencyCode"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = AccountEntity::class, parentColumns = ["companyId", "code"], childColumns = ["companyId", "glAccountCode"], onDelete = ForeignKey.RESTRICT)
])
data class CashAccountEntity(@PrimaryKey val id: String, val companyId: String, val code: String, val name: String, val currencyCode: String, val glAccountCode: String, val openingBalance: String = "0", val isActive: Boolean = true)

@Entity(tableName = "payments", indices = [Index("invoiceId"), Index("partyId"), Index("cashAccountId"), Index("currencyCode"), Index("paymentDate"), Index("createdByUserId")], foreignKeys = [
    ForeignKey(entity = InvoiceEntity::class, parentColumns = ["id"], childColumns = ["invoiceId"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = PartyEntity::class, parentColumns = ["id"], childColumns = ["partyId"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = CashAccountEntity::class, parentColumns = ["id"], childColumns = ["cashAccountId"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = CurrencyEntity::class, parentColumns = ["code"], childColumns = ["currencyCode"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = AppUserEntity::class, parentColumns = ["id"], childColumns = ["createdByUserId"], onDelete = ForeignKey.RESTRICT)
])
data class PaymentEntity(@PrimaryKey val id: String, val invoiceId: String?, val partyId: String, val cashAccountId: String, val currencyCode: String, val exchangeRate: String, val amount: String, val paymentDate: String, val reference: String? = null, val createdByUserId: String, val createdAt: Long)

@Entity(tableName = "journal_entries", indices = [Index(value = ["companyId", "entryNumber"], unique = true), Index("fiscalPeriodId"), Index("entryDate"), Index("status"), Index("createdByUserId")], foreignKeys = [
    ForeignKey(entity = CompanyEntity::class, parentColumns = ["id"], childColumns = ["companyId"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = FiscalPeriodEntity::class, parentColumns = ["id"], childColumns = ["fiscalPeriodId"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = AppUserEntity::class, parentColumns = ["id"], childColumns = ["createdByUserId"], onDelete = ForeignKey.RESTRICT)
])
data class JournalEntryEntity(@PrimaryKey val id: String, val companyId: String, val fiscalPeriodId: String, val entryNumber: String, val entryDate: String, val sourceType: String, val sourceId: String?, val description: String, val status: String = "DRAFT", val createdByUserId: String, val createdAt: Long, val postedAt: Long? = null, val reversedEntryId: String? = null)

@Entity(tableName = "journal_lines", indices = [Index("journalEntryId"), Index(value = ["companyId", "accountCode"]), Index("partyId"), Index("currencyCode")], foreignKeys = [
    ForeignKey(entity = JournalEntryEntity::class, parentColumns = ["id"], childColumns = ["journalEntryId"], onDelete = ForeignKey.CASCADE),
    ForeignKey(entity = AccountEntity::class, parentColumns = ["companyId", "code"], childColumns = ["companyId", "accountCode"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = PartyEntity::class, parentColumns = ["id"], childColumns = ["partyId"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = CurrencyEntity::class, parentColumns = ["code"], childColumns = ["currencyCode"], onDelete = ForeignKey.RESTRICT)
])
data class JournalLineEntity(@PrimaryKey val id: String, val journalEntryId: String, val accountCode: String, val companyId: String, val partyId: String? = null, val description: String? = null, val debit: String = "0", val credit: String = "0", val currencyCode: String, val exchangeRate: String = "1", val debitBase: String = "0", val creditBase: String = "0")

@Entity(tableName = "tax_codes", indices = [Index("code", unique = true)])
data class TaxCodeEntity(@PrimaryKey val id: String, val code: String, val name: String, val rate: String, val isRecoverable: Boolean, val isActive: Boolean = true)

@Entity(tableName = "document_sequences", primaryKeys = ["companyId", "documentType", "fiscalYear"], foreignKeys = [
    ForeignKey(entity = CompanyEntity::class, parentColumns = ["id"], childColumns = ["companyId"], onDelete = ForeignKey.CASCADE)
])
data class DocumentSequenceEntity(val companyId: String, val documentType: String, val fiscalYear: String, val nextValue: Long = 1, val prefix: String = "")

@Entity(tableName = "audit_events", indices = [Index("occurredAt"), Index("entityType", "entityId"), Index("actorUserId")], foreignKeys = [ForeignKey(entity = AppUserEntity::class, parentColumns = ["id"], childColumns = ["actorUserId"], onDelete = ForeignKey.RESTRICT)])
data class AuditEventEntity(@PrimaryKey val id: String, val actorUserId: String?, val action: String, val entityType: String, val entityId: String, val beforeJson: String? = null, val afterJson: String? = null, val reason: String? = null, val occurredAt: Long, val previousHash: String? = null, val eventHash: String)

@Entity(tableName = "app_settings")
data class AppSettingEntity(@PrimaryKey val key: String, val value: String, val updatedAt: Long)

@Entity(tableName = "backup_records", indices = [Index("createdAt"), Index("createdByUserId")], foreignKeys = [ForeignKey(entity = AppUserEntity::class, parentColumns = ["id"], childColumns = ["createdByUserId"], onDelete = ForeignKey.RESTRICT)])
data class BackupRecordEntity(@PrimaryKey val id: String, val fileName: String, val checksumSha256: String, val schemaVersion: Int, val sizeBytes: Long, val createdAt: Long, val createdByUserId: String)
