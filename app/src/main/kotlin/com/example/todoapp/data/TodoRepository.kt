package com.example.todoapp.data

import kotlinx.coroutines.flow.Flow

interface TodoRepository {
  fun observeTodos(): Flow<List<TodoItem>>

  suspend fun getTodoById(id: Long): TodoItem?

  suspend fun addTodo(title: String, notes: String = ""): Long

  suspend fun updateTodo(item: TodoItem)

  suspend fun toggleCompleted(item: TodoItem)

  suspend fun deleteTodo(item: TodoItem)

  suspend fun restoreTodo(item: TodoItem)
}

class RoomTodoRepository(private val dao: TodoDao) : TodoRepository {
  override fun observeTodos(): Flow<List<TodoItem>> = dao.observeAll()

  override suspend fun getTodoById(id: Long): TodoItem? = dao.getById(id)

  override suspend fun addTodo(title: String, notes: String): Long {
    val item =
      TodoItem(
        title = title.trim(),
        notes = notes.trim(),
        isCompleted = false,
        createdAt = System.currentTimeMillis(),
      )
    return dao.insert(item)
  }

  override suspend fun updateTodo(item: TodoItem) {
    dao.update(item.copy(title = item.title.trim(), notes = item.notes.trim()))
  }

  override suspend fun toggleCompleted(item: TodoItem) {
    dao.update(item.copy(isCompleted = !item.isCompleted))
  }

  override suspend fun deleteTodo(item: TodoItem) {
    dao.delete(item)
  }

  override suspend fun restoreTodo(item: TodoItem) {
    dao.insert(item)
  }
}
