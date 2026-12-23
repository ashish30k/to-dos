# Android Todo App — Short Design

## Intent & Why
Build a clean, offline-first Android todo app in `TodoApp/` that works end to end (add, edit, complete, delete with undo, filter, and persist across restarts), with no Gemini API code or keys yet. The architecture stays modular so Gemini features can be layered in later without rewriting the UI or database.

## Goals, Non-Goals & Anti-Goals
- **Goals:** Full CRUD for tasks (title + optional notes), completion toggle, `All` / `Active` / `Done` filter chips with remaining-task count, delete with Undo snackbar, Room SQLite persistence across app restarts, unit tests, and end-to-end verification on an Android emulator.
- **Non-Goals:** Cloud sync, user accounts, notifications/reminders, due dates/priorities, subtasks, or Gemini API integration (deferred to a follow-up request).
- **Anti-Goals:** Hardcoded secrets, over-engineered multi-module boilerplate, unused Gemini stubs/dependencies, or claiming it works without actually building, installing, and testing on a device/emulator.

## Constraints
- Workspace: `/Users/ashishkumar/Documents/ANtigravity-projects/TodoApp`
- Available local SDK: Android platforms `34`–`37.0`, build-tools `36.0.0`, API `36` system image, Java, Gradle, `android` CLI, `adb`.
- `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36` (call made to match the installed API 36 system image and modern Compose libraries).

## Approaches
1. **Kotlin + Jetpack Compose + Room (SQLite) + MVVM (Chosen):** Standard modern Android stack with Material 3 UI, Room `Flow` queries, a thin `TodoRepository`, and `TodoViewModel` exposing `StateFlow<TodoUiState>`. Small extra Gradle/KSP setup, but gives durable persistence, clean testability, and easy future Gemini integration.
2. **Kotlin + Compose + DataStore (JSON):** Lighter setup, but awkward to extend for subtasks, priorities, or richer queries when Gemini is added later.
3. **XML Views + `SQLiteOpenHelper`:** Minimal dependencies, but verbose boilerplate and harder to evolve.

## Architecture (Decisions)
- Single-module Android app (`app/`) with package `com.example.todoapp`:
  - `data/TodoItem.kt` — Room `@Entity(tableName = "todos")` with `id: Long`, `title: String`, `notes: String`, `isCompleted: Boolean`, `createdAt: Long`.
  - `data/TodoDao.kt` — `@Dao` exposing `observeAll(): Flow<List<TodoItem>>`, `insert`, `update`, `delete`, `getById`.
  - `data/TodoDatabase.kt` — Room database singleton.
  - `data/TodoRepository.kt` — Thin interface + Room-backed implementation (clean seam for tests and future Gemini features).
  - `ui/TodoViewModel.kt` — Holds `TodoFilter` (`ALL`, `ACTIVE`, `DONE`), derives filtered list and active count from `repository.observeTodos()`, handles add/update/toggle/delete/undo-restore, and validates non-blank titles.
  - `ui/TodoScreen.kt` — Material 3 Compose screen with top bar + remaining count, filter chips, scrollable task cards (checkbox, title/notes with strikethrough when done, edit & delete buttons), empty state per filter, FAB opening an add/edit modal dialog/sheet, and Undo snackbar.
  - `ui/theme/` — Material 3 theme (light/dark + dynamic color fallback).
  - `MainActivity.kt` — Edge-to-edge host wiring `TodoDatabase` → `TodoRepository` → `TodoViewModel` → `TodoScreen`.

## Left to Builder
- Exact Kotlin/AGP/Gradle/Compose/Room/KSP compatible versions (verified via the build).
- Specific Material 3 spacing, iconography, and typography polish.
- Verification script/steps on the emulator using `android layout` and `android screen`.
