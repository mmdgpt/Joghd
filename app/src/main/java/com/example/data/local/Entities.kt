package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["username"], unique = true)]
)
data class UserEntity(
    @PrimaryKey val id: String,
    val username: String,
    val passwordSalt: String,
    val passwordHash: String,
    val name: String,
    val avatarId: Int,
    val card: String,
    val monthlyBudget: Long,
    val pushEnabled: Boolean,
    val activeMonth: String,
    val dismissedReminderIdsCsv: String,
    val createdAt: String
)

@Entity(
    tableName = "categories",
    indices = [Index(value = ["userId"])]
)
data class CategoryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val emoji: String,
    val tone: String,
    val monthlyBudget: Long,
    val description: String?,
    val createdAt: String
)

@Entity(
    tableName = "expenses",
    indices = [Index(value = ["userId"]), Index(value = ["categoryId"])]
)
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val categoryId: String,
    val monthKey: String,
    val title: String,
    val amount: Long,
    val paymentMethod: String,
    val expenseType: String,
    val note: String?,
    val dayOfMonth: Int,
    val createdAt: String
)

@Entity(
    tableName = "activities",
    indices = [Index(value = ["userId"])]
)
data class ActivityEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val icon: String,
    val summary: String,
    val detail: String,
    val financialLabel: String?,
    val status: String?,
    val categoryId: String?,
    val expenseId: String?,
    val monthKey: String,
    val createdAt: String
)
