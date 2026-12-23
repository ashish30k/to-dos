package com.example.todoapp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.todoapp.data.TodoItem
import com.example.todoapp.data.TodoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TodoFilter(val label: String) {
  ALL("All"),
  ACTIVE("Active"),
  DONE("Done"),
}

data class TodoUiState(
  val todos: List<TodoItem> = emptyList(),
  val filter: TodoFilter = TodoFilter.ALL,
  val activeCount: Int = 0,
  val totalCount: Int = 0,
  val titleError: String? = null,
)

class TodoViewModel(private val repository: TodoRepository) : ViewModel() {
  private val selectedFilter = MutableStateFlow(TodoFilter.ALL)
  private val titleError = MutableStateFlow<String?>(null)
  private var lastDeletedItem: TodoItem? = null

  val uiState: StateFlow<TodoUiState> =
    combine(repository.observeTodos(), selectedFilter, titleError) { allTodos, filter, error ->
        val filtered =
          when (filter) {
            TodoFilter.ALL -> allTodos
            TodoFilter.ACTIVE -> allTodos.filter { !it.isCompleted }
            TodoFilter.DONE -> allTodos.filter { it.isCompleted }
          }
        TodoUiState(
          todos = filtered,
          filter = filter,
          activeCount = allTodos.count { !it.isCompleted },
          totalCount = allTodos.size,
          titleError = error,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodoUiState(),
      )

  fun setFilter(filter: TodoFilter) {
    selectedFilter.value = filter
  }

  fun clearTitleError() {
    titleError.value = null
  }

  fun addTodo(title: String, notes: String): Boolean {
    val trimmedTitle = title.trim()
    if (trimmedTitle.isEmpty()) {
      titleError.value = TITLE_EMPTY_ERROR
      return false
    }
    titleError.value = null
    viewModelScope.launch { repository.addTodo(trimmedTitle, notes.trim()) }
    return true
  }

  fun updateTodo(item: TodoItem, title: String, notes: String): Boolean {
    val trimmedTitle = title.trim()
    if (trimmedTitle.isEmpty()) {
      titleError.value = TITLE_EMPTY_ERROR
      return false
    }
    titleError.value = null
    viewModelScope.launch {
      repository.updateTodo(item.copy(title = trimmedTitle, notes = notes.trim()))
    }
    return true
  }

  fun toggleCompleted(item: TodoItem) {
    viewModelScope.launch { repository.toggleCompleted(item) }
  }

  fun deleteTodo(item: TodoItem) {
    lastDeletedItem = item
    viewModelScope.launch { repository.deleteTodo(item) }
  }

  fun undoDelete() {
    val item = lastDeletedItem ?: return
    lastDeletedItem = null
    viewModelScope.launch { repository.restoreTodo(item) }
  }

  companion object {
    const val TITLE_EMPTY_ERROR = "Title cannot be empty"
  }
}

class TodoViewModelFactory(private val repository: TodoRepository) : ViewModelProvider.Factory {
  @Suppress("UNCHECKED_CAST")
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    if (modelClass.isAssignableFrom(TodoViewModel::class.java)) {
      return TodoViewModel(repository) as T
    }
    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
  }
}
