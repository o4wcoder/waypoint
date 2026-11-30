# Waypoint

**Waypoint** is a task manager for Android. It keeps your tasks on your device and lets an on-device assistant manage them for you through Android App Functions.

## Status

🚧 **Foundation in progress.** The project setup (build tooling, dependency injection, the Room database, tests and CI) is in place. The first screen, the Lists home, shows the Inbox, Today and the user's lists. Debug builds fill it with sample lists until lists can be created in the app.

## Highlights

- **Private by design**: no backend, no account and no network access. All tasks live in a local Room database.
- **Assistant-ready**: Waypoint actions will be exposed as [App Functions](https://developer.android.com/ai/appfunctions), so an on-device assistant can create, update and complete tasks. The assistant does the LLM work, so Waypoint itself never needs the internet.
- **Modern Android**: Kotlin, Jetpack Compose and Material 3.

## Tech stack

| Area | Library |
|---|---|
| UI | Jetpack Compose, Material 3 |
| Dependency injection | Hilt (KSP) |
| Storage | Room, DataStore |
| Async | Kotlin Coroutines, Flow |
| Assistant integration | AndroidX App Functions (planned) |
| Tests | JUnit 4, Robolectric, MockK, AssertK, Turbine |

## Requirements

- Android 13 (API 33) or newer. App Functions need Android 14 or newer with the App Functions extensions available, and are switched off elsewhere.
- Android Studio with JDK 17 or newer.

## Build and test

    ./gradlew assembleDebug      # build a debug APK
    ./gradlew testDebugUnitTest  # run unit tests
    ./gradlew build              # compile, test and lint everything

## Screenshots

Screenshots will be added once there is UI.

## Contributing

See [CLAUDE.md](CLAUDE.md) for the project layout, data rules, naming rules and pull request conventions.
