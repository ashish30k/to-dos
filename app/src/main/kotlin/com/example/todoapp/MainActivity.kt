package com.example.todoapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todoapp.data.RoomTodoRepository
import com.example.todoapp.data.TodoDatabase
import com.example.todoapp.ui.TodoScreen
import com.example.todoapp.ui.TodoViewModel
import com.example.todoapp.ui.TodoViewModelFactory
import com.example.todoapp.ui.theme.TodoAppTheme

class MainActivity : ComponentActivity() {
  private val viewModel: TodoViewModel by viewModels {
    val dao = TodoDatabase.getInstance(applicationContext).todoDao()
    TodoViewModelFactory(RoomTodoRepository(dao))
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    enableEdgeToEdge()
    setContent {
      TodoAppTheme {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background,
        ) {
          val state by viewModel.uiState.collectAsStateWithLifecycle()
          TodoScreen(
            state = state,
            onFilterChange = viewModel::setFilter,
            onAddTodo = viewModel::addTodo,
            onUpdateTodo = viewModel::updateTodo,
            onToggleCompleted = viewModel::toggleCompleted,
            onDeleteTodo = viewModel::deleteTodo,
            onUndoDelete = viewModel::undoDelete,
            onClearTitleError = viewModel::clearTitleError,
          )
        }
      }
    }
  }
}
