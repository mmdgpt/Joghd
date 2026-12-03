package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        CategoryEntity::class,
        ExpenseEntity::class,
        ActivityEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class JoghdDatabase : RoomDatabase() {
    abstract fun joghdDao(): JoghdDao

    companion object {
        @Volatile
        private var INSTANCE: JoghdDatabase? = null

        fun getInstance(context: Context): JoghdDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    JoghdDatabase::class.java,
                    "joghd_database.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
