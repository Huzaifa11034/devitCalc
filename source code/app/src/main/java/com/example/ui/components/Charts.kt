package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DebitExpense
import java.time.YearMonth
import java.util.Locale
import kotlin.math.max

data class CategorySpend(
    val topicName: String,
    val topicColor: String,
    val totalAmount: Double,
    val percentage: Float,
    val transactionCount: Int
)

@Composable
fun MonthlyDailyBarChart(
    yearMonth: YearMonth,
    expenses: List<DebitExpense>,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val daysInMonth = yearMonth.lengthOfMonth()
    val dailySums = remember(expenses, daysInMonth) {
        val map = mutableMapOf<Int, Double>()
        for (d in 1..daysInMonth) map[d] = 0.0
        expenses.forEach { exp ->
            val dayPart = exp.dateString.split("-").getOrNull(2)?.toIntOrNull()
            if (dayPart != null && dayPart in 1..daysInMonth) {
                map[dayPart] = (map[dayPart] ?: 0.0) + exp.amount
            }
        }
        map
    }

    val maxDailyAmount = remember(dailySums) {
        max(1.0, dailySums.values.maxOrNull() ?: 1.0)
    }

    var selectedDay by remember(yearMonth) { mutableStateOf<Int?>(null) }
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant

    val animationProgress = remember { Animatable(0f) }
    LaunchedEffect(yearMonth, expenses) {
        animationProgress.snapTo(0f)
        animationProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing)
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("monthly_bar_chart_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Daily Expenditure Trend",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap a bar to see day breakdown",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (selectedDay != null) {
                    val dayAmt = dailySums[selectedDay] ?: 0.0
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Text(
                            text = "Day $selectedDay: $currencySymbol${String.format(Locale.US, "%.2f", dayAmt)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Canvas Chart
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                val widthPx = constraints.maxWidth.toFloat()
                val heightPx = constraints.maxHeight.toFloat()
                val bottomPaddingPx = 36f
                val topPaddingPx = 16f
                val chartHeightPx = heightPx - bottomPaddingPx - topPaddingPx

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(daysInMonth, dailySums) {
                            detectTapGestures { offset ->
                                val slotWidth = widthPx / daysInMonth
                                val tappedIndex = (offset.x / slotWidth).toInt() + 1
                                if (tappedIndex in 1..daysInMonth) {
                                    selectedDay = tappedIndex
                                }
                            }
                        }
                ) {
                    val slotWidth = size.width / daysInMonth
                    val barWidth = max(2f, slotWidth * 0.65f)

                    // Draw baseline
                    drawLine(
                        color = surfaceVariant.copy(alpha = 0.6f),
                        start = Offset(0f, size.height - bottomPaddingPx),
                        end = Offset(size.width, size.height - bottomPaddingPx),
                        strokeWidth = 1.5.dp.toPx()
                    )

                    // Draw bars
                    for (day in 1..daysInMonth) {
                        val amt = dailySums[day] ?: 0.0
                        val barHeight = ((amt / maxDailyAmount) * chartHeightPx * animationProgress.value).toFloat()
                        val centerX = (day - 0.5f) * slotWidth
                        val left = centerX - (barWidth / 2f)
                        val top = size.height - bottomPaddingPx - max(barHeight, if (amt > 0) 6f else 0f)

                        val isSelected = selectedDay == day
                        val isNonZero = amt > 0

                        val barBrush = if (isSelected) {
                            Brush.verticalGradient(
                                colors = listOf(tertiaryColor, primaryColor),
                                startY = top,
                                endY = size.height - bottomPaddingPx
                            )
                        } else if (isNonZero) {
                            Brush.verticalGradient(
                                colors = listOf(primaryColor, primaryColor.copy(alpha = 0.5f)),
                                startY = top,
                                endY = size.height - bottomPaddingPx
                            )
                        } else {
                            Brush.verticalGradient(
                                colors = listOf(surfaceVariant.copy(alpha = 0.4f), surfaceVariant.copy(alpha = 0.2f)),
                                startY = size.height - bottomPaddingPx - 4f,
                                endY = size.height - bottomPaddingPx
                            )
                        }

                        // Draw background slot line if zero
                        if (!isNonZero) {
                            drawRoundRect(
                                color = surfaceVariant.copy(alpha = 0.35f),
                                topLeft = Offset(left, size.height - bottomPaddingPx - 4f),
                                size = Size(barWidth, 4f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f)
                            )
                        } else {
                            drawRoundRect(
                                brush = barBrush,
                                topLeft = Offset(left, top),
                                size = Size(barWidth, max(barHeight, 6f)),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f, barWidth / 2f)
                            )
                        }
                    }
                }

                // X-Axis Day Markers
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val keyDays = listOf(1, 5, 10, 15, 20, 25, daysInMonth)
                    keyDays.forEach { day ->
                        Text(
                            text = "$day",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedDay == day) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            fontWeight = if (selectedDay == day) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.clickable { selectedDay = day }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryBreakdownDonutChart(
    expenses: List<DebitExpense>,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val categorySpends = remember(expenses) {
        val total = expenses.sumOf { it.amount }
        if (total <= 0.0) {
            emptyList()
        } else {
            val group = expenses.groupBy { it.topicName }
            group.map { (topicName, items) ->
                val sum = items.sumOf { it.amount }
                val color = items.firstOrNull()?.topicColor ?: "#673AB7"
                CategorySpend(
                    topicName = topicName,
                    topicColor = color,
                    totalAmount = sum,
                    percentage = (sum / total).toFloat(),
                    transactionCount = items.size
                )
            }.sortedByDescending { it.totalAmount }
        }
    }

    val totalDebit = remember(expenses) { expenses.sumOf { it.amount } }

    val animationProgress = remember { Animatable(0f) }
    LaunchedEffect(expenses) {
        animationProgress.snapTo(0f)
        animationProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("category_breakdown_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Expenditure by Topic",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Distribution across expense categories",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (categorySpends.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No debits recorded for this period",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Donut Canvas
                    Box(
                        modifier = Modifier
                            .size(140.dp)
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 18.dp.toPx()
                            val radius = (size.minDimension - strokeWidth) / 2
                            val center = Offset(size.width / 2, size.height / 2)

                            var startAngle = -90f

                            categorySpends.forEach { item ->
                                val sweepAngle = item.percentage * 360f * animationProgress.value
                                val itemColor = TopicIconHelper.parseColor(item.topicColor)

                                drawArc(
                                    color = itemColor,
                                    startAngle = startAngle,
                                    sweepAngle = sweepAngle,
                                    useCenter = false,
                                    topLeft = Offset(center.x - radius, center.y - radius),
                                    size = Size(radius * 2, radius * 2),
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                                startAngle += sweepAngle
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Total",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$currencySymbol${String.format(Locale.US, "%.0f", totalDebit)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    // Top Categories List
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categorySpends.take(4).forEach { item ->
                            val color = TopicIconHelper.parseColor(item.topicColor)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = item.topicName,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Text(
                                    text = "${(item.percentage * 100).toInt()}% ($currencySymbol${String.format(Locale.US, "%.0f", item.totalAmount)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Progress Bar Breakdown
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    categorySpends.forEach { item ->
                        val color = TopicIconHelper.parseColor(item.topicColor)
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = item.topicName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$currencySymbol${String.format(Locale.US, "%.2f", item.totalAmount)}  •  ${item.transactionCount} debits",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction = item.percentage * animationProgress.value)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(color)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
