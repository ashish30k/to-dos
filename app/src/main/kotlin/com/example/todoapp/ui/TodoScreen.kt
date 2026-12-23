package com.example.todoapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.todoapp.data.TodoItem
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoScreen(
  state: TodoUiState,
  onFilterChange: (TodoFilter) -> Unit,
  onAddTodo: (title: String, notes: String) -> Boolean,
  onUpdateTodo: (item: TodoItem, title: String, notes: String) -> Boolean,
  onToggleCompleted: (TodoItem) -> Unit,
  onDeleteTodo: (TodoItem) -> Unit,
  onUndoDelete: () -> Unit,
  onClearTitleError: () -> Unit,
) {
  val snackbarHostState = remember { SnackbarHostState() }
  val coroutineScope = rememberCoroutineScope()

  var isDialogOpen by remember { mutableStateOf(false) }
  var editingItem by remember { mutableStateOf<TodoItem?>(null) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "To-Dos",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
          )
        },
        actions = {
          val badgeText =
            when {
              state.totalCount > 0 && state.activeCount == 0 -> "All done"
              state.activeCount == 1 -> "1 left"
              else -> "${state.activeCount} left"
            }
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.padding(end = 16.dp),
          ) {
            Text(
              text = badgeText,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
          ),
      )
    },
    floatingActionButton = {
      FloatingActionButton(
        onClick = {
          onClearTitleError()
          editingItem = null
          isDialogOpen = true
        },
        modifier = Modifier.testTag("add_task_fab"),
      ) {
        Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add task")
      }
    },
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
  ) { innerPadding ->
    Column(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
    ) {
      FilterRow(
        selectedFilter = state.filter,
        onFilterChange = onFilterChange,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
      )

      if (state.todos.isEmpty()) {
        EmptyState(
          filter = state.filter,
          modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(items = state.todos, key = { it.id }) { item ->
            TodoCard(
              item = item,
              onToggleCompleted = { onToggleCompleted(item) },
              onEdit = {
                onClearTitleError()
                editingItem = item
                isDialogOpen = true
              },
              onDelete = {
                onDeleteTodo(item)
                coroutineScope.launch {
                  snackbarHostState.currentSnackbarData?.dismiss()
                  val result =
                    snackbarHostState.showSnackbar(
                      message = "Deleted \"${item.title}\"",
                      actionLabel = "Undo",
                      duration = SnackbarDuration.Short,
                    )
                  if (result == SnackbarResult.ActionPerformed) {
                    onUndoDelete()
                  }
                }
              },
            )
          }
        }
      }
    }
  }

  if (isDialogOpen) {
    TodoEditorDialog(
      editingItem = editingItem,
      titleError = state.titleError,
      onDismiss = {
        onClearTitleError()
        isDialogOpen = false
        editingItem = null
      },
      onConfirm = { title, notes ->
        val existing = editingItem
        val saved =
          if (existing == null) {
            onAddTodo(title, notes)
          } else {
            onUpdateTodo(existing, title, notes)
          }
        if (saved) {
          isDialogOpen = false
          editingItem = null
        }
      },
      onTitleEdited = {
        if (state.titleError != null) onClearTitleError()
      },
    )
  }
}

@Composable
private fun FilterRow(
  selectedFilter: TodoFilter,
  onFilterChange: (TodoFilter) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    TodoFilter.entries.forEach { filter ->
      FilterChip(
        selected = selectedFilter == filter,
        onClick = { onFilterChange(filter) },
        label = { Text(text = filter.label) },
        modifier = Modifier.testTag("filter_${filter.name.lowercase()}"),
      )
    }
  }
}

@Composable
private fun TodoCard(
  item: TodoItem,
  onToggleCompleted: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (item.isCompleted) {
            MaterialTheme.colorScheme.surfaceContainerLow
          } else {
            MaterialTheme.colorScheme.surfaceContainer
          },
      ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Checkbox(
        checked = item.isCompleted,
        onCheckedChange = { onToggleCompleted() },
        modifier = Modifier.testTag("todo_checkbox_${item.id}"),
      )
      Column(
        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
      ) {
        Text(
          text = item.title,
          style = MaterialTheme.typography.titleMedium,
          color =
            if (item.isCompleted) {
              MaterialTheme.colorScheme.onSurfaceVariant
            } else {
              MaterialTheme.colorScheme.onSurface
            },
          textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        if (item.notes.isNotBlank()) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = item.notes,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      IconButton(onClick = onEdit) {
        Icon(
          imageVector = Icons.Outlined.Edit,
          contentDescription = "Edit ${item.title}",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      IconButton(onClick = onDelete) {
        Icon(
          imageVector = Icons.Outlined.Delete,
          contentDescription = "Delete ${item.title}",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun EmptyState(
  filter: TodoFilter,
  modifier: Modifier = Modifier,
) {
  val (icon, title, subtitle) =
    when (filter) {
      TodoFilter.ALL -> Triple(Icons.Outlined.TaskAlt, "No tasks yet", "Tap + to add your first task.")
      TodoFilter.ACTIVE -> Triple(Icons.Outlined.CheckCircle, "No active tasks", "You're all caught up.")
      TodoFilter.DONE -> Triple(Icons.Outlined.TaskAlt, "No completed tasks", "Check off a task to see it here.")
    }

  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
        modifier = Modifier.size(48.dp),
      )
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Medium,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun TodoEditorDialog(
  editingItem: TodoItem?,
  titleError: String?,
  onDismiss: () -> Unit,
  onConfirm: (title: String, notes: String) -> Unit,
  onTitleEdited: () -> Unit,
) {
  var title by remember(editingItem) { mutableStateOf(editingItem?.title.orEmpty()) }
  var notes by remember(editingItem) { mutableStateOf(editingItem?.notes.orEmpty()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = if (editingItem == null) "New task" else "Edit task") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = {
            title = it
            onTitleEdited()
          },
          label = { Text("Title") },
          singleLine = true,
          isError = titleError != null,
          supportingText = titleError?.let { error -> { Text(text = error) } },
          modifier = Modifier.fillMaxWidth().testTag("task_title_input"),
        )
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Notes (optional)") },
          minLines = 2,
          maxLines = 4,
          modifier = Modifier.fillMaxWidth().testTag("task_notes_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(title, notes) },
        modifier = Modifier.testTag("task_save_button"),
      ) {
        Text(text = if (editingItem == null) "Add" else "Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(text = "Cancel")
      }
    },
  )
}
