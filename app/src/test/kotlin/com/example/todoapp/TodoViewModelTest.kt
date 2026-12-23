package com.example.todoapp

import com.example.todoapp.data.TodoItem
import com.example.todoapp.ui.TodoFilter
import com.example.todoapp.ui.TodoViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TodoViewModelTest {
  private val testDispatcher = StandardTestDispatcher()

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun addTodo_trimsAndPersistsTask() = runTest {
    val repository = FakeTodoRepository()
    val viewModel = TodoViewModel(repository)
    val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

    val added = viewModel.addTodo("  Buy groceries  ", "  Milk and eggs  ")
    advanceUntilIdle()

    assertTrue(added)
    val state = viewModel.uiState.value
    assertEquals(1, state.todos.size)
    assertEquals("Buy groceries", state.todos.first().title)
    assertEquals("Milk and eggs", state.todos.first().notes)
    assertEquals(1, state.activeCount)
    assertNull(state.titleError)
    job.cancel()
  }

  @Test
  fun addTodo_rejectsBlankTitleAndSetsError() = runTest {
    val repository = FakeTodoRepository()
    val viewModel = TodoViewModel(repository)
    val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

    val added = viewModel.addTodo("   ", "Some notes")
    advanceUntilIdle()

    assertFalse(added)
    assertEquals(0, viewModel.uiState.value.todos.size)
    assertEquals("Title cannot be empty", viewModel.uiState.value.titleError)
    job.cancel()
  }

  @Test
  fun updateTodo_rejectsBlankTitleAndPreservesExistingItem() = runTest {
    val existing = TodoItem(id = 1, title = "Original", notes = "Keep me", isCompleted = false, createdAt = 100L)
    val repository = FakeTodoRepository(listOf(existing))
    val viewModel = TodoViewModel(repository)
    val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    advanceUntilIdle()

    val updated = viewModel.updateTodo(existing, "   ", "Changed")
    advanceUntilIdle()

    assertFalse(updated)
    assertEquals("Original", viewModel.uiState.value.todos.first().title)
    assertEquals("Keep me", viewModel.uiState.value.todos.first().notes)
    assertEquals("Title cannot be empty", viewModel.uiState.value.titleError)
    job.cancel()
  }

  @Test
  fun updateTodo_updatesTitleAndNotes() = runTest {
    val existing = TodoItem(id = 1, title = "Original", notes = "Old", isCompleted = false, createdAt = 100L)
    val repository = FakeTodoRepository(listOf(existing))
    val viewModel = TodoViewModel(repository)
    val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    advanceUntilIdle()

    val updated = viewModel.updateTodo(existing, "  Updated title  ", "  New note  ")
    advanceUntilIdle()

    assertTrue(updated)
    val item = viewModel.uiState.value.todos.first()
    assertEquals("Updated title", item.title)
    assertEquals("New note", item.notes)
    assertNull(viewModel.uiState.value.titleError)
    job.cancel()
  }

  @Test
  fun filter_keepsActiveCountAccurateAcrossFilters() = runTest {
    val repository =
      FakeTodoRepository(
        listOf(
          TodoItem(id = 1, title = "Active task", isCompleted = false, createdAt = 10L),
          TodoItem(id = 2, title = "Done task", isCompleted = true, createdAt = 20L),
        )
      )
    val viewModel = TodoViewModel(repository)
    val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    advanceUntilIdle()

    assertEquals(2, viewModel.uiState.value.todos.size)
    assertEquals(1, viewModel.uiState.value.activeCount)

    viewModel.setFilter(TodoFilter.ACTIVE)
    advanceUntilIdle()
    assertEquals(listOf("Active task"), viewModel.uiState.value.todos.map { it.title })
    assertEquals(1, viewModel.uiState.value.activeCount)

    viewModel.setFilter(TodoFilter.DONE)
    advanceUntilIdle()
    assertEquals(listOf("Done task"), viewModel.uiState.value.todos.map { it.title })
    assertEquals(1, viewModel.uiState.value.activeCount)
    job.cancel()
  }

  @Test
  fun toggleLastActiveInActiveFilter_showsEmptyList() = runTest {
    val active = TodoItem(id = 1, title = "Only active", isCompleted = false, createdAt = 10L)
    val repository = FakeTodoRepository(listOf(active))
    val viewModel = TodoViewModel(repository)
    val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

    viewModel.setFilter(TodoFilter.ACTIVE)
    advanceUntilIdle()
    assertEquals(1, viewModel.uiState.value.todos.size)

    viewModel.toggleCompleted(active)
    advanceUntilIdle()

    assertTrue(viewModel.uiState.value.todos.isEmpty())
    assertEquals(0, viewModel.uiState.value.activeCount)
    assertEquals(1, viewModel.uiState.value.totalCount)
    job.cancel()
  }

  @Test
  fun deleteAndUndo_restoresExactItem() = runTest {
    val target = TodoItem(id = 7, title = "Pay rent", notes = "Before 5pm", isCompleted = true, createdAt = 12345L)
    val repository = FakeTodoRepository(listOf(target))
    val viewModel = TodoViewModel(repository)
    val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    advanceUntilIdle()

    viewModel.deleteTodo(target)
    advanceUntilIdle()
    assertTrue(viewModel.uiState.value.todos.isEmpty())

    viewModel.undoDelete()
    advanceUntilIdle()
    assertEquals(listOf(target), viewModel.uiState.value.todos)
    job.cancel()
  }
}
