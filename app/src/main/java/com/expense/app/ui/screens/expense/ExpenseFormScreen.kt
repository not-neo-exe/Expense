package com.expense.app.ui.screens.expense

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expense.app.di.AppContainer
import com.expense.app.domain.util.Dates
import com.expense.app.ui.components.CategoryIconBadge
import com.expense.app.ui.components.ConfirmDialog
import com.expense.app.ui.components.ExpenseTopBar
import com.expense.app.ui.components.LoadingState
import com.expense.app.ui.components.PaymentIconBadge
import com.expense.app.ui.components.categoryIconFor
import com.expense.app.ui.components.paymentIconFor
import com.expense.app.ui.theme.Background
import com.expense.app.ui.theme.DarkBlue
import com.expense.app.ui.theme.ErrorRed
import com.expense.app.ui.theme.LocalCurrency
import com.expense.app.ui.theme.OnPrimaryContainer
import com.expense.app.ui.theme.OutlineVariantWarm
import com.expense.app.ui.theme.PrimaryBlue
import com.expense.app.ui.theme.PrimaryContainer
import com.expense.app.ui.theme.SurfaceWhite
import com.expense.app.ui.theme.TextPrimary
import com.expense.app.ui.theme.TextSecondary
import com.expense.app.ui.viewmodel.ExpenseViewModelFactory
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExpenseFormScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onSaved: (isEditing: Boolean) -> Unit,
) {
    val viewModel: ExpenseFormViewModel = viewModel(
        factory = remember(container) {
            ExpenseViewModelFactory { handle ->
                ExpenseFormViewModel(
                    savedStateHandle = handle,
                    expenseRepository = container.expenseRepository,
                    categoryRepository = container.categoryRepository,
                    paymentMethodRepository = container.paymentMethodRepository,
                    preferences = container.preferences,
                    messenger = container.messenger,
                )
            }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val amountFocus = remember { FocusRequester() }
    val descriptionFocus = remember { FocusRequester() }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is FormEvent.Saved) onSaved(state.isEditing)
        }
    }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading && !state.isEditing) {
            amountFocus.requestFocus()
            keyboard?.show()
        }
    }

    Scaffold(
        containerColor = Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ExpenseTopBar(
                title = if (state.isEditing) "Edit expense" else "New expense",
                onBack = onBack,
                actions = {
                    if (state.isEditing) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            enabled = !state.isSaving,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete expense",
                                tint = ErrorRed,
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            Surface(color = Background) {
                Column(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Button(
                        onClick = viewModel::save,
                        enabled = !state.isSaving && !state.isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DarkBlue,
                            contentColor = Color.White,
                            disabledContainerColor = DarkBlue.copy(alpha = 0.45f),
                            disabledContentColor = Color.White.copy(alpha = 0.8f),
                        ),
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Saving…", style = MaterialTheme.typography.labelLarge)
                        } else {
                            Text(
                                text = if (state.isEditing) "Save changes" else "Save expense",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        if (state.isLoading) {
            LoadingState(
                message = "Preparing your expense…",
                modifier = Modifier.padding(padding),
            )
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
        ) {
            state.generalError?.let { message ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
            }

            AmountCard(
                amountInput = state.amountInput,
                amountError = state.amountError,
                onAmountChange = viewModel::onAmountChange,
                focusRequester = amountFocus,
                onNext = {
                    focusManager.moveFocus(FocusDirection.Down)
                },
            )

            Spacer(Modifier.height(14.dp))
            androidx.compose.material3.OutlinedTextField(
                value = state.description,
                onValueChange = viewModel::onDescriptionChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(descriptionFocus),
                label = { Text("Description") },
                placeholder = { Text("What was this for?") },
                singleLine = true,
                isError = state.descriptionError != null,
                supportingText = state.descriptionError?.let { error ->
                    { Text(error, color = ErrorRed) }
                },
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        keyboard?.hide()
                    },
                ),
                colors = formFieldColors(),
            )

            Spacer(Modifier.height(22.dp))
            FormSectionLabel(title = "Category", error = state.categoryError)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.categories.forEach { category ->
                    FilterChip(
                        selected = state.selectedCategoryId == category.id,
                        onClick = { viewModel.onCategorySelected(category.id) },
                        label = {
                            Text(
                                text = category.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = categoryIconFor(category.iconKey),
                                contentDescription = null,
                                modifier = Modifier.size(17.dp),
                            )
                        },
                        colors = formChipColors(),
                    )
                }
            }
            if (state.categories.isEmpty()) {
                Text(
                    text = "No categories available. Add one in Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }

            Spacer(Modifier.height(22.dp))
            FormSectionLabel(title = "Payment method", error = state.paymentError)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.paymentMethods.forEach { method ->
                    FilterChip(
                        selected = state.selectedPaymentMethod == method.name,
                        onClick = { viewModel.onPaymentMethodSelected(method.name) },
                        label = { Text(method.name, maxLines = 1) },
                        leadingIcon = {
                            Icon(
                                imageVector = paymentIconFor(method.name),
                                contentDescription = null,
                                modifier = Modifier.size(17.dp),
                            )
                        },
                        colors = formChipColors(),
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            FormSectionLabel(title = "Date", error = state.dateError)
            Spacer(Modifier.height(8.dp))
            DateRow(
                date = state.date,
                onClick = { showDatePicker = true },
            )
            if (state.date != LocalDate.now()) {
                TextButton(onClick = { viewModel.onDateSelected(LocalDate.now()) }) {
                    Text("Use today", color = DarkBlue)
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = "Your amount, description, category and payment method are required.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            Spacer(Modifier.height(18.dp))
        }
    }

    if (showDatePicker) {
        ExpenseDatePickerDialog(
            initialDate = state.date,
            onDismiss = { showDatePicker = false },
            onSelect = { date ->
                showDatePicker = false
                viewModel.onDateSelected(date)
            },
        )
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = "Delete expense?",
            message = "This expense will be permanently deleted. This can't be undone.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteExpense()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

@Composable
private fun AmountCard(
    amountInput: String,
    amountError: String?,
    onAmountChange: (String) -> Unit,
    focusRequester: FocusRequester,
    onNext: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceWhite,
        border = BorderStroke(
            1.dp,
            if (amountError != null) ErrorRed.copy(alpha = 0.6f) else OutlineVariantWarm,
        ),
        shadowElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Text(
                text = "Amount",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = LocalCurrency.current.symbol,
                    style = MaterialTheme.typography.displaySmall,
                    color = DarkBlue,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.width(6.dp))
                BasicTextField(
                    value = amountInput,
                    onValueChange = onAmountChange,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    textStyle = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontFeatureSettings = "tnum",
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(PrimaryBlue),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(onNext = { onNext() }),
                    decorationBox = { innerTextField ->
                        Box {
                            if (amountInput.isEmpty()) {
                                Text(
                                    text = "0.00",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextSecondary.copy(alpha = 0.35f),
                                        fontFeatureSettings = "tnum",
                                    ),
                                )
                            }
                            innerTextField()
                        }
                    },
                )
            }
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(thickness = 1.dp, color = OutlineVariantWarm)
            if (amountError != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = amountError,
                    style = MaterialTheme.typography.bodySmall,
                    color = ErrorRed,
                )
            }
        }
    }
}

@Composable
private fun FormSectionLabel(title: String, error: String?) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
        )
        if (error != null) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = ErrorRed,
            )
        }
    }
}

@Composable
private fun DateRow(date: LocalDate, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineVariantWarm),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(PrimaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    tint = DarkBlue,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Date",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (date == LocalDate.now()) {
                        "Today · ${Dates.mediumDate(date)}"
                    } else {
                        Dates.fullDate(date)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                )
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = TextSecondary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseDatePickerDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onSelect: (LocalDate) -> Unit,
) {
    val today = LocalDate.now()
    val todayUtcMillis = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val selectableDates = remember(todayUtcMillis) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis <= todayUtcMillis

            override fun isSelectableYear(year: Int): Boolean = year <= today.year
        }
    }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDate.atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli(),
        selectableDates = selectableDates,
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        onSelect(
                            Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate(),
                        )
                    } ?: onDismiss()
                },
            ) {
                Text("Choose date", color = DarkBlue)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
        shape = MaterialTheme.shapes.large,
        colors = androidx.compose.material3.DatePickerDefaults.colors(
            containerColor = SurfaceWhite,
        ),
    ) {
        DatePicker(
            state = pickerState,
            showModeToggle = false,
            title = {
                Text(
                    text = "Expense date",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 24.dp, top = 16.dp),
                )
            },
        )
    }
}

@Composable
private fun formFieldColors() = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
    focusedContainerColor = SurfaceWhite,
    unfocusedContainerColor = SurfaceWhite,
    focusedBorderColor = PrimaryBlue,
    unfocusedBorderColor = OutlineVariantWarm,
    cursorColor = PrimaryBlue,
    focusedLabelColor = DarkBlue,
    unfocusedLabelColor = TextSecondary,
)

@Composable
private fun formChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = SurfaceWhite,
    labelColor = TextPrimary,
    iconColor = TextSecondary,
    selectedContainerColor = PrimaryContainer,
    selectedLabelColor = OnPrimaryContainer,
    selectedLeadingIconColor = DarkBlue,
)
