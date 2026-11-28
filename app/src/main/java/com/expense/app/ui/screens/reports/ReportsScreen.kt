package com.expense.app.ui.screens.reports

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingFlat
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expense.app.di.AppContainer
import com.expense.app.domain.model.Money
import com.expense.app.domain.util.Dates
import com.expense.app.ui.components.AmountText
import com.expense.app.ui.components.CategorySpendRow
import com.expense.app.ui.components.DailyTrendChart
import com.expense.app.ui.components.EmptyState
import com.expense.app.ui.components.ExpenseCard
import com.expense.app.ui.components.ExpenseTopBar
import com.expense.app.ui.components.LabeledDivider
import com.expense.app.ui.components.LoadingState
import com.expense.app.ui.components.MonthComparisonRow
import com.expense.app.ui.components.MonthPickerDialog
import com.expense.app.ui.components.MonthSelector
import com.expense.app.ui.components.PaymentSpendRow
import com.expense.app.ui.components.SectionHeader
import com.expense.app.ui.components.StatTile
import com.expense.app.ui.theme.AmountHeroStyle
import com.expense.app.ui.theme.Background
import com.expense.app.ui.theme.BlueTint
import com.expense.app.ui.theme.DarkBlue
import com.expense.app.ui.theme.LocalCurrency
import com.expense.app.ui.theme.OutlineVariantWarm
import com.expense.app.ui.theme.PrimaryBlue
import com.expense.app.ui.theme.SuccessGreen
import com.expense.app.ui.theme.SurfaceWhite
import com.expense.app.ui.theme.TextPrimary
import com.expense.app.ui.theme.TextSecondary
import com.expense.app.ui.viewmodel.ExpenseViewModelFactory
import java.time.YearMonth
import kotlin.math.abs

@Composable
fun ReportsScreen(
    container: AppContainer,
    onOpenPdf: (YearMonth) -> Unit,
) {
    val viewModel: ReportsViewModel = viewModel(
        factory = remember(container) {
            ExpenseViewModelFactory { handle ->
                ReportsViewModel(
                    context = container.appContext,
                    savedStateHandle = handle,
                    expenseRepository = container.expenseRepository,
                    categoryRepository = container.categoryRepository,
                    messenger = container.messenger,
                )
            }
        },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isExporting by viewModel.isExporting.collectAsStateWithLifecycle()
    var showMonthPicker by remember { mutableStateOf(false) }
    val currency = LocalCurrency.current

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) viewModel.exportCsv(uri)
    }

    Scaffold(
        containerColor = Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { ExpenseTopBar(title = "Reports") },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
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
                item { LoadingState("Building your report…") }
            } else {
                item {
                    Spacer(Modifier.height(16.dp))
                    ReportSummaryCard(state = state, currency = currency)
                }

                if (state.error != null) {
                    item {
                        Spacer(Modifier.height(14.dp))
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
                        Spacer(Modifier.height(16.dp))
                        ExpenseCard(contentPadding = PaddingValues(0.dp)) {
                            EmptyState(
                                icon = Icons.Outlined.BarChart,
                                title = "No spending in ${Dates.monthLabel(state.month)}",
                                message = "Add an expense in this month to see totals, trends and " +
                                    "category breakdowns.",
                            )
                        }
                    }
                } else {
                    item {
                        Spacer(Modifier.height(24.dp))
                        SectionHeader(title = "Daily trend")
                    }
                    item {
                        Spacer(Modifier.height(8.dp))
                        ExpenseCard {
                            DailyTrendChart(
                                month = state.month,
                                dailyTotals = state.dailyTotals,
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Spending by day of month. The darkest bar is the " +
                                    "highest day.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }

                    item {
                        Spacer(Modifier.height(24.dp))
                        SectionHeader(title = "Spending by category")
                    }
                    item {
                        Spacer(Modifier.height(8.dp))
                        ExpenseCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
                            val total = state.summary.totalPaise.coerceAtLeast(1L)
                            val largest = state.largestCategory.coerceAtLeast(1L)
                            state.categoryTotals.forEachIndexed { index, category ->
                                val iconKey = state.categories
                                    .firstOrNull { it.id == category.categoryId }
                                    ?.iconKey ?: "category"
                                CategorySpendRow(
                                    name = category.name,
                                    iconKey = iconKey,
                                    amountPaise = category.totalPaise,
                                    transactionCount = category.transactionCount,
                                    fractionOfLargest = category.totalPaise.toFloat() /
                                        largest.toFloat(),
                                    sharePercent = ((category.totalPaise * 100) / total).toInt(),
                                )
                                if (index < state.categoryTotals.lastIndex) {
                                    LabeledDivider()
                                }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(24.dp))
                        SectionHeader(title = "Spending by payment method")
                    }
                    item {
                        Spacer(Modifier.height(8.dp))
                        ExpenseCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
                            val total = state.summary.totalPaise.coerceAtLeast(1L)
                            state.paymentTotals.forEachIndexed { index, method ->
                                PaymentSpendRow(
                                    method = method.paymentMethod,
                                    amountPaise = method.totalPaise,
                                    transactionCount = method.transactionCount,
                                    sharePercent = ((method.totalPaise * 100) / total).toInt(),
                                )
                                if (index < state.paymentTotals.lastIndex) {
                                    LabeledDivider()
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(24.dp))
                    SectionHeader(title = "Compared with previous months")
                }
                item {
                    Spacer(Modifier.height(8.dp))
                    ExpenseCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                        if (state.monthlyTotals.isEmpty()) {
                            Text(
                                text = "No earlier months to compare yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        } else {
                            val largest = state.monthlyTotals
                                .maxOfOrNull { it.totalPaise }
                                ?.coerceAtLeast(1L) ?: 1L
                            state.monthlyTotals.forEachIndexed { index, monthTotal ->
                                MonthComparisonRow(
                                    month = monthTotal.month,
                                    amountPaise = monthTotal.totalPaise,
                                    fractionOfLargest = monthTotal.totalPaise.toFloat() /
                                        largest.toFloat(),
                                    selected = monthTotal.month == state.month,
                                    onClick = { viewModel.selectMonth(monthTotal.month) },
                                )
                                if (index < state.monthlyTotals.lastIndex) {
                                    Spacer(Modifier.height(2.dp))
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Tap a month to open its report.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(24.dp))
                    SectionHeader(title = "Export ${Dates.monthLabel(state.month)}")
                }
                item {
                    Spacer(Modifier.height(8.dp))
                    ExpenseCard {
                        Text(
                            text = "Create a printable PDF for your records, or a CSV " +
                                "spreadsheet you can open on a computer.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { onOpenPdf(state.month) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DarkBlue,
                                contentColor = Color.White,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(Modifier.width(9.dp))
                            Text("PDF report", style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { csvLauncher.launch(viewModel.csvFileName()) },
                            enabled = !isExporting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, OutlineVariantWarm),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = DarkBlue,
                            ),
                        ) {
                            if (isExporting) {
                                CircularProgressIndicator(
                                    color = PrimaryBlue,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(9.dp))
                                Text("Preparing…", style = MaterialTheme.typography.labelLarge)
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Description,
                                    contentDescription = null,
                                    modifier = Modifier.size(19.dp),
                                )
                                Spacer(Modifier.width(9.dp))
                                Text("Save CSV file", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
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
private fun ReportSummaryCard(state: ReportsUiState, currency: com.expense.app.domain.model.Currency) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineVariantWarm),
        shadowElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "TOTAL SPENT · ${Dates.monthLabel(state.month).uppercase()}",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = Money.format(state.summary.totalPaise, currency),
                style = AmountHeroStyle,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "Transactions",
                    value = state.summary.transactionCount.toString(),
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "Daily average",
                    value = Money.format(state.summary.averagePerDayPaise, currency),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(14.dp))
            ChangeLine(state = state, currency = currency)
        }
    }
}

@Composable
private fun ChangeLine(state: ReportsUiState, currency: com.expense.app.domain.model.Currency) {
    val current = state.summary.totalPaise
    val previous = state.previousMonthTotal
    val label: String
    val color: Color
    val icon = when {
        previous <= 0L -> {
            label = if (current > 0L) {
                "No spending recorded in ${Dates.monthShortLabel(state.month.minusMonths(1))}."
            } else {
                "No spending recorded this month."
            }
            color = TextSecondary
            Icons.Outlined.TrendingFlat
        }

        current == previous -> {
            label = "Same as ${Dates.monthShortLabel(state.month.minusMonths(1))}."
            color = TextSecondary
            Icons.Outlined.TrendingFlat
        }

        current > previous -> {
            val percent = ((current - previous) * 100) / previous
            label = "$percent% more than ${Dates.monthShortLabel(state.month.minusMonths(1))} " +
                "(${Money.format(previous, currency)})."
            color = com.expense.app.ui.theme.WarningAmber
            Icons.Outlined.TrendingUp
        }

        else -> {
            val percent = (abs(current - previous) * 100) / previous
            label = "$percent% less than ${Dates.monthShortLabel(state.month.minusMonths(1))} " +
                "(${Money.format(previous, currency)})."
            color = SuccessGreen
            Icons.Outlined.TrendingDown
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = BlueTint,
            modifier = Modifier.size(34.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            textAlign = TextAlign.Start,
        )
    }
}
