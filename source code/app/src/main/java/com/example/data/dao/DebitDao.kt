package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.DebitExpense
import com.example.data.model.Topic
import kotlinx.coroutines.flow.Flow

@Dao
interface DebitDao {

    // --- Debit Expenses ---
    @Query("SELECT * FROM debit_expenses ORDER BY timestamp DESC")
    fun getAllExpenses(): Flow<List<DebitExpense>>

    @Query("SELECT * FROM debit_expenses WHERE dateString = :date ORDER BY timestamp DESC")
    fun getExpensesForDate(date: String): Flow<List<DebitExpense>>

    @Query("SELECT * FROM debit_expenses WHERE monthYearString = :monthYear ORDER BY timestamp DESC")
    fun getExpensesForMonth(monthYear: String): Flow<List<DebitExpense>>

    @Query("SELECT SUM(amount) FROM debit_expenses WHERE dateString = :date")
    fun getTotalDebitForDate(date: String): Flow<Double?>

    @Query("SELECT SUM(amount) FROM debit_expenses WHERE monthYearString = :monthYear")
    fun getTotalDebitForMonth(monthYear: String): Flow<Double?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: DebitExpense): Long

    @Delete
    suspend fun deleteExpense(expense: DebitExpense)

    @Query("DELETE FROM debit_expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: Long)

    @Query("DELETE FROM debit_expenses")
    suspend fun clearAllExpenses()

    // --- Topics ---
    @Query("SELECT * FROM topics ORDER BY id ASC")
    fun getAllTopics(): Flow<List<Topic>>

    @Query("SELECT * FROM topics WHERE id = :id LIMIT 1")
    suspend fun getTopicById(id: Long): Topic?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopic(topic: Topic): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopics(topics: List<Topic>)

    @Update
    suspend fun updateTopic(topic: Topic)

    @Delete
    suspend fun deleteTopic(topic: Topic)

    @Query("DELETE FROM topics WHERE id = :id")
    suspend fun deleteTopicById(id: Long)

    @Query("SELECT COUNT(*) FROM topics")
    suspend fun getTopicCount(): Int
}
