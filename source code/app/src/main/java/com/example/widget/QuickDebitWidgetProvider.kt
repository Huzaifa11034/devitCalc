package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews
import android.widget.Toast
import com.example.R
import com.example.data.db.DebitDatabase
import com.example.data.model.DebitExpense
import com.example.data.model.Topic
import com.example.ui.components.TopicIconHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class QuickDebitWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val scope = CoroutineScope(Dispatchers.IO)
        scope.launch {
            val topicsList = getTopics(context, scope)
            for (appWidgetId in appWidgetIds) {
                updateAppWidget(context, appWidgetManager, appWidgetId, topicsList)
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        val action = intent.action ?: return
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val scope = CoroutineScope(Dispatchers.IO)

        when (action) {
            ACTION_PREV_TOPIC -> {
                scope.launch {
                    val topics = getTopics(context, scope)
                    if (topics.isNotEmpty()) {
                        val currentIdx = getTopicIndex(prefs, appWidgetId, topics.size)
                        val newIdx = if (currentIdx - 1 < 0) topics.size - 1 else currentIdx - 1
                        prefs.edit().putInt(KEY_TOPIC_IDX_PREFIX + appWidgetId, newIdx).apply()
                        val appWidgetManager = AppWidgetManager.getInstance(context)
                        updateAppWidget(context, appWidgetManager, appWidgetId, topics)
                    }
                }
            }

            ACTION_NEXT_TOPIC -> {
                scope.launch {
                    val topics = getTopics(context, scope)
                    if (topics.isNotEmpty()) {
                        val currentIdx = getTopicIndex(prefs, appWidgetId, topics.size)
                        val newIdx = (currentIdx + 1) % topics.size
                        prefs.edit().putInt(KEY_TOPIC_IDX_PREFIX + appWidgetId, newIdx).apply()
                        val appWidgetManager = AppWidgetManager.getInstance(context)
                        updateAppWidget(context, appWidgetManager, appWidgetId, topics)
                    }
                }
            }

            ACTION_ADD_AMOUNT -> {
                val delta = intent.getDoubleExtra(EXTRA_AMOUNT_DELTA, 0.0)
                if (delta > 0.0) {
                    val currentAmount = prefs.getFloat(KEY_AMOUNT_PREFIX + appWidgetId, 0f).toDouble()
                    val newAmount = (currentAmount + delta).coerceAtMost(999999.0)
                    prefs.edit().putFloat(KEY_AMOUNT_PREFIX + appWidgetId, newAmount.toFloat()).apply()

                    scope.launch {
                        val topics = getTopics(context, scope)
                        val appWidgetManager = AppWidgetManager.getInstance(context)
                        updateAppWidget(context, appWidgetManager, appWidgetId, topics)
                    }
                }
            }

            ACTION_CLEAR_AMOUNT -> {
                prefs.edit().putFloat(KEY_AMOUNT_PREFIX + appWidgetId, 0f).apply()
                scope.launch {
                    val topics = getTopics(context, scope)
                    val appWidgetManager = AppWidgetManager.getInstance(context)
                    updateAppWidget(context, appWidgetManager, appWidgetId, topics)
                }
            }

            ACTION_SAVE_EXPENSE -> {
                scope.launch {
                    val amount = prefs.getFloat(KEY_AMOUNT_PREFIX + appWidgetId, 0f).toDouble()
                    val topics = getTopics(context, scope)
                    val topicIdx = getTopicIndex(prefs, appWidgetId, topics.size)

                    if (amount <= 0.0) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                context,
                                "Please add an amount (+10, +50, +100, +500) first",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        return@launch
                    }

                    val selectedTopic = if (topics.isNotEmpty() && topicIdx in topics.indices) {
                        topics[topicIdx]
                    } else {
                        Topic(name = "General", iconName = "payments", colorHex = "#0D9488")
                    }

                    // Save expense in background to Room database
                    val db = DebitDatabase.getDatabase(context, scope)
                    val today = LocalDate.now()
                    val dateStr = today.format(DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.getDefault()))
                    val monthYearStr = today.format(DateTimeFormatter.ofPattern("yyyy-MM", Locale.getDefault()))

                    val expense = DebitExpense(
                        topicId = selectedTopic.id,
                        topicName = selectedTopic.name,
                        topicIcon = selectedTopic.iconName,
                        topicColor = selectedTopic.colorHex,
                        amount = amount,
                        note = "Quick 1x1 Debit",
                        timestamp = System.currentTimeMillis(),
                        dateString = dateStr,
                        monthYearString = monthYearStr
                    )

                    db.debitDao().insertExpense(expense)

                    // Reset amount to 0 (refreshes to original form)
                    prefs.edit().putFloat(KEY_AMOUNT_PREFIX + appWidgetId, 0f).apply()

                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            context,
                            "✓ Saved ৳${String.format(Locale.US, "%.0f", amount)} on ${selectedTopic.name}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                    // Refresh widget to original form
                    val appWidgetManager = AppWidgetManager.getInstance(context)
                    updateAppWidget(context, appWidgetManager, appWidgetId, topics)
                }
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        for (id in appWidgetIds) {
            editor.remove(KEY_TOPIC_IDX_PREFIX + id)
            editor.remove(KEY_AMOUNT_PREFIX + id)
        }
        editor.apply()
    }

    companion object {
        const val PREFS_NAME = "quick_debit_widget_prefs"
        const val KEY_TOPIC_IDX_PREFIX = "widget_topic_idx_"
        const val KEY_AMOUNT_PREFIX = "widget_amount_"

        const val ACTION_PREV_TOPIC = "com.example.widget.ACTION_PREV_TOPIC"
        const val ACTION_NEXT_TOPIC = "com.example.widget.ACTION_NEXT_TOPIC"
        const val ACTION_ADD_AMOUNT = "com.example.widget.ACTION_ADD_AMOUNT"
        const val ACTION_CLEAR_AMOUNT = "com.example.widget.ACTION_CLEAR_AMOUNT"
        const val ACTION_SAVE_EXPENSE = "com.example.widget.ACTION_SAVE_EXPENSE"

        const val EXTRA_AMOUNT_DELTA = "extra_amount_delta"
        const val EXTRA_TOPIC_ID = "extra_topic_id"
        const val EXTRA_TOPIC_NAME = "extra_topic_name"
        const val EXTRA_TOPIC_ICON = "extra_topic_icon"
        const val EXTRA_TOPIC_COLOR = "extra_topic_color"

        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, QuickDebitWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
            if (appWidgetIds != null && appWidgetIds.isNotEmpty()) {
                val intent = Intent(context, QuickDebitWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, appWidgetIds)
                }
                context.sendBroadcast(intent)
            }
        }

        private suspend fun getTopics(context: Context, scope: CoroutineScope): List<Topic> {
            val db = DebitDatabase.getDatabase(context, scope)
            val dao = db.debitDao()
            return try {
                var list = dao.getAllTopics().first()
                if (list.isEmpty()) {
                    DebitDatabase.populateDefaultTopics(dao)
                    list = dao.getAllTopics().first()
                }
                list
            } catch (e: Exception) {
                emptyList()
            }
        }

        private fun getTopicIndex(prefs: SharedPreferences, appWidgetId: Int, topicCount: Int): Int {
            if (topicCount <= 0) return 0
            val savedIdx = prefs.getInt(KEY_TOPIC_IDX_PREFIX + appWidgetId, 0)
            return if (savedIdx in 0 until topicCount) savedIdx else 0
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            topics: List<Topic>
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_quick_debit)
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

            // Current Topic state
            val topicIdx = getTopicIndex(prefs, appWidgetId, topics.size)
            val currentTopic = if (topics.isNotEmpty() && topicIdx in topics.indices) {
                topics[topicIdx]
            } else {
                Topic(name = "General", iconName = "payments", colorHex = "#0D9488")
            }

            // Current Value state
            val currentAmount = prefs.getFloat(KEY_AMOUNT_PREFIX + appWidgetId, 0f).toDouble()

            // Update Topic display
            views.setTextViewText(R.id.widget_topic_icon, TopicIconHelper.getEmojiForIcon(currentTopic.iconName))
            views.setTextViewText(R.id.widget_topic_name, currentTopic.name)

            // Update Amount display
            val amountStr = if (currentAmount == 0.0) {
                "0"
            } else if (currentAmount % 1.0 == 0.0) {
                String.format(Locale.US, "%.0f", currentAmount)
            } else {
                String.format(Locale.US, "%.2f", currentAmount)
            }
            views.setTextViewText(R.id.widget_amount_value, amountStr)

            // Background Broadcast Intents (Will NOT take user to the app)

            // 1. Previous Topic
            val prevIntent = Intent(context, QuickDebitWidgetProvider::class.java).apply {
                action = ACTION_PREV_TOPIC
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val prevPendingIntent = PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + 1,
                prevIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_btn_prev_topic, prevPendingIntent)

            // 2. Next Topic / Clicking Topic Pill
            val nextIntent = Intent(context, QuickDebitWidgetProvider::class.java).apply {
                action = ACTION_NEXT_TOPIC
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val nextPendingIntent = PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + 2,
                nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_btn_next_topic, nextPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_topic_selector, nextPendingIntent)

            // 3. Amount Presets (+10, +50, +100, +500)
            fun createAmountPendingIntent(delta: Double, code: Int): PendingIntent {
                val intent = Intent(context, QuickDebitWidgetProvider::class.java).apply {
                    action = ACTION_ADD_AMOUNT
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    putExtra(EXTRA_AMOUNT_DELTA, delta)
                }
                return PendingIntent.getBroadcast(
                    context,
                    appWidgetId * 100 + code,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }

            views.setOnClickPendingIntent(R.id.widget_btn_add_10, createAmountPendingIntent(10.0, 10))
            views.setOnClickPendingIntent(R.id.widget_btn_add_50, createAmountPendingIntent(50.0, 50))
            views.setOnClickPendingIntent(R.id.widget_btn_add_100, createAmountPendingIntent(100.0, 100))
            views.setOnClickPendingIntent(R.id.widget_btn_add_500, createAmountPendingIntent(500.0, 500))

            // 4. Clear Amount (C)
            val clearIntent = Intent(context, QuickDebitWidgetProvider::class.java).apply {
                action = ACTION_CLEAR_AMOUNT
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val clearPendingIntent = PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + 7,
                clearIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_btn_clear, clearPendingIntent)

            // 5. Save Expense (✓) - Saves to Database in background and resets to original form
            val saveIntent = Intent(context, QuickDebitWidgetProvider::class.java).apply {
                action = ACTION_SAVE_EXPENSE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val savePendingIntent = PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + 8,
                saveIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_btn_save, savePendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
