package com.example.pantry.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.pantry.data.PantryItemEntity
import com.example.pantry.data.daysUntilExpiry
import com.example.pantry.data.expiryLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantryScreen(
    state: ItemsUiState,
    onAddItem: () -> Unit,
    onOpenShopping: () -> Unit,
    onQuantityChange: (PantryItemEntity, Int) -> Unit,
    onToggleLowStock: (PantryItemEntity) -> Unit,
    onEdit: (PantryItemEntity) -> Unit,
    onDelete: (PantryItemEntity) -> Unit
) {
    // Small UI values: kept after rotation with rememberSaveable (not stored in Room)
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var sortByExpiry by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pantry") },
                actions = {
                    TextButton(onClick = onOpenShopping) { Text("Shopping list") }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddItem) {
                Icon(Icons.Default.Add, contentDescription = "Add item")
            }
        }
    ) { padding ->
        when (state) {
            ItemsUiState.Loading -> CenteredMessage("Loading…", padding)
            is ItemsUiState.Error -> CenteredMessage(state.message, padding)
            is ItemsUiState.Content ->
                if (state.items.isEmpty()) {
                    CenteredMessage("No items yet. Tap + to add one.", padding)
                } else {
                    val categories = state.items
                        .map { it.category }
                        .filter { it.isNotBlank() }
                        .distinct()
                        .sorted()
                    val filteredItems = state.items.filter { item ->
                        item.name.contains(query, ignoreCase = true) &&
                                (selectedCategory == null || item.category == selectedCategory)
                    }
                    // Soonest expiration first, items without a date at the end
                    val visibleItems = if (sortByExpiry) {
                        filteredItems.sortedBy { it.expiresAt ?: Long.MAX_VALUE }
                    } else {
                        filteredItems
                    }

                    Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                        SearchAndFilterBar(
                            query = query,
                            onQueryChange = { query = it },
                            categories = categories,
                            selectedCategory = selectedCategory,
                            onCategorySelected = { category ->
                                // Tapping the selected chip again shows all categories
                                selectedCategory = if (category == selectedCategory) null else category
                            },
                            sortByExpiry = sortByExpiry,
                            onSortByExpiryChange = { sortByExpiry = it }
                        )
                        if (visibleItems.isEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text("No items match your search.")
                                TextButton(onClick = {
                                    query = ""
                                    selectedCategory = null
                                }) { Text("Clear filters") }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 88.dp)
                            ) {
                                items(visibleItems, key = { it.id }) { item ->
                                    PantryItemRow(
                                        item = item,
                                        onQuantityChange = onQuantityChange,
                                        onToggleLowStock = onToggleLowStock,
                                        onEdit = onEdit,
                                        onDelete = onDelete
                                    )
                                }
                            }
                        }
                    }
                }
        }
    }
}

@Composable
fun SearchAndFilterBar(
    query: String,
    onQueryChange: (String) -> Unit,
    categories: List<String>,
    selectedCategory: String?,
    onCategorySelected: (String?) -> Unit,
    sortByExpiry: Boolean,
    onSortByExpiryChange: (Boolean) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = { Text("Search items") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 8.dp)
        ) {
            item {
                FilterChip(
                    selected = sortByExpiry,
                    onClick = { onSortByExpiryChange(!sortByExpiry) },
                    label = { Text("Expiring first") }
                )
            }
            item {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { onCategorySelected(null) },
                    label = { Text("All") }
                )
            }
            items(categories, key = { it }) { category ->
                FilterChip(
                    selected = category == selectedCategory,
                    onClick = { onCategorySelected(category) },
                    label = { Text(category) }
                )
            }
        }
    }
}

@Composable
fun PantryItemRow(
    item: PantryItemEntity,
    onQuantityChange: (PantryItemEntity, Int) -> Unit,
    onToggleLowStock: (PantryItemEntity) -> Unit,
    onEdit: (PantryItemEntity) -> Unit,
    onDelete: (PantryItemEntity) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = item.lowStock,
            onCheckedChange = { onToggleLowStock(item) }
        )
        // Tap the name to edit the item
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(onClickLabel = "Edit ${item.name}") { onEdit(item) }
        ) {
            Text(item.name)
            Text(item.category + if (item.lowStock) " • Low stock" else "")
            item.expiresAt?.let { expiresAt ->
                val days = daysUntilExpiry(expiresAt)
                Text(
                    text = expiryLabel(days),
                    color = if (days <= 2) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        IconButton(onClick = { onQuantityChange(item, -1) }) { Text("−") }
        Text("${item.quantity}")
        IconButton(onClick = { onQuantityChange(item, 1) }) { Text("+") }
        IconButton(onClick = { onDelete(item) }) {
            Icon(Icons.Default.Delete, contentDescription = "Delete")
        }
    }
}