package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.DebitDatabase
import com.example.data.model.DebitExpense
import com.example.data.model.Topic
import com.example.data.repository.DebitRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

class DebitViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: DebitRepository

    val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.getDefault())
    val monthFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM", Locale.getDefault())
    val displayMonthFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    val displayDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault())

    val todayDateString: String get() = LocalDate.now().format(dateFormatter)
    val currentMonthString: String get() = LocalDate.now().format(monthFormatter)

    // Current Selected Topic on Home Screen
    private val _selectedTopic = MutableStateFlow<Topic?>(null)
    val selectedTopic: StateFlow<Topic?> = _selectedTopic.asStateFlow()

    // Current Selected Date for logging debit
    private val _selectedLogDate = MutableStateFlow(LocalDate.now())
    val selectedLogDate: StateFlow<LocalDate> = _selectedLogDate.asStateFlow()

    // Selected Month in Overview
    private val _overviewMonth = MutableStateFlow(YearMonth.now())
    val overviewMonth: StateFlow<YearMonth> = _overviewMonth.asStateFlow()

    // App Preferences
    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _currencySymbol = MutableStateFlow("৳")
    val currencySymbol: StateFlow<String> = _currencySymbol.asStateFlow()

    // UI Message / Snackbar trigger
    private val _userFeedbackMessage = MutableStateFlow<String?>(null)
    val userFeedbackMessage: StateFlow<String?> = _userFeedbackMessage.asStateFlow()

    init {
        val db = DebitDatabase.getDatabase(application, viewModelScope)
        repository = DebitRepository(db.debitDao())
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureDefaultTopics()
        }
    }

    val allTopics: StateFlow<List<Topic>> = repository.allTopics
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allExpenses: StateFlow<List<DebitExpense>> = repository.allExpenses
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Today's total debit flow
    val todayDebitTotal: StateFlow<Double> = repository.getTotalDebitForDate(todayDateString)
        .map { it ?: 0.0 }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0.0
        )

    // Current Month's total debit flow
    val currentMonthDebitTotal: StateFlow<Double> = repository.getTotalDebitForMonth(currentMonthString)
        .map { it ?: 0.0 }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0.0
        )

    // Overview expenses dynamically filtered by overview month
    @OptIn(ExperimentalCoroutinesApi::class)
    val overviewExpenses: StateFlow<List<DebitExpense>> = _overviewMonth
        .flatMapLatest { ym ->
            val ymStr = ym.format(monthFormatter)
            repository.getExpensesForMonth(ymStr)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val overviewMonthTotal: StateFlow<Double> = _overviewMonth
        .flatMapLatest { ym ->
            val ymStr = ym.format(monthFormatter)
            repository.getTotalDebitForMonth(ymStr)
        }
        .map { it ?: 0.0 }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0.0
        )

    fun selectTopic(topic: Topic?) {
        _selectedTopic.value = topic
    }

    fun setSelectedLogDate(date: LocalDate) {
        _selectedLogDate.value = date
    }

    fun logDebit(
        amount: Double,
        topic: Topic,
        note: String = "",
        date: LocalDate = _selectedLogDate.value
    ) {
        if (amount <= 0.0) return

        val dateStr = date.format(dateFormatter)
        val monthYearStr = date.format(monthFormatter)

        val expense = DebitExpense(
            topicId = topic.id,
            topicName = topic.name,
            topicIcon = topic.iconName,
            topicColor = topic.colorHex,
            amount = amount,
            note = note.trim(),
            timestamp = System.currentTimeMillis(),
            dateString = dateStr,
            monthYearString = monthYearStr
        )

        viewModelScope.launch(Dispatchers.IO) {
            repository.insertExpense(expense)
            _userFeedbackMessage.value = "Debited ${_currencySymbol.value}${String.format(Locale.US, "%.2f", amount)} for ${topic.name}"
            com.example.widget.QuickDebitWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    fun deleteDebit(expense: DebitExpense) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteExpense(expense)
            _userFeedbackMessage.value = "Debit record deleted"
            com.example.widget.QuickDebitWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    fun addTopic(name: String, iconName: String, colorHex: String) {
        if (name.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val topic = Topic(
                name = name.trim(),
                iconName = iconName,
                colorHex = colorHex,
                isDefault = false
            )
            val id = repository.insertTopic(topic)
            _userFeedbackMessage.value = "Topic '${name.trim()}' added"
            com.example.widget.QuickDebitWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    fun deleteTopic(topic: Topic) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteTopic(topic)
            if (_selectedTopic.value?.id == topic.id) {
                _selectedTopic.value = null
            }
            _userFeedbackMessage.value = "Topic '${topic.name}' removed"
            com.example.widget.QuickDebitWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    fun setOverviewMonth(yearMonth: YearMonth) {
        _overviewMonth.value = yearMonth
    }

    fun previousOverviewMonth() {
        _overviewMonth.value = _overviewMonth.value.minusMonths(1)
    }

    fun nextOverviewMonth() {
        _overviewMonth.value = _overviewMonth.value.plusMonths(1)
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
    }

    fun setCurrencySymbol(symbol: String) {
        _currencySymbol.value = symbol
    }

    fun clearFeedbackMessage() {
        _userFeedbackMessage.value = null
    }

    fun clearAllData() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAllExpenses()
            _userFeedbackMessage.value = "All debit records cleared"
            com.example.widget.QuickDebitWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    fun seedSampleExpenses() {
        viewModelScope.launch(Dispatchers.IO) {
            val currentTopics = allTopics.value
            if (currentTopics.isEmpty()) return@launch

            val now = LocalDate.now()
            val sampleData = listOf(
                Pair("Food & Dining", 24.50),
                Pair("Groceries", 65.20),
                Pair("Transportation", 14.00),
                Pair("Bills & Utilities", 89.00),
                Pair("Shopping", 42.99),
                Pair("Entertainment", 18.50),
                Pair("Health & Fitness", 35.00),
                Pair("Personal Care", 22.00)
            )

            sampleData.forEachIndexed { index, (topicName, amt) ->
                val matchedTopic = currentTopics.firstOrNull { it.name.contains(topicName, ignoreCase = true) }
                    ?: currentTopics.first()
                val dayOffset = (index % 5).toLong()
                val entryDate = now.minusDays(dayOffset)
                repository.insertExpense(
                    DebitExpense(
                        topicId = matchedTopic.id,
                        topicName = matchedTopic.name,
                        topicIcon = matchedTopic.iconName,
                        topicColor = matchedTopic.colorHex,
                        amount = amt,
                        note = "Sample spend #$index",
                        timestamp = System.currentTimeMillis() - (dayOffset * 86400000L),
                        dateString = entryDate.format(dateFormatter),
                        monthYearString = entryDate.format(monthFormatter)
                    )
                )
            }
            _userFeedbackMessage.value = "Sample expenditure records added!"
            com.example.widget.QuickDebitWidgetProvider.updateAllWidgets(getApplication())
        }
    }
}
