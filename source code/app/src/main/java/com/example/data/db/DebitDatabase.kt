package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.DebitDao
import com.example.data.model.DebitExpense
import com.example.data.model.Topic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [DebitExpense::class, Topic::class],
    version = 1,
    exportSchema = false
)
abstract class DebitDatabase : RoomDatabase() {

    abstract fun debitDao(): DebitDao

    companion object {
        @Volatile
        private var INSTANCE: DebitDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): DebitDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    DebitDatabase::class.java,
                    "debit_calc_database"
                )
                    .addCallback(DebitDatabaseCallback(scope))
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DebitDatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        populateDefaultTopics(database.debitDao())
                    }
                }
            }
        }

        suspend fun populateDefaultTopics(dao: DebitDao) {
            val defaultTopics = listOf(
                Topic(name = "Food & Dining", iconName = "restaurant", colorHex = "#FF5722", isDefault = true),
                Topic(name = "Transportation", iconName = "commute", colorHex = "#2196F3", isDefault = true),
                Topic(name = "Groceries", iconName = "shopping_cart", colorHex = "#4CAF50", isDefault = true),
                Topic(name = "Shopping", iconName = "shopping_bag", colorHex = "#E91E63", isDefault = true),
                Topic(name = "Bills & Utilities", iconName = "receipt", colorHex = "#FF9800", isDefault = true),
                Topic(name = "Entertainment", iconName = "movie", colorHex = "#9C27B0", isDefault = true),
                Topic(name = "Health & Fitness", iconName = "fitness_center", colorHex = "#00BCD4", isDefault = true),
                Topic(name = "Education", iconName = "school", colorHex = "#3F51B5", isDefault = true),
                Topic(name = "Personal Care", iconName = "spa", colorHex = "#009688", isDefault = true),
                Topic(name = "Miscellaneous", iconName = "category", colorHex = "#795548", isDefault = true)
            )
            dao.insertTopics(defaultTopics)
        }
    }
}
