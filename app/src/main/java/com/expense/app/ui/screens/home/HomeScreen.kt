package com.expense.app.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expense.app.di.AppContainer
import com.expense.app.domain.model.Money
import com.expense.app.domain.util.Dates
import com.expense.app.ui.components.AmountText
import com.expense.app.ui.components.CategorySpendRow
import com.expense.app.ui.components.EmptyState
import com.expense.app.ui.components.ExpenseCard
import com.expense.app.ui.components.ExpenseRow
import com.expense.app.ui.components.LabeledDivider
import com.expense.app.ui.components.LoadingState
import com.expense.app.ui.components.MonthPickerDialog
import com.expense.app.ui.components.MonthSelector
import com.expense.app.ui.components.SectionHeader
import com.expense.app.ui.components.StatTile
import com.expense.app.ui.theme.AmountHeroStyle
import com.expense.app.ui.theme.Background
import com.expense.app.ui.theme.BlueTint
import com.expense.app.ui.theme.DarkBlue
import com.expense.app.ui.theme.LocalCurrency
import com.expense.app.ui.theme.OutlineVariantWarm
import com.expense.app.ui.theme.PrimaryBlue
import com.expense.app.ui.theme.TextPrimary
import com.expense.app.ui.theme.TextSecondary
import com.expense.app.ui.viewmodel.ExpenseViewModelFactory
import java.time.YearMonth
import java.util.Locale

@Composable
fun HomeScreen(
    container: AppContainer,
    onAddExpense: () -> Unit,
    onEditExpense: (Long) -> Unit,
    onViewHistory: () -> Unit,
    onViewReports: () -> Unit,
) {
    val viewModel: HomeViewModel = viewModel(
        factory = remember(container) {
            ExpenseViewModelFactory { handle ->
                HomeViewModel(
                    savedStateHandle = handle,
                    expenseRepository = container.expenseRepository,
                    categoryRepository = container.categoryRepository,
                    messenger = container.messenger,
                )
            }
        },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showMonthPicker by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { HomeHeader() },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddExpense,
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                },
                text = { Text("Add expense", style = MaterialTheme.typography.labelLarge) },
                containerColor = DarkBlue,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 104.dp),
        ) {
            item {
                MonthSelector(
                    month = state.month,
                    canGoNext = state.month.isBefore(YearMonth.now()),
                    onPrevious = viewModel::previousMonth,
                    onNext = viewModel::nextMonth,
                    onSelectMonth = { showMonthPicker = true },
                )
            }
            if (state.isLoading) {
                item { LoadingState("Loading this month's expenses…") }
            } else {
                item {
                    Spacer(Modifier.height(16.dp))
                    HeroCard(state = state)
                }
                item {
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            label = "Transactions",
                            value = state.summary.transactionCount.toString(),
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            label = "Daily average",
                            value = Money.format(
                                state.summary.averagePerDayPaise,
                                LocalCurrency.current,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (state.error != null) {
                    item {
                        Spacer(Modifier.height(16.dp))
                        ExpenseCard {
                            Text(
                                text = state.error.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }

                if (state.summary.transactionCount == 0) {
                    item {
                        Spacer(Modifier.height(20.dp))
                        ExpenseCard(contentPadding = PaddingValues(0.dp)) {
                            val isCurrentMonth = state.month == YearMonth.now()
                            EmptyState(
                                icon = Icons.Outlined.ReceiptLong,
                                title = if (isCurrentMonth) {
                                    "A clear month starts here"
                                } else {
                                    "Nothing recorded for ${Dates.monthLabel(state.month)}"
                                },
                                message = if (isCurrentMonth) {
                                    "Add your first expense and Expense will build a calm, " +
                                        "readable summary for the month."
                                } else {
                                    "There are no expenses for this month. " +
                                        "Your other months are still available."
                                },
                                actionLabel = if (isCurrentMonth) {
                                    "Add your first expense"
                                } else {
                                    "Go to current month"
                                },
                                onAction = {
                                    if (isCurrentMonth) {
                                        onAddExpense()
                                    } else {
                                        viewModel.selectMonth(YearMonth.now())
                                    }
                                },
                            )
                        }
                    }
                } else {
                    item {
                        Spacer(Modifier.height(24.dp))
                        SectionHeader(
                            title = "Spending by category",
                            actionLabel = "Reports",
                            onAction = onViewReports,
                        )
                    }
                    item {
                        Spacer(Modifier.height(8.dp))
                        CategoryOverviewCard(
                            state = state,
                            onAddExpense = onAddExpense,
                            onViewReports = onViewReports,
                        )
                    }
                    item {
                        Spacer(Modifier.height(24.dp))
                        SectionHeader(
                            title = "Recent transactions",
                            actionLabel = "View all",
                            onAction = onViewHistory,
                        )
                    }
                    item {
                        Spacer(Modifier.height(8.dp))
                        ExpenseCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                            state.recent.forEachIndexed { index, expense ->
                                val iconKey = state.categories
                                    .firstOrNull { it.id == expense.categoryId }
                                    ?.iconKey ?: "category"
                                ExpenseRow(
                                    expense = expense,
                                    categoryIconKey = iconKey,
                                    onClick = { onEditExpense(expense.id) },
                                    showDate = true,
                                )
                                if (index < state.recent.lastIndex) {
                                    LabeledDivider(Modifier.padding(horizontal = 14.dp))
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(28.dp)) }
            }
        }
    }

    if (showMonthPicker) {
        MonthPickerDialog(
            initialMonth = state.month,
            maxMonth = YearMonth.now(),
            onDismiss = { showMonthPicker = false },
            onSelect = { month ->
                showMonthPicker = false
                viewModel.selectMonth(month)
            },
        )
    }
}

@Composable
private fun HomeHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Expense",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Your money, clearly recorded.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .then(
                    Modifier.background(BlueTint),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.AccountBalanceWallet,
                contentDescription = null,
                tint = DarkBlue,
                modifier = Modifier.size(23.dp),
            )
        }
    }
}

@Composable
private fun HeroCard(state: HomeUiState) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = DarkBlue,
        border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.25f)),
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp)) {
            Text(
                text = "SPENT IN ${Dates.monthLabel(state.month).uppercase(Locale.getDefault())}",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.76f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = Money.format(state.summary.totalPaise, LocalCurrency.current),
                style = AmountHeroStyle,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .then(Modifier.background(Color.White.copy(alpha = 0.18f))),
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (state.summary.transactionCount == 1) {
                        "1 transaction"
                    } else {
                        "${state.summary.transactionCount} transactions"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f),
                )
                Text(
                    text = "Avg ${Money.format(state.summary.averagePerDayPaise, LocalCurrency.current)} / day",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f),
                )
            }
        }
    }
}

@Composable
private fun CategoryOverviewCard(
    state: HomeUiState,
    onAddExpense: () -> Unit,
    onViewReports: () -> Unit,
) {
    ExpenseCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
        if (state.categoryTotals.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.Category,
                title = "No category spending",
                message = "Add an expense to see how your month is divided.",
                actionLabel = "Add expense",
                onAction = onAddExpense,
            )
            return@ExpenseCard
        }
        val total = state.summary.totalPaise.coerceAtLeast(1L)
        val largest = state.categoryTotals.maxOfOrNull { it.totalPaise }?.coerceAtLeast(1L) ?: 1L
        state.categoryTotals.take(5).forEachIndexed { index, category ->
            val iconKey = state.categories.firstOrNull { it.id == category.categoryId }?.iconKey
                ?: "category"
            CategorySpendRow(
                name = category.name,
                iconKey = iconKey,
                amountPaise = category.totalPaise,
                transactionCount = category.transactionCount,
                fractionOfLargest = category.totalPaise.toFloat() / largest.toFloat(),
                sharePercent = ((category.totalPaise * 100) / total).toInt(),
            )
            if (index < minOf(4, state.categoryTotals.lastIndex)) {
                LabeledDivider()
            }
        }
        if (state.categoryTotals.size > 5) {
            LabeledDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onViewReports) {
                    Text(
                        text = "View full breakdown",
                        style = MaterialTheme.typography.labelMedium,
                        color = DarkBlue,
                    )
                }
            }
        }
    }
}
