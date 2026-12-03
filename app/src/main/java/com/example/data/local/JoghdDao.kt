package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface JoghdDao {
    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun findUserByUsername(username: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun findUserById(userId: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun observeUser(userId: String): Flow<UserEntity?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("SELECT * FROM categories WHERE userId = :userId ORDER BY createdAt ASC")
    fun observeCategories(userId: String): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE userId = :userId")
    suspend fun getCategories(userId: String): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :categoryId AND userId = :userId LIMIT 1")
    suspend fun getCategoryById(categoryId: String, userId: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :categoryId AND userId = :userId")
    suspend fun deleteCategory(categoryId: String, userId: String)

    @Query("DELETE FROM categories WHERE userId = :userId")
    suspend fun deleteAllCategoriesForUser(userId: String)

    @Query("SELECT * FROM expenses WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeExpenses(userId: String): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE userId = :userId")
    suspend fun getExpenses(userId: String): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE id = :expenseId AND userId = :userId LIMIT 1")
    suspend fun getExpenseById(expenseId: String, userId: String): ExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<ExpenseEntity>)

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :expenseId AND userId = :userId")
    suspend fun deleteExpense(expenseId: String, userId: String)

    @Query("DELETE FROM expenses WHERE categoryId = :categoryId AND userId = :userId")
    suspend fun deleteExpensesByCategory(categoryId: String, userId: String)

    @Query("DELETE FROM expenses WHERE userId = :userId")
    suspend fun deleteAllExpensesForUser(userId: String)

    @Query("SELECT * FROM activities WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeActivities(userId: String): Flow<List<ActivityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: ActivityEntity)

    @Query("UPDATE activities SET expenseId = NULL WHERE expenseId = :expenseId AND userId = :userId")
    suspend fun clearExpenseReferenceInActivities(expenseId: String, userId: String)

    @Query("DELETE FROM activities WHERE userId = :userId")
    suspend fun deleteAllActivitiesForUser(userId: String)

    @Transaction
    suspend fun replaceBackupData(
        user: UserEntity,
        categories: List<CategoryEntity>,
        expenses: List<ExpenseEntity>,
        activity: ActivityEntity
    ) {
        updateUser(user)
        deleteAllExpensesForUser(user.id)
        deleteAllCategoriesForUser(user.id)
        insertCategories(categories)
        insertExpenses(expenses)
        insertActivity(activity)
    }

    @Transaction
    suspend fun clearUserFinancialData(user: UserEntity) {
        updateUser(user)
        deleteAllExpensesForUser(user.id)
        deleteAllCategoriesForUser(user.id)
        deleteAllActivitiesForUser(user.id)
    }
}
