package com.example.todoapp

import android.os.CancellationSignal
import androidx.appfunctions.AppFunctionElementNotFoundException
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.ExecuteAppFunctionRequest
import androidx.appfunctions.ExecuteAppFunctionResponse
import androidx.appfunctions.metadata.AppFunctionMetadata
import java.util.function.Consumer
import com.example.todoapp.ai.BaseTodoAppFunctionService
import com.example.todoapp.ai.CreateTaskParams
import com.example.todoapp.ai.UpdateTaskParams
import com.example.todoapp.data.TodoItem
import com.example.todoapp.data.TodoRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class TestTodoAppFunctionService(
  override val todoRepository: TodoRepository,
) : BaseTodoAppFunctionService() {
  override fun onExecuteFunction(
    request: ExecuteAppFunctionRequest,
    metadata: AppFunctionMetadata,
    cancellationSignal: CancellationSignal,
    callback: Consumer<ExecuteAppFunctionResponse>,
  ) {
    error("Not invoked in direct unit tests")
  }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TodoAppFunctionServiceTest {
  @Test
  fun createTask_trimsAndPersistsTask() = runTest {
    val repo = FakeTodoRepository()
    val service = TestTodoAppFunctionService(repo)

    val created = service.createTask(CreateTaskParams(title = "  Buy coffee  ", notes = "  Medium roast "))

    assertEquals("Buy coffee", created.title)
    assertEquals("Medium roast", created.notes)
    assertFalse(created.isCompleted)
    assertEquals(1, service.listTasks(null).size)
  }

  @Test(expected = AppFunctionInvalidArgumentException::class)
  fun createTask_rejectsBlankTitle() = runTest {
    val service = TestTodoAppFunctionService(FakeTodoRepository())
    service.createTask(CreateTaskParams(title = "   ", notes = null))
  }

  @Test
  fun listTasks_filtersAllActiveDoneAndDefaultsNullToAll() = runTest {
    val repo =
      FakeTodoRepository(
        listOf(
          TodoItem(id = 1, title = "Open task", isCompleted = false, createdAt = 10L),
          TodoItem(id = 2, title = "Finished task", isCompleted = true, createdAt = 20L),
        )
      )
    val service = TestTodoAppFunctionService(repo)

    assertEquals(2, service.listTasks(null).size)
    assertEquals(2, service.listTasks("").size)
    assertEquals(listOf("Open task"), service.listTasks("active").map { it.title })
    assertEquals(listOf("Finished task"), service.listTasks("done").map { it.title })
  }

  @Test(expected = AppFunctionInvalidArgumentException::class)
  fun listTasks_rejectsInvalidFilter() = runTest {
    val service = TestTodoAppFunctionService(FakeTodoRepository())
    service.listTasks("archived")
  }

  @Test
  fun setTaskCompleted_defaultsNullToTrueAndAllowsReopen() = runTest {
    val repo = FakeTodoRepository(listOf(TodoItem(id = 1, title = "Call mom", isCompleted = false, createdAt = 10L)))
    val service = TestTodoAppFunctionService(repo)

    val completed = service.setTaskCompleted(taskId = 1, completed = null)
    assertTrue(completed.isCompleted)

    val reopened = service.setTaskCompleted(taskId = 1, completed = false)
    assertFalse(reopened.isCompleted)
  }

  @Test(expected = AppFunctionElementNotFoundException::class)
  fun setTaskCompleted_throwsWhenMissing() = runTest {
    val service = TestTodoAppFunctionService(FakeTodoRepository())
    service.setTaskCompleted(taskId = 999, completed = true)
  }

  @Test
  fun updateTask_updatesOnlyProvidedFieldsAndAllowsClearingNotes() = runTest {
    val repo =
      FakeTodoRepository(
        listOf(TodoItem(id = 5, title = "Draft doc", notes = "Include metrics", isCompleted = false, createdAt = 10L))
      )
    val service = TestTodoAppFunctionService(repo)

    val renamed = service.updateTask(UpdateTaskParams(taskId = 5, title = "  Final doc ", notes = null))
    assertEquals("Final doc", renamed.title)
    assertEquals("Include metrics", renamed.notes)

    val clearedNotes = service.updateTask(UpdateTaskParams(taskId = 5, title = null, notes = ""))
    assertEquals("Final doc", clearedNotes.title)
    assertEquals("", clearedNotes.notes)
  }

  @Test(expected = AppFunctionInvalidArgumentException::class)
  fun updateTask_rejectsBlankTitle() = runTest {
    val repo = FakeTodoRepository(listOf(TodoItem(id = 5, title = "Keep", isCompleted = false, createdAt = 10L)))
    val service = TestTodoAppFunctionService(repo)
    service.updateTask(UpdateTaskParams(taskId = 5, title = "   ", notes = null))
  }

  @Test
  fun deleteTask_removesAndReturnsDeletedSnapshot() = runTest {
    val repo = FakeTodoRepository(listOf(TodoItem(id = 3, title = "Old task", notes = "Bye", isCompleted = false, createdAt = 10L)))
    val service = TestTodoAppFunctionService(repo)

    val deleted = service.deleteTask(3)
    assertEquals("Old task", deleted.title)
    assertTrue(service.listTasks(null).isEmpty())
  }

  @Test(expected = AppFunctionElementNotFoundException::class)
  fun deleteTask_throwsWhenMissing() = runTest {
    val service = TestTodoAppFunctionService(FakeTodoRepository())
    service.deleteTask(404)
  }
}
