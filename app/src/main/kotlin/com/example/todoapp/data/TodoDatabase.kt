package com.example.todoapp.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [TodoItem::class], version = 1, exportSchema = false)
abstract class TodoDatabase : RoomDatabase() {
  abstract fun todoDao(): TodoDao

  companion object {
    @Volatile private var instance: TodoDatabase? = null

    fun getInstance(context: Context): TodoDatabase {
      return instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                TodoDatabase::class.java,
                "todo_app.db",
              )
              .build()
              .also { instance = it }
        }
    }
  }
}
