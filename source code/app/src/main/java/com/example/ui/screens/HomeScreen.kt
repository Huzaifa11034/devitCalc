package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.DebitExpense
import com.example.data.model.Topic
import com.example.ui.components.TopicIconHelper
import com.example.ui.viewmodel.DebitViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

@Composable
fun HomeScreen(
    viewModel: DebitViewModel,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val topics by viewModel.allTopics.collectAsStateWithLifecycle()
    val allExpenses by viewModel.allExpenses.collectAsStateWithLifecycle()
    val selectedTopic by viewModel.selectedTopic.collectAsStateWithLifecycle()
    val todayDebitTotal by viewModel.todayDebitTotal.collectAsStateWithLifecycle()
    val currentMonthDebitTotal by viewModel.currentMonthDebitTotal.collectAsStateWithLifecycle()
    val currencySymbol by viewModel.currencySymbol.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedLogDate.collectAsStateWithLifecycle()

    var amountInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var amountError by remember { mutableStateOf<String?>(null) }
    var expenseToDelete by remember { mutableStateOf<DebitExpense?>(null) }
    var isTopicPickerExpanded by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val currentYearMonth = remember { YearMonth.now() }

    // DatePicker Dialog
    val showDatePicker = {
        val calendar = Calendar.getInstance()
        calendar.set(selectedDate.year, selectedDate.monthValue - 1, selectedDate.dayOfMonth)
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                viewModel.setSelectedLogDate(LocalDate.of(year, month + 1, dayOfMonth))
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    // Delete Confirmation Dialog
    if (expenseToDelete != null) {
        AlertDialog(
            onDismissRequest = { expenseToDelete = null },
            title = { Text("Delete Expense?") },
            text = {
                Text(
                    "Are you sure you want to remove this debit of $currencySymbol${
                        String.format(Locale.US, "%.2f", expenseToDelete?.amount ?: 0.0)
                    } for '${expenseToDelete?.topicName}'?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        expenseToDelete?.let { viewModel.deleteDebit(it) }
                        expenseToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { expenseToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen_content"),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App Immersive Header with Gradient
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Debit Calc",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = today.format(viewModel.displayDateFormatter),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Currency badge
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = currencySymbol,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // TWO IMMERSIVE SUMMARY BOXES (Daily Total & Month Total)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // BOX 1: Daily Total Debit (Soft Lilac / Purple Card)
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("today_debit_box"),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = com.example.ui.theme.SoftLilacContainer
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.theme.SoftLilacBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "DAILY TOTAL",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 1.2.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = com.example.ui.theme.SoftLilacText.copy(alpha = 0.75f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "$currencySymbol${String.format(Locale.US, "%.2f", todayDebitTotal)}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = com.example.ui.theme.SoftLilacText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = com.example.ui.theme.SoftLilacBorder.copy(alpha = 0.35f)
                        ) {
                            Text(
                                text = today.format(DateTimeFormatter.ofPattern("MMM dd, yyyy")),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = com.example.ui.theme.SoftLilacText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // BOX 2: Month Total Debit (Soft Sky Blue Card)
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("month_debit_box"),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = com.example.ui.theme.SoftSkyContainer
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.theme.SoftSkyBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "MONTH TOTAL",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 1.2.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = com.example.ui.theme.SoftSkyText.copy(alpha = 0.75f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "$currencySymbol${String.format(Locale.US, "%.2f", currentMonthDebitTotal)}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = com.example.ui.theme.SoftSkyText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = com.example.ui.theme.SoftSkyBorder.copy(alpha = 0.35f)
                        ) {
                            Text(
                                text = "Running ${currentYearMonth.format(DateTimeFormatter.ofPattern("MMM"))}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = com.example.ui.theme.SoftSkyText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // MAIN IMMERSIVE EXPENDITURE ASSIGNMENT CARD
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("add_expenditure_card"),
                shape = RoundedCornerShape(32.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    // CATEGORY SELECTION BUTTON DIVISION (ABOVE AMOUNT INPUT BAR)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Category / Topic",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        TextButton(
                            onClick = onNavigateToSettings,
                            modifier = Modifier.testTag("add_more_topics_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Manage", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (topics.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No categories available. Tap Manage to add one!",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(16.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        val selectedTopicColor = selectedTopic?.let { TopicIconHelper.parseColor(it.colorHex) }
                            ?: MaterialTheme.colorScheme.primary
                        val selectedTopicIcon = selectedTopic?.let { TopicIconHelper.getIcon(it.iconName) }
                            ?: Icons.Filled.Category
                        val chevronRotation by animateFloatAsState(
                            targetValue = if (isTopicPickerExpanded) 180f else 0f,
                            label = "chevron_rotation"
                        )

                        // Interactive Topic Selector Button Division
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (selectedTopic != null) {
                                selectedTopicColor.copy(alpha = 0.10f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = BorderStroke(
                                width = if (isTopicPickerExpanded) 2.dp else 1.dp,
                                color = if (isTopicPickerExpanded) selectedTopicColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    isTopicPickerExpanded = !isTopicPickerExpanded
                                }
                                .testTag("topic_selector_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    // Topic Icon Badge
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (selectedTopic != null) selectedTopicColor else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = selectedTopicIcon,
                                            contentDescription = selectedTopic?.name ?: "Topic",
                                            tint = if (selectedTopic != null) Color.White else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column {
                                        Text(
                                            text = selectedTopic?.name ?: "Select Category",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (isTopicPickerExpanded) "Scroll wheel to middle or tap" else if (selectedTopic != null) "Tap to change category" else "Tap to open rounded wheel selector",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selectedTopic != null) selectedTopicColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                        )
                                    }
                                }

                                // Interactive Expand Chevron Indicator
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = if (isTopicPickerExpanded) "Close category selector" else "Open category selector",
                                        tint = if (isTopicPickerExpanded) selectedTopicColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .rotate(chevronRotation)
                                    )
                                }
                            }
                        }

                        // INTEGRATED ROUNDED CURVED VERTICAL WHEEL SELECTOR (POP-UP INLINE IN HOME)
                        AnimatedVisibility(
                            visible = isTopicPickerExpanded,
                            enter = expandVertically(animationSpec = tween(260)) + fadeIn(animationSpec = tween(260)),
                            exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(animationSpec = tween(200))
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(10.dp))
                                CurvedWheelTopicPicker(
                                    topics = topics,
                                    selectedTopic = selectedTopic,
                                    onTopicSelected = { topic ->
                                        viewModel.selectTopic(topic)
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // CENTERED IMMERSIVE AMOUNT DISPLAY & QUICK KEYPAD
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Enter Amount",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = currencySymbol,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.Light,
                                    fontSize = 32.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.padding(bottom = 6.dp, end = 4.dp)
                            )
                            Text(
                                text = if (amountInput.isBlank()) "0.00" else amountInput,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-1).sp
                                ),
                                color = if (amountInput.isBlank()) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f) else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (amountError != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = amountError!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Numeric Keypad Grid (1-9, ., 0, Del)
                        val keypadButtons = listOf(
                            listOf("1", "2", "3"),
                            listOf("4", "5", "6"),
                            listOf("7", "8", "9"),
                            listOf(".", "0", "⌫")
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            keypadButtons.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { key ->
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (key == "⌫") MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable {
                                                    when (key) {
                                                        "⌫" -> {
                                                            if (amountInput.isNotEmpty()) {
                                                                amountInput = amountInput.dropLast(1)
                                                            }
                                                        }
                                                        "." -> {
                                                            if (!amountInput.contains(".")) {
                                                                amountInput = if (amountInput.isEmpty()) "0." else "$amountInput."
                                                            }
                                                        }
                                                        else -> {
                                                            // Limit decimal places to 2
                                                            val dotIndex = amountInput.indexOf('.')
                                                            if (dotIndex == -1 || amountInput.length - dotIndex <= 2) {
                                                                if (amountInput == "0") {
                                                                    amountInput = key
                                                                } else if (amountInput.length < 9) {
                                                                    amountInput += key
                                                                }
                                                            }
                                                        }
                                                    }
                                                    amountError = null
                                                }
                                                .testTag("keypad_key_$key")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.fillMaxSize()
                                            ) {
                                                Text(
                                                    text = key,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Optional Note & Date row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = noteInput,
                            onValueChange = { noteInput = it },
                            label = { Text("Note (Optional)") },
                            placeholder = { Text("e.g. Lunch, Taxi, Coffee") },
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("expenditure_note_input")
                        )

                        OutlinedButton(
                            onClick = showDatePicker,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .height(56.dp)
                                .testTag("select_date_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = "Date",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (selectedDate == today) "Today" else selectedDate.format(DateTimeFormatter.ofPattern("d MMM")),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // IMMERSIVE FULL-WIDTH SUBMIT BUTTON
                    Button(
                        onClick = {
                            val parsedAmount = amountInput.toDoubleOrNull()
                            val topic = selectedTopic

                            if (topic == null) {
                                amountError = "Please select a category above first!"
                                return@Button
                            }
                            if (parsedAmount == null || parsedAmount <= 0.0) {
                                amountError = "Please enter an amount greater than 0"
                                return@Button
                            }

                            viewModel.logDebit(
                                amount = parsedAmount,
                                topic = topic,
                                note = noteInput,
                                date = selectedDate
                            )

                            // Clear inputs
                            amountInput = ""
                            noteInput = ""
                            amountError = null
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("log_debit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Payments,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (selectedTopic != null) "Add ${selectedTopic?.name} Expenditure" else "Add Expenditure",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }

        // RECENT EXPENDITURES LIST
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Expenditures",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${allExpenses.size} recorded",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (allExpenses.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No expenditures logged yet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Select a category above, dial in an amount, and tap 'Add Expenditure' to record it!",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        } else {
            items(allExpenses.take(15), key = { it.id }) { expense ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    ExpenseItemCard(
                        expense = expense,
                        currencySymbol = currencySymbol,
                        onDelete = { expenseToDelete = expense }
                    )
                }
            }
        }
    }
}

@Composable
fun ExpenseItemCard(
    expense: DebitExpense,
    currencySymbol: String,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val topicColor = TopicIconHelper.parseColor(expense.topicColor)
    val icon = TopicIconHelper.getIcon(expense.topicIcon)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("expense_item_${expense.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Topic Icon + Info
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(topicColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = expense.topicName,
                        tint = topicColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = expense.topicName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (expense.note.isNotBlank()) {
                        Text(
                            text = expense.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = expense.dateString,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }

            // Right: Amount + Delete Button
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "-$currencySymbol${String.format(Locale.US, "%.2f", expense.amount)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFEF4444)
                )

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete Debit",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CurvedWheelTopicPicker(
    topics: List<Topic>,
    selectedTopic: Topic?,
    onTopicSelected: (Topic) -> Unit,
    modifier: Modifier = Modifier
) {
    if (topics.isEmpty()) return

    val itemHeightDp = 46.dp
    val pickerHeightDp = 184.dp
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()

    val initialIndex = remember(topics) {
        val idx = topics.indexOfFirst { it.id == selectedTopic?.id }
        if (idx >= 0) idx else 0
    }

    val lazyListState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialIndex
    )
    val snapFlingBehavior = rememberSnapFlingBehavior(lazyListState = lazyListState)

    // Calculate center-most item index
    val closestIndex by remember {
        derivedStateOf {
            val layoutInfo = lazyListState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) return@derivedStateOf -1

            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
            visibleItems.minByOrNull { item ->
                val itemCenter = item.offset + item.size / 2f
                abs(itemCenter - viewportCenter)
            }?.index ?: -1
        }
    }

    // Auto-select when scrolling stops or reaches middle
    LaunchedEffect(closestIndex, lazyListState.isScrollInProgress) {
        if (!lazyListState.isScrollInProgress && closestIndex in topics.indices) {
            val currentCenterTopic = topics[closestIndex]
            if (selectedTopic?.id != currentCenterTopic.id) {
                onTopicSelected(currentCenterTopic)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(pickerHeightDp)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                RoundedCornerShape(22.dp)
            )
            .testTag("topic_wheel_picker"),
        contentAlignment = Alignment.Center
    ) {
        // Center selector lens highlighting the active middle row
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .height(itemHeightDp + 6.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        ) {}

        val verticalPadding = (pickerHeightDp - itemHeightDp) / 2

        LazyColumn(
            state = lazyListState,
            flingBehavior = snapFlingBehavior,
            contentPadding = PaddingValues(vertical = verticalPadding),
            modifier = Modifier
                .fillMaxSize()
                .testTag("topic_selection_list"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            itemsIndexed(topics, key = { _, topic -> topic.id }) { index, topic ->
                val isCentered = closestIndex == index
                val topicColor = TopicIconHelper.parseColor(topic.colorHex)
                val icon = TopicIconHelper.getIcon(topic.iconName)

                // Layout info calculation for 3D barrel cylindrical curve
                val normalizedDistance by remember {
                    derivedStateOf {
                        val layoutInfo = lazyListState.layoutInfo
                        val visibleItem = layoutInfo.visibleItemsInfo.find { it.index == index }
                        if (visibleItem != null) {
                            val itemCenter = visibleItem.offset + visibleItem.size / 2f
                            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
                            val halfHeight = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset) / 2f
                            if (halfHeight > 0f) (itemCenter - viewportCenter) / halfHeight else 0f
                        } else {
                            0f
                        }
                    }
                }

                val clampedDist = normalizedDistance.coerceIn(-1.5f, 1.5f)
                val absDist = abs(clampedDist)
                val rotationAngle = -clampedDist * 34f
                val scale = (1f - absDist * 0.14f).coerceIn(0.78f, 1.05f)
                val alpha = (1f - absDist * 0.55f).coerceIn(0.25f, 1f)

                Row(
                    modifier = Modifier
                        .fillMaxWidth(0.90f)
                        .height(itemHeightDp)
                        .graphicsLayer {
                            this.rotationX = rotationAngle
                            this.scaleX = scale
                            this.scaleY = scale
                            this.alpha = alpha
                            this.cameraDistance = 16f * density.density
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            coroutineScope.launch {
                                lazyListState.animateScrollToItem(index)
                            }
                            onTopicSelected(topic)
                        }
                        .padding(horizontal = 12.dp)
                        .testTag("topic_chip_${topic.name.replace(" ", "_")}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        // Thematic Icon
                        Box(
                            modifier = Modifier
                                .size(if (isCentered) 32.dp else 26.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isCentered) topicColor else topicColor.copy(alpha = 0.2f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = topic.name,
                                tint = if (isCentered) Color.White else topicColor,
                                modifier = Modifier.size(if (isCentered) 18.dp else 15.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Category Name - Bold & Highlighted when centered
                        Text(
                            text = topic.name,
                            style = if (isCentered) {
                                MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp
                                )
                            } else {
                                MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 14.sp
                                )
                            },
                            color = if (isCentered) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isCentered) {
                        Surface(
                            shape = CircleShape,
                            color = topicColor,
                            modifier = Modifier.size(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top & Bottom Fading Gradients for rounded drum perspective
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.0f)
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.0f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
        )
    }
}

