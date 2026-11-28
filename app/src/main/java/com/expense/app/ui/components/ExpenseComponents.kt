package com.expense.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.expense.app.domain.model.DailyTotal
import com.expense.app.domain.model.Expense
import com.expense.app.domain.model.Money
import com.expense.app.domain.util.Dates
import com.expense.app.ui.theme.AmountRowStyle
import com.expense.app.ui.theme.BlueTint
import com.expense.app.ui.theme.ChartTrack
import com.expense.app.ui.theme.DarkBlue
import com.expense.app.ui.theme.LocalCurrency
import com.expense.app.ui.theme.PrimaryBlue
import com.expense.app.ui.theme.TextPrimary
import com.expense.app.ui.theme.TextSecondary
import java.time.YearMonth
import kotlin.math.max
import kotlin.math.min

fun categoryIconFor(key: String): ImageVector = when (key) {
    "restaurant" -> Icons.Outlined.Restaurant
    "directions_bus" -> Icons.Outlined.DirectionsBus
    "bolt" -> Icons.Outlined.Bolt
    "shopping_bag" -> Icons.Outlined.ShoppingBag
    "medical_services" -> Icons.Outlined.MedicalServices
    "school" -> Icons.Outlined.School
    "home" -> Icons.Outlined.Home
    "movie" -> Icons.Outlined.Movie
    "local_cafe" -> Icons.Outlined.LocalCafe
    "local_gas_station" -> Icons.Outlined.LocalGasStation
    "flight" -> Icons.Outlined.Flight
    "pets" -> Icons.Outlined.Pets
    "fitness_center" -> Icons.Outlined.FitnessCenter
    "phone_android" -> Icons.Outlined.PhoneAndroid
    "checkroom" -> Icons.Outlined.Checkroom
    "savings" -> Icons.Outlined.Savings
    "card_giftcard" -> Icons.Outlined.CardGiftcard
    "subscriptions" -> Icons.Outlined.Subscriptions
    "work" -> Icons.Outlined.Work
    else -> Icons.Outlined.Category
}

fun paymentIconFor(method: String): ImageVector = when {
    method.contains("upi", ignoreCase = true) -> Icons.Outlined.QrCode2
    method.contains("debit", ignoreCase = true) ||
        method.contains("credit", ignoreCase = true) ||
        method.contains("card", ignoreCase = true) -> Icons.Outlined.CreditCard
    method.contains("bank", ignoreCase = true) -> Icons.Outlined.AccountBalance
    method.contains("cash", ignoreCase = true) -> Icons.Outlined.Payments
    method.contains("other", ignoreCase = true) -> Icons.Outlined.MoreHoriz
    else -> Icons.Outlined.AccountBalanceWallet
}

@Composable
fun CategoryIconBadge(
    iconKey: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    tint: Color = DarkBlue,
    background: Color = BlueTint,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = categoryIconFor(iconKey),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

@Composable
fun PaymentIconBadge(
    method: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(BlueTint),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = paymentIconFor(method),
            contentDescription = null,
            tint = DarkBlue,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

@Composable
fun AmountText(
    paise: Long,
    modifier: Modifier = Modifier,
    style: TextStyle = AmountRowStyle,
    color: Color = TextPrimary,
    withSymbol: Boolean = true,
) {
    Text(
        text = Money.format(paise, LocalCurrency.current, withSymbol = withSymbol),
        style = style,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
fun ExpenseRow(
    expense: Expense,
    categoryIconKey: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDate: Boolean = false,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryIconBadge(iconKey = categoryIconKey, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = expense.description,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "${expense.categoryName} · ${expense.paymentMethod}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            AmountText(expense.amountPaise)
            if (showDate) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = Dates.dayMonth(expense.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
        if (onEdit != null || onDelete != null) {
            Box {
                IconButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "More options for ${expense.description}",
                        tint = TextSecondary,
                    )
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                ) {
                    if (onEdit != null) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Edit, contentDescription = null)
                            },
                            onClick = {
                                menuOpen = false
                                onEdit()
                            },
                        )
                    }
                    if (onDelete != null) {
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CategorySpendRow(
    name: String,
    iconKey: String,
    amountPaise: Long,
    transactionCount: Int,
    fractionOfLargest: Float,
    sharePercent: Int,
    modifier: Modifier = Modifier,
) {
    val animatedFraction by animateFloatAsState(
        targetValue = fractionOfLargest.coerceIn(0f, 1f),
        animationSpec = tween(450),
        label = "categoryBar",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.Top,
    ) {
        CategoryIconBadge(iconKey = iconKey, size = 38.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                AmountText(paise = amountPaise, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(7.dp))
            ThinProgressBar(fraction = animatedFraction)
            Spacer(Modifier.height(5.dp))
            Text(
                text = "$sharePercent% of spending · " +
                    if (transactionCount == 1) "1 expense" else "$transactionCount expenses",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
fun PaymentSpendRow(
    method: String,
    amountPaise: Long,
    transactionCount: Int,
    sharePercent: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PaymentIconBadge(method = method, size = 38.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = method,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "$sharePercent% · " +
                    if (transactionCount == 1) "1 expense" else "$transactionCount expenses",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
        Spacer(Modifier.width(8.dp))
        AmountText(paise = amountPaise, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun DailyTrendChart(
    month: YearMonth,
    dailyTotals: List<DailyTotal>,
    modifier: Modifier = Modifier,
) {
    val total = dailyTotals.sumOf { it.totalPaise }
    val maxValue = dailyTotals.maxOfOrNull { it.totalPaise } ?: 0L
    val days = month.lengthOfMonth()
    val values = remember(month, dailyTotals) {
        val byDay = dailyTotals.associateBy { it.date.dayOfMonth }
        (1..days).map { day -> byDay[day]?.totalPaise ?: 0L }
    }

    if (total == 0L) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "No spending to chart yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
        }
        return
    }

    var visible by remember(month) { mutableStateOf(false) }
    LaunchedEffect(month) { visible = true }
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(550),
        label = "chartProgress",
    )
    val peakDay = values.indices.maxByOrNull { values[it] }?.plus(1) ?: 1
    val peakValue = values.getOrElse(peakDay - 1) { 0L }
    val description = "Daily spending chart for ${Dates.monthLabel(month)}. " +
        "Highest day is ${Dates.dayMonth(month.atDay(peakDay))} with " +
        "${Money.format(peakValue, LocalCurrency.current)}."

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
                .semantics { contentDescription = description },
        ) {
            val slot = size.width / days
            val barWidth = (slot * 0.62f).coerceAtLeast(2f)
            val baseline = size.height - 1f
            drawLine(
                color = ChartTrack,
                start = androidx.compose.ui.geometry.Offset(0f, baseline),
                end = androidx.compose.ui.geometry.Offset(size.width, baseline),
                strokeWidth = 1.5.dp.toPx(),
            )
            values.forEachIndexed { index, value ->
                if (value <= 0L) return@forEachIndexed
                val ratio = value.toFloat() / maxValue.toFloat()
                val barHeight = max(
                    3.dp.toPx(),
                    (size.height - 8.dp.toPx()) * ratio * progress,
                )
                val left = index * slot + (slot - barWidth) / 2f
                val color = if (value == maxValue) DarkBlue else PrimaryBlue.copy(alpha = 0.62f)
                drawRoundRect(
                    color = color,
                    topLeft = androidx.compose.ui.geometry.Offset(left, baseline - barHeight),
                    size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(min(barWidth / 2f, 3.dp.toPx())),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf(1, 10, 20, days).distinct().forEach { day ->
                Text(
                    text = day.toString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
fun MonthComparisonRow(
    month: YearMonth,
    amountPaise: Long,
    fractionOfLargest: Float,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background = if (selected) BlueTint else Color.Transparent
    val animatedFraction by animateFloatAsState(
        targetValue = fractionOfLargest.coerceIn(0f, 1f),
        animationSpec = tween(450),
        label = "monthBar",
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = Dates.monthShortLabel(month),
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) DarkBlue else TextPrimary,
                modifier = Modifier.weight(1f),
            )
            AmountText(
                paise = amountPaise,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) DarkBlue else TextPrimary,
            )
        }
        Spacer(Modifier.height(6.dp))
        ThinProgressBar(
            fraction = animatedFraction,
            color = if (selected) PrimaryBlue else PrimaryBlue.copy(alpha = 0.45f),
        )
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    androidx.compose.material3.Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            com.expense.app.ui.theme.OutlineVariantWarm,
        ),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun InfoLine(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
        modifier = modifier.widthIn(max = 600.dp),
    )
}
