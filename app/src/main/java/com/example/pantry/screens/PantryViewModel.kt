package com.example.pantry.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pantry.data.PantryItemEntity
import com.example.pantry.data.PantryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class PantryViewModel(
    private val repository: PantryRepository
) : ViewModel() {

    val uiState: StateFlow<ItemsUiState> = repository.items
        .map<List<PantryItemEntity>, ItemsUiState> { ItemsUiState.Content(it) }
        .catch { emit(ItemsUiState.Error(it.message ?: "Unknown error")) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            ItemsUiState.Loading
        )

    // The item opened in the edit screen (null = nothing selected)
    private val _editingItem = MutableStateFlow<PantryItemEntity?>(null)
    val editingItem = _editingItem.asStateFlow()

    fun startEditing(item: PantryItemEntity) {
        _editingItem.value = item
    }

    fun addItem(
        name: String,
        category: String,
        quantity: Int,
        lowThreshold: Int,
        expiresAt: Long?
    ) = viewModelScope.launch {
        repository.save(
            PantryItemEntity(
                id = UUID.randomUUID().toString(),
                name = name,
                category = category,
                quantity = quantity,
                lowThreshold = lowThreshold,
                expiresAt = expiresAt
            )
        )
    }

    fun updateItem(
        item: PantryItemEntity,
        name: String,
        category: String,
        quantity: Int,
        lowThreshold: Int,
        expiresAt: Long?
    ) = viewModelScope.launch {
        repository.update(
            old = item,
            edited = item.copy(
                name = name,
                category = category,
                quantity = quantity,
                lowThreshold = lowThreshold,
                expiresAt = expiresAt
            )
        )
    }

    fun changeQuantity(item: PantryItemEntity, delta: Int) =
        viewModelScope.launch {
            repository.setQuantity(item.id, (item.quantity + delta).coerceAtLeast(0))
        }

    fun toggleLowStock(item: PantryItemEntity) =
        viewModelScope.launch {
            repository.setLowStock(item.id, !item.lowStock)
        }

    fun delete(item: PantryItemEntity) =
        viewModelScope.launch { repository.delete(item) }
}