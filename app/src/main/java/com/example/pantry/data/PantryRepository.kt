package com.example.pantry.data

import kotlinx.coroutines.flow.Flow

class PantryRepository(private val dao: PantryDao) {
    val items: Flow<List<PantryItemEntity>> = dao.observeAll()
    val shoppingList: Flow<List<PantryItemEntity>> = dao.observeShoppingList()

    suspend fun getShoppingList(): List<PantryItemEntity> = dao.getShoppingList()

    // Items that are expired or expire within the next [days] days
    suspend fun getExpiringSoon(days: Long = 3): List<PantryItemEntity> =
        dao.getExpiringBefore(expiryLimitMillis(days))

    suspend fun save(item: PantryItemEntity) {

        val lowStock = item.lowStock || item.quantity <= item.lowThreshold
        dao.upsert(item.copy(lowStock = lowStock))
    }

    // Same low-stock rule as PantryDao.updateQuantity, applied to an edited item.
    suspend fun update(old: PantryItemEntity, edited: PantryItemEntity) {
        val lowStock = when {
            edited.quantity <= edited.lowThreshold -> true
            edited.quantity > old.quantity || edited.lowThreshold < old.lowThreshold -> false
            else -> old.lowStock
        }
        dao.upsert(edited.copy(id = old.id, lowStock = lowStock))
    }

    suspend fun setQuantity(id: String, quantity: Int) =
        dao.updateQuantity(id, quantity)

    suspend fun setLowStock(id: String, lowStock: Boolean) =
        dao.updateLowStock(id, lowStock)

    suspend fun markBought(id: String) = dao.markBought(id)

    suspend fun delete(item: PantryItemEntity) = dao.delete(item)
}