# CLAUDE.md — Waypoint

## Project overview

**Waypoint** is an Android task manager (to-dos, task lists).

- Local-only: no backend and no network access. The app must not request the `INTERNET` permission.
- All data lives in a Room database on the device. Room is the single source of truth.
- The repo description mentions LLM features. Those are future work: don't add network code until an issue asks for it.

Prioritize maintainability, data integrity and small, incremental changes.

## Repository layout

    waypoint/
    ├── app/            Android app module (package com.fourthwardai.waypoint)
    ├── buildSrc/       Build checks (manifest security)
    ├── gradle/         Version catalog (libs.versions.toml) and wrapper
    └── .github/        CI and Codex review workflows

Planned package layout inside `app/src/main/java/com/fourthwardai/waypoint/`:

    data/local/     Room entities, DAOs, database, migrations
    data/           Repository implementations
    domain/         Domain models and repository interfaces
    di/             Hilt modules
    ui/             Compose theme and, later, screens and ViewModels

## Stack

- Kotlin (built into AGP 9), Jetpack Compose + Material 3
- Hilt on KSP (never kapt)
- Room for storage, DataStore for preferences
- Coroutines and Flow
- Navigation 3: `ui/WaypointNavigation` holds the back stack of `@Serializable` `NavKey` destinations, and scopes each screen's ViewModel to its entry. Screens that need an id take it through an assisted-inject ViewModel factory.
- Tests: JUnit 4, Robolectric, MockK, AssertK, kotlinx-coroutines-test, Turbine

Add every dependency and plugin through `gradle/libs.versions.toml`, never as an inline coordinate.

## Commands

    ./gradlew build              # compile, unit tests, lint
    ./gradlew testDebugUnitTest  # unit tests only
    ./gradlew assembleDebug      # debug APK
    ./gradlew spotlessApply      # format Kotlin and Gradle scripts (ktlint)
    ./gradlew spotlessCheck      # verify formatting, run by CI

Run `spotlessApply` before every commit. ktlint settings live in `.editorconfig`. After editing them, run `./gradlew --stop` first, since the Gradle daemon caches the parsed file.

## Data rules

- Room is the source of truth. UI and ViewModels read data as `Flow`s from repositories, never from DAOs directly.
- Repositories take their `CoroutineDispatcher` through injection (`@IoDispatcher` or `@DefaultDispatcher` from `di/DispatchersModule`). ViewModels don't switch dispatchers. Never use `Dispatchers.*` directly outside that module.
- Entities stay in `data/local`. Map them to domain models at the repository boundary.
- Read the current time from an injected `java.time.Clock`, never `System.currentTimeMillis()` or `Instant.now()`. Tests use `MutableClock`.
- Never edit an existing database version's schema in place. To change the schema:
  1. Change the entities and bump `WaypointDatabase.VERSION`.
  2. Build, then commit the newly exported `app/schemas/.../<version>.json`. Never edit or delete exported schemas.
  3. Add a `Migration(old, new)` to `WaypointMigrations.ALL`, in order. Prefer `@AutoMigration` when Room can infer it.
  4. Add a test in `WaypointMigrationsTest` that writes rows at the old version and reads them back after migrating. The existing tests already check that the chain has no gaps and that every version validates.
- Schemas are added to debug assets only, so Robolectric's `MigrationTestHelper` can read them. Release builds don't include them.
- Users' tasks must survive app updates. Never use `fallbackToDestructiveMigration`.

## Coding rules

### Small iterations

Implement in small, testable increments. Avoid large rewrites unless an issue asks for one.

### Comments

Don't add comments that describe the change you made. The code should explain what it does. Only comment when something was a guess or needs a developer's attention.

### Logging

Log with Timber, never `android.util.Log` or `println`. A tree is only planted in debug builds, so release builds log nothing. Never log task contents or anything a user typed.

### Tests

New repository, DAO and ViewModel logic comes with unit tests. Prefer fakes over mocks for ViewModel tests: use `FakeTaskRepository` in `app/src/test/.../testing/`, and keep its behavior in step with `RoomTaskRepository`. Use an in-memory Room database under Robolectric for DAO tests.

- Assertions use AssertK (`assertThat(x).isEqualTo(y)`), not JUnit `Assert`.
- Collect Flows with Turbine (`flow.test { ... }`).
- Coroutine tests use `runTest`. Pass a test dispatcher into classes that take an injected dispatcher, and use `MainDispatcherRule` (`app/src/test/.../testing/`) for code that uses `Dispatchers.Main`.
- Tests that need Android classes run on Robolectric with `@RunWith(AndroidJUnit4::class)`. Robolectric is pinned to SDK 36 in `app/src/test/resources/robolectric.properties` until it supports the app's target SDK.
- Name tests with backticks describing the behavior: `` `completed tasks are hidden when the filter is on` ``.

### Naming

A name should tell a reader what a thing is or what it does for the user, without reading its body.

- Name by meaning, not mechanism or type: `overdueTasks`, not `filteredList`; `taskCompleted`, not `stateChanged`.
- Avoid words that fit anything: `data`, `info`, `item`, `result`, `value`, `temp`, `manager`, `helper`, `handle`, `process`, `update`.
- Booleans read as yes/no questions: `isCompleted`, `hasDueDate`, `canUndo`.
- Functions are verbs that say the outcome: `markTaskCompleted()`, not `toggle()`; `deleteCompletedTasks()`, not `clean()`.
- Events and flows say what happened, in the past tense: `taskDeleted`, not `delete`.
- Include the unit when a number has one: `reminderOffsetMinutes`, `createdAtMillis`.
- When a change alters what something does, rename it in the same PR.
- Short names are fine in tiny scopes (lambdas, loop indices).

### Glossary

Waypoint terms. Use these, and only for these meanings. Add a term in the same PR that introduces it.

- **Task**: one thing the user wants to do. Not "todo" or "item" in code.
- **Completed**: a task the user has marked done (`isCompleted`). Not "done", "checked" or "finished".
- **List**: a named group of tasks the user creates (`TaskList` in code, `task_lists` in Room, so it doesn't clash with Kotlin's `List`). A task is in at most one list.
- **Inbox**: tasks that aren't in any list (`listId == null`). Always shown; not a stored list.
- **Today**: tasks not yet completed that are due today or overdue, from any list. Always shown; not a stored list.
- **Home**: the first screen. Shows Inbox, Today and the user's lists, with totals, and creates new lists (`ui/home`, `HomeScreen`).
- **Task list screen**: the screen showing the tasks of one task group, where the user completes them and adds new ones (`ui/tasklist`, `TaskListScreen`). Not "list details".
- **Task group**: what a task list screen shows: the Inbox, Today, or one of the user's lists (`TaskGroup`). A task completed on the Today screen stays there, struck through, until the user leaves.
- **Remaining**: not yet completed, as in "3 tasks remaining" (`remainingTaskCount`).
- **Due date**: the date a task should be completed by. Optional. Stored as a date, not a timestamp.
- **Theme preference**: the user's choice of System, Light or Dark appearance, stored in DataStore. Not "theme mode" or "night mode".
- **App Function**: a Waypoint action exposed to an on-device assistant through the Android App Functions API. The assistant is the **caller**.

### Compose UI

The design system is `docs/design-system.md` (Waypoint — Terracotta & Slate). Its tokens live in `ui/theme/`.

- Wrap UI in `WaypointTheme`. Take colors, type and shapes from `MaterialTheme.colorScheme`, `.typography` and `.shapes`. Never hard-code colors or text sizes.
- Use `WaypointSpacing` for padding and gaps and `WaypointMotion` for animation durations and easing.
- Separate items with tonal containers (`surfaceContainer` on `surface`) and 12 dp gaps, not dividers.
- No dynamic color: the brand palette is always used.

- Composables hold very little business logic. The UI models passed to them should already be in their final form.
- Use nullability on a UI model field to control visibility: if a composable should not show, its data is null.

      uiModel.dueDateLabel?.let {
          Text(text = it)
      }

## Security

Waypoint is local-only, and the build enforces it: `verifyReleaseManifestSecurity` (part of `check`, defined in `buildSrc/`) fails if the merged release manifest requests a network permission or exports a component that isn't on its allowlist. Never get around it by allowlisting a component or permission without the owner agreeing in the PR.

- **No network.** No `INTERNET` or network-state permissions, and no networking libraries.
- **Database.** No `@RawQuery` and no SQL built from strings. Use Room `@Query` with bound parameters.
- **Components.** Never export an activity, service, receiver or provider unless a permission protects it. The App Functions service is bound only through `android.permission.BIND_APP_FUNCTION_SERVICE`.
- **App Functions.** Treat every caller as untrusted: an assistant can be prompt-injected.
  - Validate and length-limit all inputs.
  - Keep destructive functions narrow (one task by id, not "delete all").
  - Return only what the caller needs.
  - Never log arguments or task contents.
- **Backups.** `data_extraction_rules.xml` includes only the Room database and DataStore files, and cloud backup requires end-to-end encryption. Update it when adding new storage, and never back up anything credential-like.
- **CI workflows.**
  - Pin actions by commit SHA, with the version in a comment.
  - Keep `permissions:` least-privilege.
  - Never use `pull_request_target` together with checking out PR code.
  - Never interpolate `github.event.*` text into `run:` scripts.
- **Secrets.** There are none today. If one is ever needed, it lives in `local.properties` or GitHub secrets, never in code. Secret scanning and push protection are on for this repo.

## Pull requests

- One issue per branch and PR. Reference it with `Closes #N`.
- Branch names: `<type>/<issue>-<short-slug>`, e.g. `feat/11-room-database`.
- `./gradlew spotlessCheck build` must pass before opening a PR.
- Codex reviews each PR when it's opened or marked ready, and posts two comments: a bug review and a naming review against the Naming and Glossary sections. Add the `codex-review` label to get another review after pushing fixes. Treat its findings like any reviewer's: fix the real ones and say why the others don't apply.
- Don't merge PRs. The owner reviews and merges.
- Dependabot opens grouped version-update PRs every Monday (`.github/dependabot.yml`), plus security-update PRs when an advisory has a fix. Codex skips them, but Android CI must pass. AGP and the Gradle wrapper are excluded: bump them by hand to match the Android Studio preview.
- `main` is protected: changes go through PRs, the `Format check, build, test and lint` check must pass (for admins too), and force pushes are blocked. Never try to work around it.
