package com.aq.sanadat.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.aq.sanadat.database.entity.InventoryBalanceEntity
import com.aq.sanadat.database.entity.InventoryMovementEntity
import java.math.BigDecimal

@Dao
abstract class InventoryDao {
    @Query("SELECT * FROM inventory_balances WHERE productId = :productId AND warehouseId = :warehouseId LIMIT 1")
    abstract suspend fun balance(productId: String, warehouseId: String): InventoryBalanceEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertMovement(movement: InventoryMovementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun putBalance(balance: InventoryBalanceEntity)

    @Query("SELECT COUNT(*) FROM inventory_movements WHERE id = :id")
    abstract suspend fun movementExists(id: String): Int

    /** Stock is checked against the selected warehouse, never an aggregate across warehouses. */
    @Transaction
    open suspend fun recordIssue(movement: InventoryMovementEntity, now: Long) {
        require(movement.quantityDelta.toBigDecimal().signum() < 0) { "Issue quantity must be negative" }
        val current = balance(movement.productId, movement.warehouseId)
            ?: error("No stock balance exists for the selected warehouse")
        val next = current.quantity.toBigDecimal().add(movement.quantityDelta.toBigDecimal())
        require(next.signum() >= 0) { "Insufficient stock in selected warehouse" }
        insertMovement(movement)
        putBalance(current.copy(quantity = next.stripTrailingZeros().toPlainString(), updatedAt = now))
    }
}
