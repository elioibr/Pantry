package com.example.pantry.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PantryDao {
    @Query("SELECT * FROM pantry_items ORDER BY name")
    fun observeAll(): Flow<List<PantryItemEntity>>

    @Query("SELECT * FROM pantry_items WHERE lowStock = 1 ORDER BY name")
    fun observeShoppingList(): Flow<List<PantryItemEntity>>

    @Query("SELECT * FROM pantry_items WHERE lowStock = 1")
    suspend fun getShoppingList(): List<PantryItemEntity>

    @Query(
        "SELECT * FROM pantry_items " +
                "WHERE expiresAt IS NOT NULL AND expiresAt <= :limit " +
                "ORDER BY expiresAt"
    )
    suspend fun getExpiringBefore(limit: Long): List<PantryItemEntity>

    @Upsert
    suspend fun upsert(item: PantryItemEntity)

    // At or below the threshold: low stock.
    // Raised above the threshold: back in stock, so it leaves the shopping list.
    // Otherwise (lowered but still above the threshold): keep the manual flag.
    @Query(
        "UPDATE pantry_items SET " +
                "lowStock = CASE " +
                "WHEN :quantity <= lowThreshold THEN 1 " +
                "WHEN :quantity > quantity THEN 0 " +
                "ELSE lowStock END, " +
                "quantity = :quantity " +
                "WHERE id = :id"
    )
    suspend fun updateQuantity(id: String, quantity: Int)

    @Query("UPDATE pantry_items SET lowStock = :lowStock WHERE id = :id")
    suspend fun updateLowStock(id: String, lowStock: Boolean)

    @Query(
        "UPDATE pantry_items SET lowStock = 0, " +
                "quantity = MAX(quantity, lowThreshold + 1) WHERE id = :id"
    )
    suspend fun markBought(id: String)

    @Delete
    suspend fun delete(item: PantryItemEntity)
}