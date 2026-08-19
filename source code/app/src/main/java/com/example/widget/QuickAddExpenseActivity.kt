package com.example.widget

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.DebitDatabase
import com.example.data.model.DebitExpense
import com.example.data.model.Topic
import com.example.ui.components.TopicIconHelper
import com.example.ui.theme.DebitCalcTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class QuickAddExpenseActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val initialTopicId = intent.getLongExtra(QuickDebitWidgetProvider.EXTRA_TOPIC_ID, -1L)
        val initialTopicName = intent.getStringExtra(QuickDebitWidgetProvider.EXTRA_TOPIC_NAME)

        setContent {
            DebitCalcTheme {
                QuickAddWidgetDialog(
                    initialTopicId = if (initialTopicId > 0) initialTopicId else null,
                    initialTopicName = initialTopicName,
                    onDismiss = { finish() },
                    onExpenseLogged = { topicName, amount ->
                        Toast.makeText(
                            this,
                            "✓ Logged ৳${String.format(Locale.US, "%.2f", amount)} on $topicName",
                            Toast.LENGTH_SHORT
                        ).show()
                        QuickDebitWidgetProvider.updateAllWidgets(this)
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
fun QuickAddWidgetDialog(
    initialTopicId: Long?,
    initialTopicName: String?,
    onDismiss: () -> Unit,
    onExpenseLogged: (topicName: String, amount: Double) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    var topics by remember { mutableStateOf<List<Topic>>(emptyList()) }
    var selectedTopic by remember { mutableStateOf<Topic?>(null) }
    var amountInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.getDefault()) }
    val monthFormatter = remember { DateTimeFormatter.ofPattern("yyyy-MM", Locale.getDefault()) }

    // Load topics from database
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val db = DebitDatabase.getDatabase(context, coroutineScope)
            val dao = db.debitDao()
            var list = dao.getAllTopics().first()
            if (list.isEmpty()) {
                DebitDatabase.populateDefaultTopics(dao)
                list = dao.getAllTopics().first()
            }
            topics = list

            val initialSelected = if (initialTopicId != null) {
                list.firstOrNull { it.id == initialTopicId }
            } else if (initialTopicName != null) {
                list.firstOrNull { it.name.equals(initialTopicName, ignoreCase = true) }
            } else {
                list.firstOrNull()
            }
            selectedTopic = initialSelected ?: list.firstOrNull()
        }
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    val activeTopicColor = selectedTopic?.let { TopicIconHelper.parseColor(it.colorHex) }
        ?: MaterialTheme.colorScheme.primary

    // Backdrop overlay
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable { onDismiss() }
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        // Square Frame Card for Widget Quick Input
        Card(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .testTag("widget_quick_add_card"),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
            border = BorderStroke(
                width = 1.5.dp,
                color = activeTopicColor.copy(alpha = 0.4f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = activeTopicColor.copy(alpha = 0.15f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = selectedTopic?.let { TopicIconHelper.getIcon(it.iconName) }
                                        ?: Icons.Filled.Payments,
                                    contentDescription = "Topic Icon",
                                    tint = activeTopicColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Widget Quick Debit",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Expenditure on Topic",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp).testTag("widget_quick_add_close")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Topic Selector Chips (Horizontal Scrollable)
                Text(
                    text = "SELECT TOPIC",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    topics.forEach { topic ->
                        val isSelected = selectedTopic?.id == topic.id
                        val color = TopicIconHelper.parseColor(topic.colorHex)
                        val icon = TopicIconHelper.getIcon(topic.iconName)

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) color.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) color else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedTopic = topic
                                }
                                .testTag("widget_topic_chip_${topic.name.replace(" ", "_")}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = topic.name,
                                    tint = if (isSelected) color else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = topic.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Amount Input
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            amountInput = input
                            errorMessage = null
                        }
                    },
                    label = { Text("Expenditure Amount (৳)") },
                    placeholder = { Text("0.00") },
                    leadingIcon = {
                        Text(
                            text = "৳",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = activeTopicColor,
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp)
                        )
                    },
                    isError = errorMessage != null,
                    supportingText = {
                        if (errorMessage != null) {
                            Text(
                                text = errorMessage ?: "",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            submitExpense(
                                amountInput = amountInput,
                                selectedTopic = selectedTopic,
                                noteInput = noteInput,
                                dateFormatter = dateFormatter,
                                monthFormatter = monthFormatter,
                                context = context,
                                coroutineScope = coroutineScope,
                                onError = { errorMessage = it },
                                onSuccess = onExpenseLogged
                            )
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = activeTopicColor,
                        focusedLabelColor = activeTopicColor,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("widget_quick_amount_input")
                )

                // Quick Amount Presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(50.0, 100.0, 200.0, 500.0).forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    val currentVal = amountInput.toDoubleOrNull() ?: 0.0
                                    val newVal = currentVal + preset
                                    amountInput = String.format(Locale.US, "%.0f", newVal)
                                    errorMessage = null
                                }
                        ) {
                            Text(
                                text = "+৳${preset.toInt()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Optional Note Input
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("Note (Optional)") },
                    placeholder = { Text("e.g. Lunch, Taxi, Coffee") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = activeTopicColor,
                        focusedLabelColor = activeTopicColor,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("widget_quick_note_input")
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Submit Button
                Button(
                    onClick = {
                        if (!isSubmitting) {
                            isSubmitting = true
                            submitExpense(
                                amountInput = amountInput,
                                selectedTopic = selectedTopic,
                                noteInput = noteInput,
                                dateFormatter = dateFormatter,
                                monthFormatter = monthFormatter,
                                context = context,
                                coroutineScope = coroutineScope,
                                onError = {
                                    errorMessage = it
                                    isSubmitting = false
                                },
                                onSuccess = onExpenseLogged
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = activeTopicColor
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("widget_quick_add_submit")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Save Expense",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Record Expenditure",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

private fun submitExpense(
    amountInput: String,
    selectedTopic: Topic?,
    noteInput: String,
    dateFormatter: DateTimeFormatter,
    monthFormatter: DateTimeFormatter,
    context: android.content.Context,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    onError: (String) -> Unit,
    onSuccess: (topicName: String, amount: Double) -> Unit
) {
    val amount = amountInput.toDoubleOrNull()
    if (amount == null || amount <= 0.0) {
        onError("Please enter a valid amount")
        return
    }

    if (selectedTopic == null) {
        onError("Please select a topic")
        return
    }

    val today = LocalDate.now()
    val dateStr = today.format(dateFormatter)
    val monthYearStr = today.format(monthFormatter)

    val expense = DebitExpense(
        topicId = selectedTopic.id,
        topicName = selectedTopic.name,
        topicIcon = selectedTopic.iconName,
        topicColor = selectedTopic.colorHex,
        amount = amount,
        note = noteInput.trim(),
        timestamp = System.currentTimeMillis(),
        dateString = dateStr,
        monthYearString = monthYearStr
    )

    coroutineScope.launch(Dispatchers.IO) {
        val db = DebitDatabase.getDatabase(context, this)
        db.debitDao().insertExpense(expense)
        withContext(Dispatchers.Main) {
            onSuccess(selectedTopic.name, amount)
        }
    }
}
