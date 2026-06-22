package com.example.personalexpensetracker.ui.screens.history

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.personalexpensetracker.data.local.entity.Category
import com.example.personalexpensetracker.data.model.TransactionType
import com.example.personalexpensetracker.theme.ExpenseRed
import com.example.personalexpensetracker.ui.components.TransactionCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    currencySymbol: String = "$",
    onEditTransaction: (Long) -> Unit = {},
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    var showDateRangePicker by remember { mutableStateOf(false) }

    val dateRangePickerState = rememberDateRangePickerState()

    if (showDateRangePicker) {
        DatePickerDialog(
            onDismissRequest = { showDateRangePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.onDateRangeChange(
                        dateRangePickerState.selectedStartDateMillis,
                        dateRangePickerState.selectedEndDateMillis
                    )
                    showDateRangePicker = false
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.onDateRangeChange(null, null)
                    showDateRangePicker = false
                }) { Text("Clear") }
            }
        ) {
            DateRangePicker(
                state = dateRangePickerState,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Transactions",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Search bar
        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = viewModel::onSearchQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search transactions...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.large
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Filters row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                // Date range picker chip
                val dateLabel = if (uiState.selectedStartDate != null && uiState.selectedEndDate != null) {
                    val sdf = SimpleDateFormat("dd MMM", Locale.getDefault())
                    "${sdf.format(Date(uiState.selectedStartDate!!))} - ${sdf.format(Date(uiState.selectedEndDate!!))}"
                } else {
                    "Date Range"
                }
                FilterChip(
                    selected = uiState.selectedStartDate != null,
                    onClick = { showDateRangePicker = true },
                    label = { Text("📅 $dateLabel") }
                )
            }

            item {
                FilterChip(
                    selected = uiState.selectedType == null,
                    onClick = { viewModel.onTypeFilterChange(null) },
                    label = { Text("All") }
                )
            }
            items(TransactionType.entries) { type ->
                FilterChip(
                    selected = uiState.selectedType == type,
                    onClick = { viewModel.onTypeFilterChange(type) },
                    label = { Text(type.name.lowercase().replaceFirstChar { it.uppercase() }) }
                )
            }
            items(categories) { category ->
                val selected = uiState.selectedCategory?.id == category.id
                FilterChip(
                    selected = selected,
                    onClick = {
                        viewModel.onCategoryFilterChange(
                            if (selected) null else category
                        )
                    },
                    label = { Text("${category.icon} ${category.displayName.substringBefore(" ")}") }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Transaction count and Clear All filters if any are active
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${uiState.transactions.size} transactions",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (uiState.selectedType != null || uiState.selectedCategory != null || uiState.selectedStartDate != null) {
                TextButton(
                    onClick = {
                        viewModel.onTypeFilterChange(null)
                        viewModel.onCategoryFilterChange(null)
                        viewModel.onDateRangeChange(null, null)
                    },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("Clear Filters", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (uiState.transactions.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "🔍", style = MaterialTheme.typography.displaySmall)
                    Text(
                        text = "No transactions found",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = uiState.transactions,
                    key = { it.transaction.id }
                ) { transaction ->
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { dismissValue ->
                            when (dismissValue) {
                                SwipeToDismissBoxValue.EndToStart -> {
                                    viewModel.deleteTransaction(transaction)
                                    true
                                }
                                SwipeToDismissBoxValue.StartToEnd -> {
                                    onEditTransaction(transaction.transaction.id)
                                    false // Bounce back
                                }
                                else -> false
                            }
                        }
                    )

                    SwipeToDismissBox(
                        state = dismissState,
                        backgroundContent = {
                            val direction = dismissState.dismissDirection
                            val color = when (direction) {
                                SwipeToDismissBoxValue.StartToEnd -> Color(0xFF00C896) // Edit (Greenish Teal)
                                SwipeToDismissBoxValue.EndToStart -> ExpenseRed // Delete (Red)
                                else -> Color.Transparent
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(color)
                                    .padding(horizontal = 20.dp),
                                contentAlignment = when (direction) {
                                    SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                                    SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                                    else -> Alignment.Center
                                }
                            ) {
                                Icon(
                                    imageVector = when (direction) {
                                        SwipeToDismissBoxValue.StartToEnd -> Icons.Filled.Edit
                                        SwipeToDismissBoxValue.EndToStart -> Icons.Filled.Delete
                                        else -> Icons.Filled.Delete
                                    },
                                    contentDescription = null,
                                    tint = Color.White
                                )
                            }
                        },
                        content = {
                            TransactionCard(
                                transactionWithCategory = transaction,
                                currencySymbol = currencySymbol,
                                onDelete = { viewModel.deleteTransaction(it) }
                            )
                        }
                    )
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }
}
