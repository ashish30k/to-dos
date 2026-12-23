package com.example.todoapp.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {
  @Query("SELECT * FROM todos ORDER BY isCompleted ASC, createdAt DESC, id DESC")
  fun observeAll(): Flow<List<TodoItem>>

  @Query("SELECT * FROM todos WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): TodoItem?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(item: TodoItem): Long

  @Update
  suspend fun update(item: TodoItem)

  @Delete
  suspend fun delete(item: TodoItem)
}
