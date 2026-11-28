package com.expense.app.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expense.app.di.AppContainer
import com.expense.app.domain.model.Currency
import com.expense.app.ui.components.ConfirmDialog
import com.expense.app.ui.components.ExpenseCard
import com.expense.app.ui.components.ExpenseTopBar
import com.expense.app.ui.components.SectionHeader
import com.expense.app.ui.theme.Background
import com.expense.app.ui.theme.BlueTint
import com.expense.app.ui.theme.DarkBlue
import com.expense.app.ui.theme.ErrorRed
import com.expense.app.ui.theme.OutlineVariantWarm
import com.expense.app.ui.theme.PrimaryBlue
import com.expense.app.ui.theme.SurfaceWhite
import com.expense.app.ui.theme.TextPrimary
import com.expense.app.ui.theme.TextSecondary
import com.expense.app.ui.viewmodel.ExpenseViewModelFactory

@Composable
fun SettingsScreen(
    container: AppContainer,
    onManageCategories: () -> Unit,
    onManagePaymentMethods: () -> Unit,
    onAbout: () -> Unit,
) {
    val viewModel: SettingsViewModel = viewModel(
        factory = remember(container) {
            ExpenseViewModelFactory {
                SettingsViewModel(
                    context = container.appContext,
                    preferences = container.preferences,
                    expenseRepository = container.expenseRepository,
                    categoryRepository = container.categoryRepository,
                    paymentMethodRepository = container.paymentMethodRepository,
                    backupManager = container.backupManager,
                    appVersion = container.appVersion,
                    messenger = container.messenger,
                )
            }
        },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showCurrencyDialog by remember { mutableStateOf(false) }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) viewModel.writeBackup(uri)
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.readBackup(uri)
    }
    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) viewModel.exportAllCsv(uri)
    }

    Scaffold(
        containerColor = Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { ExpenseTopBar(title = "Settings") },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        ) {
            item {
                SectionHeader(title = "Display")
            }
            item {
                Spacer(Modifier.height(8.dp))
                ExpenseCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                    SettingsRow(
                        icon = Icons.Outlined.CurrencyExchange,
                        title = "Currency symbol",
                        subtitle = state.currency.label,
                        onClick = { showCurrencyDialog = true },
                    )
                }
            }

            item {
                Spacer(Modifier.height(24.dp))
                SectionHeader(title = "Organise")
            }
            item {
                Spacer(Modifier.height(8.dp))
                ExpenseCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                    SettingsRow(
                        icon = Icons.Outlined.Category,
                        title = "Categories",
                        subtitle = if (state.categories.size == 1) {
                            "1 category"
                        } else {
                            "${state.categories.size} categories"
                        },
                        onClick = onManageCategories,
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 62.dp),
                        thickness = 1.dp,
                        color = OutlineVariantWarm,
                    )
                    SettingsRow(
                        icon = Icons.Outlined.Payments,
                        title = "Payment methods",
                        subtitle = if (state.paymentMethods.size == 1) {
                            "1 method"
                        } else {
                            "${state.paymentMethods.size} methods"
                        },
                        onClick = onManagePaymentMethods,
                    )
                }
            }

            item {
                Spacer(Modifier.height(24.dp))
                SectionHeader(title = "Your data")
            }
            item {
                Spacer(Modifier.height(8.dp))
                ExpenseCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                    if (state.isWorking) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                color = PrimaryBlue,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Working on your data…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 62.dp),
                            thickness = 1.dp,
                            color = OutlineVariantWarm,
                        )
                    }
                    SettingsRow(
                        icon = Icons.Outlined.Backup,
                        title = "Back up all data",
                        subtitle = "Save a backup file you can restore later",
                        enabled = !state.isWorking,
                        onClick = { backupLauncher.launch(viewModel.backupFileName()) },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 62.dp),
                        thickness = 1.dp,
                        color = OutlineVariantWarm,
                    )
                    SettingsRow(
                        icon = Icons.Outlined.Restore,
                        title = "Restore from backup",
                        subtitle = "Replace this app's data with a backup file",
                        enabled = !state.isWorking,
                        onClick = { restoreLauncher.launch(arrayOf("*/*")) },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 62.dp),
                        thickness = 1.dp,
                        color = OutlineVariantWarm,
                    )
                    SettingsRow(
                        icon = Icons.Outlined.Description,
                        title = "Export all transactions (CSV)",
                        subtitle = "Open in a spreadsheet on your computer",
                        enabled = !state.isWorking,
                        onClick = { csvLauncher.launch(viewModel.csvFileName()) },
                    )
                }
            }

            item {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Everything stays on this device. Expense has no internet " +
                            "access and no account. Keep a backup file somewhere safe.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            item {
                Spacer(Modifier.height(20.dp))
                SectionHeader(title = "App")
            }
            item {
                Spacer(Modifier.height(8.dp))
                ExpenseCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                    SettingsRow(
                        icon = Icons.Outlined.Info,
                        title = "About Expense",
                        subtitle = "Version ${state.appVersion}",
                        onClick = onAbout,
                    )
                }
            }
        }
    }

    if (showCurrencyDialog) {
        CurrencyDialog(
            selected = state.currency,
            onDismiss = { showCurrencyDialog = false },
            onSelect = { currency ->
                viewModel.setCurrency(currency)
                showCurrencyDialog = false
            },
        )
    }

    state.pendingRestore?.let { pending ->
        ConfirmDialog(
            title = "Replace all data?",
            message = "This backup contains ${pending.expenseCount} expenses, " +
                "${pending.categoryCount} categories and ${pending.paymentMethodCount} payment " +
                "methods. Restoring it will replace everything currently in Expense. " +
                "This can't be undone unless you have a backup of the current data.",
            confirmLabel = "Replace data",
            destructive = true,
            onConfirm = viewModel::confirmRestore,
            onDismiss = viewModel::cancelRestore,
        )
    }

    state.errorDialog?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::dismissErrorDialog,
            title = { Text("Something went wrong", style = MaterialTheme.typography.titleLarge) },
            text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = viewModel::dismissErrorDialog) {
                    Text("OK", color = DarkBlue)
                }
            },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .then(
                    if (enabled) {
                        Modifier
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) DarkBlue else TextSecondary.copy(alpha = 0.5f),
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .padding(7.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = TextSecondary.copy(alpha = if (enabled) 1f else 0.4f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun CurrencyDialog(
    selected: Currency,
    onDismiss: () -> Unit,
    onSelect: (Currency) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Currency symbol", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column {
                Text(
                    text = "This changes how amounts are shown. It does not convert or change " +
                        "any saved values.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(10.dp))
                Currency.entries.forEach { currency ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(currency) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = currency == selected,
                            onClick = { onSelect(currency) },
                            colors = RadioButtonDefaults.colors(selectedColor = PrimaryBlue),
                        )
                        Spacer(Modifier.width(4.dp))
                        Column {
                            Text(
                                text = currency.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = "${currency.symbol} · ${currency.code}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
    )
}
