package com.example.todoapp.ai

import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionElementNotFoundException
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.AppFunctionSerializable
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import com.example.todoapp.data.RoomTodoRepository
import com.example.todoapp.data.TodoDatabase
import com.example.todoapp.data.TodoItem
import com.example.todoapp.data.TodoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Parameters for creating a new task in the Todo list. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class CreateTaskParams(
  /** Required non-empty title of the task to create. */
  val title: String,
  /** Optional extra notes or details for the task. Defaults to empty when omitted. */
  val notes: String?,
)

/** Parameters for updating an existing task in the Todo list. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class UpdateTaskParams(
  /** The numeric ID of the task to update. Call listTasks first to discover IDs. */
  val taskId: Long,
  /** New non-empty title for the task, or null to keep the current title unchanged. */
  val title: String?,
  /** New notes for the task (pass empty string to clear), or null to keep current notes unchanged. */
  val notes: String?,
)

/** A task stored in the user's personal Todo list. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class TaskItemResult(
  /** Unique numeric ID of the task. */
  val id: Long,
  /** Title of the task. */
  val title: String,
  /** Optional notes attached to the task. */
  val notes: String,
  /** Whether the task has been completed. */
  val isCompleted: Boolean,
  /** Epoch timestamp in milliseconds when the task was created. */
  val createdAt: Long,
)

@RequiresApi(36)
@AppFunctionServiceEntryPoint(
  serviceName = "TodoAppFunctionService",
  appFunctionXmlFileName = "todo_app_function_service",
)
abstract class BaseTodoAppFunctionService : AppFunctionService() {
  protected open val todoRepository: TodoRepository by lazy {
    val dao = TodoDatabase.getInstance(applicationContext).todoDao()
    RoomTodoRepository(dao)
  }

  /**
   * Creates a new task in the user's personal Todo list.
   *
   * @param params The title (required, non-blank) and optional notes for the new task.
   * @return The newly created task, including its assigned ID.
   */
  @AppFunctionDeclaration(isDescribedByKDoc = true)
  suspend fun createTask(params: CreateTaskParams): TaskItemResult =
    withContext(Dispatchers.IO) {
      val trimmedTitle = params.title.trim()
      if (trimmedTitle.isEmpty()) {
        throw AppFunctionInvalidArgumentException("Task title cannot be empty.")
      }
      val notes = params.notes?.trim().orEmpty()
      val id = todoRepository.addTodo(title = trimmedTitle, notes = notes)
      val created =
        todoRepository.getTodoById(id)
          ?: throw AppFunctionElementNotFoundException("Task not found for ID = $id")
      created.toResult()
    }

  /**
   * Lists tasks from the user's personal Todo list.
   *
   * @param filter Optional filter: "all" (default when omitted), "active", or "done".
   * @return Tasks matching the filter, ordered with incomplete tasks first and newest first.
   */
  @AppFunctionDeclaration(isDescribedByKDoc = true)
  suspend fun listTasks(filter: String?): List<TaskItemResult> =
    withContext(Dispatchers.IO) {
      val normalizedFilter = filter?.trim()?.lowercase().orEmpty().ifEmpty { "all" }
      val allTodos = todoRepository.observeTodos().first()
      val filtered =
        when (normalizedFilter) {
          "all" -> allTodos
          "active", "incomplete", "open" -> allTodos.filter { !it.isCompleted }
          "done", "completed" -> allTodos.filter { it.isCompleted }
          else ->
            throw AppFunctionInvalidArgumentException(
              "Invalid filter '$filter'. Use 'all', 'active', or 'done'."
            )
        }
      filtered.map { it.toResult() }
    }

  /**
   * Marks an existing task as completed or incomplete.
   *
   * @param taskId The numeric ID of the task to update. Call listTasks first to discover IDs.
   * @param completed True to mark completed (default when omitted), false to mark active again.
   * @return The updated task.
   */
  @AppFunctionDeclaration(isDescribedByKDoc = true)
  suspend fun setTaskCompleted(taskId: Long, completed: Boolean?): TaskItemResult =
    withContext(Dispatchers.IO) {
      val existing =
        todoRepository.getTodoById(taskId)
          ?: throw AppFunctionElementNotFoundException("Task not found for ID = $taskId")
      val targetCompleted = completed ?: true
      val updated = existing.copy(isCompleted = targetCompleted)
      todoRepository.updateTodo(updated)
      updated.toResult()
    }

  /**
   * Updates the title and/or notes of an existing task.
   *
   * @param params Task ID and the fields to change. Null fields are left unchanged.
   * @return The updated task.
   */
  @AppFunctionDeclaration(isDescribedByKDoc = true)
  suspend fun updateTask(params: UpdateTaskParams): TaskItemResult =
    withContext(Dispatchers.IO) {
      val existing =
        todoRepository.getTodoById(params.taskId)
          ?: throw AppFunctionElementNotFoundException("Task not found for ID = ${params.taskId}")
      val newTitle =
        if (params.title != null) {
          val trimmed = params.title.trim()
          if (trimmed.isEmpty()) {
            throw AppFunctionInvalidArgumentException("Task title cannot be empty.")
          }
          trimmed
        } else {
          existing.title
        }
      val newNotes = params.notes?.trim() ?: existing.notes
      val updated = existing.copy(title = newTitle, notes = newNotes)
      todoRepository.updateTodo(updated)
      updated.toResult()
    }

  /**
   * Deletes an existing task from the user's personal Todo list.
   *
   * @param taskId The numeric ID of the task to delete. Call listTasks first to discover IDs.
   * @return A snapshot of the deleted task for confirmation.
   */
  @AppFunctionDeclaration(isDescribedByKDoc = true)
  suspend fun deleteTask(taskId: Long): TaskItemResult =
    withContext(Dispatchers.IO) {
      val existing =
        todoRepository.getTodoById(taskId)
          ?: throw AppFunctionElementNotFoundException("Task not found for ID = $taskId")
      todoRepository.deleteTodo(existing)
      existing.toResult()
    }

  private fun TodoItem.toResult() =
    TaskItemResult(
      id = id,
      title = title,
      notes = notes,
      isCompleted = isCompleted,
      createdAt = createdAt,
    )
}
