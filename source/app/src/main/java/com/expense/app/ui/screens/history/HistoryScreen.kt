package com.expense.app.ui.screens.history

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expense.app.di.AppContainer
import com.expense.app.domain.model.Expense
import com.expense.app.domain.model.Money
import com.expense.app.domain.util.Dates
import com.expense.app.ui.components.AmountText
import com.expense.app.ui.components.ConfirmDialog
import com.expense.app.ui.components.EmptyState
import com.expense.app.ui.components.ExpenseCard
import com.expense.app.ui.components.ExpenseRow
import com.expense.app.ui.components.ExpenseTopBar
import com.expense.app.ui.components.FilterMenuChip
import com.expense.app.ui.components.LabeledDivider
import com.expense.app.ui.components.LoadingState
import com.expense.app.ui.theme.Background
import com.expense.app.ui.theme.DarkBlue
import com.expense.app.ui.theme.OutlineVariantWarm
import com.expense.app.ui.theme.PrimaryBlue
import com.expense.app.ui.theme.SurfaceWhite
import com.expense.app.ui.theme.TextPrimary
import com.expense.app.ui.theme.TextSecondary
import com.expense.app.ui.viewmodel.ExpenseViewModelFactory
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryScreen(
    container: AppContainer,
    onAddExpense: () -> Unit,
    onEditExpense: (Long) -> Unit,
) {
    val viewModel: HistoryViewModel = viewModel(
        factory = remember(container) {
            ExpenseViewModelFactory {
                HistoryViewModel(
                    expenseRepository = container.expenseRepository,
                    categoryRepository = container.categoryRepository,
                    paymentMethodRepository = container.paymentMethodRepository,
                    messenger = container.messenger,
                )
            }
        },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<Expense?>(null) }

    Scaffold(
        containerColor = Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ExpenseTopBar(
                title = "History",
                actions = {
                    IconButton(onClick = onAddExpense) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Add expense",
                            tint = DarkBlue,
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            SearchField(
                query = state.queryInput,
                onQueryChange = viewModel::setQuery,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            FilterRow(
                state = state,
                viewModel = viewModel,
                modifier = Modifier.padding(top = 10.dp, bottom = 6.dp),
            )

            when {
                state.isLoading -> LoadingState("Loading transactions…")
                state.expenses.isEmpty() -> {
                    if (state.hasActiveFilters) {
                        EmptyState(
                            icon = Icons.Outlined.SearchOff,
                            title = "No matches",
                            message = "Try a different search, or clear the filters to see " +
                                "all your expenses.",
                            actionLabel = "Clear filters",
                            onAction = viewModel::clearFilters,
                        )
                    } else {
                        EmptyState(
                            icon = Icons.Outlined.ReceiptLong,
                            title = "No expenses yet",
                            message = "Start with your first expense. Every entry will appear " +
                                "here, grouped by day.",
                            actionLabel = "Add expense",
                            onAction = onAddExpense,
                        )
                    }
                }

                else -> {
                    val grouped = state.expenses.groupBy { it.date }
                    val dates = if (state.filters.sortAscending) {
                        grouped.keys.sorted()
                    } else {
                        grouped.keys.sortedDescending()
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 4.dp,
                            bottom = 28.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        dates.forEach { date ->
                            val items = grouped[date].orEmpty()
                            stickyHeader(key = "header-${date.toEpochDay()}") {
                                DateHeader(date = date, expenses = items)
                            }
                            item(key = "group-${date.toEpochDay()}") {
                                ExpenseCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                                    items.forEachIndexed { index, expense ->
                                        val iconKey = state.categories
                                            .firstOrNull { it.id == expense.categoryId }
                                            ?.iconKey ?: "category"
                                        ExpenseRow(
                                            expense = expense,
                                            categoryIconKey = iconKey,
                                            onClick = { onEditExpense(expense.id) },
                                            onEdit = { onEditExpense(expense.id) },
                                            onDelete = { pendingDelete = expense },
                                        )
                                        if (index < items.lastIndex) {
                                            LabeledDivider(Modifier.padding(horizontal = 14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { expense ->
        ConfirmDialog(
            title = "Delete expense?",
            message = "\"${expense.description}\" · " +
                "${Money.format(expense.amountPaise)} on ${Dates.fullDate(expense.date)} " +
                "will be permanently deleted.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                viewModel.deleteExpense(expense.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        placeholder = {
            Text(
                "Search descriptions",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = TextSecondary,
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Clear search",
                        tint = TextSecondary,
                    )
                }
            }
        },
        shape = RoundedCornerShape(16.dp),
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SurfaceWhite,
            unfocusedContainerColor = SurfaceWhite,
            focusedBorderColor = PrimaryBlue,
            unfocusedBorderColor = OutlineVariantWarm,
            cursorColor = PrimaryBlue,
        ),
    )
}

@Composable
private fun FilterRow(
    state: HistoryUiState,
    viewModel: HistoryViewModel,
    modifier: Modifier = Modifier,
) {
    var monthExpanded by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var paymentExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterMenuChip(
            label = state.filters.month?.let { Dates.monthShortLabel(it) } ?: "All months",
            active = state.filters.month != null,
            expanded = monthExpanded,
            onExpandedChange = { monthExpanded = it },
        ) {
            MonthMenuItem(
                label = "All months",
                selected = state.filters.month == null,
                onClick = {
                    monthExpanded = false
                    viewModel.setMonth(null)
                },
            )
            state.monthOptions.forEach { month ->
                MonthMenuItem(
                    label = Dates.monthLabel(month),
                    selected = state.filters.month == month,
                    onClick = {
                        monthExpanded = false
                        viewModel.setMonth(month)
                    },
                )
            }
        }

        FilterMenuChip(
            label = state.filters.categoryId?.let { id ->
                state.categories.firstOrNull { it.id == id }?.name
            } ?: "All categories",
            active = state.filters.categoryId != null,
            expanded = categoryExpanded,
            onExpandedChange = { categoryExpanded = it },
        ) {
            FilterMenuItem(
                label = "All categories",
                selected = state.filters.categoryId == null,
                onClick = {
                    categoryExpanded = false
                    viewModel.setCategory(null)
                },
            )
            state.categories.forEach { category ->
                FilterMenuItem(
                    label = category.name,
                    selected = state.filters.categoryId == category.id,
                    onClick = {
                        categoryExpanded = false
                        viewModel.setCategory(category.id)
                    },
                )
            }
        }

        FilterMenuChip(
            label = state.filters.paymentMethod ?: "All methods",
            active = state.filters.paymentMethod != null,
            expanded = paymentExpanded,
            onExpandedChange = { paymentExpanded = it },
        ) {
            FilterMenuItem(
                label = "All methods",
                selected = state.filters.paymentMethod == null,
                onClick = {
                    paymentExpanded = false
                    viewModel.setPaymentMethod(null)
                },
            )
            state.paymentMethods.forEach { method ->
                FilterMenuItem(
                    label = method.name,
                    selected = state.filters.paymentMethod == method.name,
                    onClick = {
                        paymentExpanded = false
                        viewModel.setPaymentMethod(method.name)
                    },
                )
            }
        }

        FilterChip(
            selected = false,
            onClick = viewModel::toggleSort,
            label = {
                Text(
                    if (state.filters.sortAscending) "Oldest first" else "Newest first",
                    maxLines = 1,
                )
            },
            trailingIcon = {
                Icon(
                    imageVector = if (state.filters.sortAscending) {
                        Icons.Outlined.ArrowUpward
                    } else {
                        Icons.Outlined.ArrowDownward
                    },
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                containerColor = SurfaceWhite,
                labelColor = TextSecondary,
            ),
            border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = false,
                borderColor = OutlineVariantWarm,
            ),
        )

        if (state.hasActiveFilters) {
            TextButton(onClick = viewModel::clearFilters) {
                Text("Clear", color = DarkBlue)
            }
        }
    }
}

@Composable
private fun MonthMenuItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    androidx.compose.material3.DropdownMenuItem(
        text = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = if (selected) {
            { Icon(Icons.Outlined.Check, contentDescription = null, tint = DarkBlue) }
        } else {
            null
        },
        onClick = onClick,
    )
}

@Composable
private fun FilterMenuItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    MonthMenuItem(label = label, selected = selected, onClick = onClick)
}

@Composable
private fun DateHeader(date: LocalDate, expenses: List<Expense>) {
    val total = expenses.sumOf { it.amountPaise }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Background)
            .padding(top = 8.dp, bottom = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = Dates.groupHeader(date),
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            AmountText(
                paise = total,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
        }
    }
}
