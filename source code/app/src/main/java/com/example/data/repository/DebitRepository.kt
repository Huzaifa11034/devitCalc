package com.example.data.repository

import com.example.data.dao.DebitDao
import com.example.data.model.DebitExpense
import com.example.data.model.Topic
import kotlinx.coroutines.flow.Flow

class DebitRepository(private val dao: DebitDao) {

    val allExpenses: Flow<List<DebitExpense>> = dao.getAllExpenses()
    val allTopics: Flow<List<Topic>> = dao.getAllTopics()

    fun getExpensesForDate(date: String): Flow<List<DebitExpense>> =
        dao.getExpensesForDate(date)

    fun getExpensesForMonth(monthYear: String): Flow<List<DebitExpense>> =
        dao.getExpensesForMonth(monthYear)

    fun getTotalDebitForDate(date: String): Flow<Double?> =
        dao.getTotalDebitForDate(date)

    fun getTotalDebitForMonth(monthYear: String): Flow<Double?> =
        dao.getTotalDebitForMonth(monthYear)

    suspend fun insertExpense(expense: DebitExpense): Long =
        dao.insertExpense(expense)

    suspend fun deleteExpense(expense: DebitExpense) =
        dao.deleteExpense(expense)

    suspend fun deleteExpenseById(id: Long) =
        dao.deleteExpenseById(id)

    suspend fun clearAllExpenses() =
        dao.clearAllExpenses()

    suspend fun insertTopic(topic: Topic): Long =
        dao.insertTopic(topic)

    suspend fun deleteTopic(topic: Topic) =
        dao.deleteTopic(topic)

    suspend fun deleteTopicById(id: Long) =
        dao.deleteTopicById(id)

    suspend fun ensureDefaultTopics() {
        if (dao.getTopicCount() == 0) {
            com.example.data.db.DebitDatabase.populateDefaultTopics(dao)
        }
    }
}
