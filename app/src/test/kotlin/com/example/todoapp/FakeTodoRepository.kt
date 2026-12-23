package com.example.todoapp

import com.example.todoapp.data.TodoItem
import com.example.todoapp.data.TodoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeTodoRepository(initialItems: List<TodoItem> = emptyList()) : TodoRepository {
  private val itemsFlow = MutableStateFlow(initialItems)
  private var nextId = (initialItems.maxOfOrNull { it.id } ?: 0L) + 1L

  override fun observeTodos(): Flow<List<TodoItem>> =
    itemsFlow.map { list ->
      list.sortedWith(
        compareBy<TodoItem> { it.isCompleted }
          .thenByDescending { it.createdAt }
          .thenByDescending { it.id }
      )
    }

  override suspend fun getTodoById(id: Long): TodoItem? = itemsFlow.value.firstOrNull { it.id == id }

  override suspend fun addTodo(title: String, notes: String): Long {
    val id = nextId++
    val newItem =
      TodoItem(
        id = id,
        title = title.trim(),
        notes = notes.trim(),
        isCompleted = false,
        createdAt = id,
      )
    itemsFlow.value = itemsFlow.value + newItem
    return id
  }

  override suspend fun updateTodo(item: TodoItem) {
    itemsFlow.value =
      itemsFlow.value.map { existing ->
        if (existing.id == item.id) {
          item.copy(title = item.title.trim(), notes = item.notes.trim())
        } else {
          existing
        }
      }
  }

  override suspend fun toggleCompleted(item: TodoItem) {
    itemsFlow.value =
      itemsFlow.value.map { existing ->
        if (existing.id == item.id) existing.copy(isCompleted = !existing.isCompleted) else existing
      }
  }

  override suspend fun deleteTodo(item: TodoItem) {
    itemsFlow.value = itemsFlow.value.filterNot { it.id == item.id }
  }

  override suspend fun restoreTodo(item: TodoItem) {
    val withoutSameId = itemsFlow.value.filterNot { it.id == item.id }
    itemsFlow.value = withoutSameId + item
  }
}
