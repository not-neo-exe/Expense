package com.expense.app.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expense.app.di.AppContainer
import com.expense.app.domain.model.Category
import com.expense.app.domain.util.CategoryIconCatalog
import com.expense.app.ui.components.CategoryIconBadge
import com.expense.app.ui.components.ConfirmDialog
import com.expense.app.ui.components.ExpenseCard
import com.expense.app.ui.components.ExpenseTopBar
import com.expense.app.ui.components.LabeledDivider
import com.expense.app.ui.components.categoryIconFor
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManageCategoriesScreen(
    container: AppContainer,
    onBack: () -> Unit,
) {
    val viewModel: ManageCategoriesViewModel = viewModel(
        factory = remember(container) {
            ExpenseViewModelFactory {
                ManageCategoriesViewModel(
                    categoryRepository = container.categoryRepository,
                    messenger = container.messenger,
                )
            }
        },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editorTarget by remember { mutableStateOf<Category?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Category?>(null) }

    Scaffold(
        containerColor = Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ExpenseTopBar(
                title = "Categories",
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
                text = { Text("Add category", style = MaterialTheme.typography.labelLarge) },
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
                    text = "Categories keep your monthly totals readable. Built-in categories " +
                        "can be renamed but not removed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            item {
                ExpenseCard(contentPadding = PaddingValues(0.dp)) {
                    state.categories.forEachIndexed { index, category ->
                        CategoryRow(
                            category = category,
                            onEdit = {
                                editorTarget = category
                                showEditor = true
                            },
                            onDelete = { pendingDelete = category },
                        )
                        if (index < state.categories.lastIndex) {
                            LabeledDivider(Modifier.padding(start = 66.dp))
                        }
                    }
                }
            }
            item {
                Text(
                    text = "Removing a category never deletes past expenses. Each expense keeps " +
                        "the category name it was saved with.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }

    if (showEditor) {
        CategoryEditorDialog(
            initial = editorTarget,
            isWorking = state.isWorking,
            onDismiss = { showEditor = false },
            onSave = { name, iconKey, onResult ->
                val target = editorTarget
                if (target == null) {
                    viewModel.add(name, iconKey) { error ->
                        if (error == null) {
                            showEditor = false
                        } else {
                            onResult(error)
                        }
                    }
                } else {
                    viewModel.update(target.id, name, iconKey) { error ->
                        if (error == null) {
                            showEditor = false
                        } else {
                            onResult(error)
                        }
                    }
                }
            },
        )
    }

    pendingDelete?.let { category ->
        ConfirmDialog(
            title = "Remove category?",
            message = "\"${category.name}\" will no longer be available for new expenses. " +
                "Existing expenses keep this name in your history and reports.",
            confirmLabel = "Remove",
            destructive = true,
            onConfirm = {
                viewModel.delete(category.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun CategoryRow(
    category: Category,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryIconBadge(iconKey = category.iconKey, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = category.name,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (category.isDefault) "Built-in category" else "Custom category",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
        IconButton(onClick = onEdit) {
            Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = "Edit ${category.name}",
                tint = TextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
        if (!category.isDefault) {
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Remove ${category.name}",
                    tint = ErrorRed,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryEditorDialog(
    initial: Category?,
    isWorking: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, (String?) -> Unit) -> Unit,
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var iconKey by remember(initial) {
        mutableStateOf(initial?.iconKey ?: CategoryIconCatalog.DEFAULT)
    }
    var error by remember(initial) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isWorking) onDismiss() },
        title = {
            Text(
                text = if (initial == null) "Add category" else "Edit category",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(40)
                        error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Category name") },
                    placeholder = { Text("e.g. Garden") },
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
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Icon",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CategoryIconCatalog.keys.forEach { key ->
                        val selected = key == iconKey
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (selected) BlueTint else SurfaceWhite)
                                .clickable { iconKey = key }
                                .semantics {
                                    contentDescription = if (selected) {
                                        "Selected category icon"
                                    } else {
                                        "Category icon option"
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = categoryIconFor(key),
                                contentDescription = null,
                                tint = if (selected) DarkBlue else TextSecondary,
                                modifier = Modifier.size(21.dp),
                            )
                            if (selected) {
                                Surface(
                                    shape = CircleShape,
                                    color = PrimaryBlue,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(12.dp),
                                ) {}
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val clean = name.trim()
                    if (clean.isEmpty()) {
                        error = "Enter a category name."
                    } else {
                        onSave(clean, iconKey) { message -> error = message }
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
