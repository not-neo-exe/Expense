package com.expense.app.ui.screens.settings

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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expense.app.di.AppContainer
import com.expense.app.domain.model.PaymentMethodOption
import com.expense.app.ui.components.ConfirmDialog
import com.expense.app.ui.components.ExpenseCard
import com.expense.app.ui.components.ExpenseTopBar
import com.expense.app.ui.components.LabeledDivider
import com.expense.app.ui.components.PaymentIconBadge
import com.expense.app.ui.theme.Background
import com.expense.app.ui.theme.DarkBlue
import com.expense.app.ui.theme.ErrorRed
import com.expense.app.ui.theme.OutlineVariantWarm
import com.expense.app.ui.theme.PrimaryBlue
import com.expense.app.ui.theme.SurfaceWhite
import com.expense.app.ui.theme.TextPrimary
import com.expense.app.ui.theme.TextSecondary
import com.expense.app.ui.viewmodel.ExpenseViewModelFactory

@Composable
fun ManagePaymentMethodsScreen(
    container: AppContainer,
    onBack: () -> Unit,
) {
    val viewModel: ManagePaymentMethodsViewModel = viewModel(
        factory = remember(container) {
            ExpenseViewModelFactory {
                ManagePaymentMethodsViewModel(
                    paymentMethodRepository = container.paymentMethodRepository,
                    messenger = container.messenger,
                )
            }
        },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editorTarget by remember { mutableStateOf<PaymentMethodOption?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<PaymentMethodOption?>(null) }

    Scaffold(
        containerColor = Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ExpenseTopBar(
                title = "Payment methods",
                onBack = onBack,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editorTarget = null
                    showEditor = true
                },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                },
                text = { Text("Add method", style = MaterialTheme.typography.labelLarge) },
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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    text = "Payment methods help you see how you paid. Built-in methods can be " +
                        "renamed but not removed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            item {
                ExpenseCard(contentPadding = PaddingValues(0.dp)) {
                    state.methods.forEachIndexed { index, method ->
                        PaymentMethodRow(
                            method = method,
                            onEdit = {
                                editorTarget = method
                                showEditor = true
                            },
                            onDelete = { pendingDelete = method },
                        )
                        if (index < state.methods.lastIndex) {
                            LabeledDivider(Modifier.padding(start = 66.dp))
                        }
                    }
                }
            }
            item {
                Text(
                    text = "Renaming a payment method updates your existing expenses so monthly " +
                        "totals stay together. Removing one never deletes past expenses.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }

    if (showEditor) {
        PaymentMethodEditorDialog(
            initial = editorTarget,
            isWorking = state.isWorking,
            onDismiss = { showEditor = false },
            onSave = { name, onResult ->
                val target = editorTarget
                if (target == null) {
                    viewModel.add(name) { error ->
                        if (error == null) showEditor = false else onResult(error)
                    }
                } else {
                    viewModel.update(target.id, name) { error ->
                        if (error == null) showEditor = false else onResult(error)
                    }
                }
            },
        )
    }

    pendingDelete?.let { method ->
        ConfirmDialog(
            title = "Remove payment method?",
            message = "\"${method.name}\" will no longer be available for new expenses. " +
                "Existing expenses keep the method they were saved with.",
            confirmLabel = "Remove",
            destructive = true,
            onConfirm = {
                viewModel.delete(method.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun PaymentMethodRow(
    method: PaymentMethodOption,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PaymentIconBadge(method = method.name, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = method.name,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (method.isDefault) "Built-in method" else "Custom method",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
        IconButton(onClick = onEdit) {
            Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = "Edit ${method.name}",
                tint = TextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
        if (!method.isDefault) {
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Remove ${method.name}",
                    tint = ErrorRed,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun PaymentMethodEditorDialog(
    initial: PaymentMethodOption?,
    isWorking: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, (String?) -> Unit) -> Unit,
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var error by remember(initial) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isWorking) onDismiss() },
        title = {
            Text(
                text = if (initial == null) "Add payment method" else "Edit payment method",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it.take(30)
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Payment method name") },
                placeholder = { Text("e.g. Wallet") },
                singleLine = true,
                isError = error != null,
                supportingText = error?.let { message ->
                    { Text(message, color = ErrorRed) }
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceWhite,
                    unfocusedContainerColor = SurfaceWhite,
                    focusedBorderColor = PrimaryBlue,
                    unfocusedBorderColor = OutlineVariantWarm,
                    cursorColor = PrimaryBlue,
                ),
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val clean = name.trim()
                    if (clean.isEmpty()) {
                        error = "Enter a payment method name."
                    } else {
                        onSave(clean) { message -> error = message }
                    }
                },
                enabled = !isWorking,
            ) {
                Text(
                    text = if (initial == null) "Add" else "Save",
                    color = if (isWorking) TextSecondary else DarkBlue,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isWorking) {
                Text("Cancel", color = TextSecondary)
            }
        },
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
    )
}
