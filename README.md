# EduVault Android

EduVault is a native Android academic resource management application built with Kotlin and Jetpack Compose. It gives students one place to browse an academic catalog, search study materials, organize personal notes and bookmarks, and keep supported files available offline.

The Android app works from a catalog bundled with the application. An optional FastAPI companion service can provide the catalog over HTTP; the service and its local academic database are included in this repository. This project is separate from the original EduVault website and does not replace or modify it.

## Features

- Browse an R25 Computer Science and Engineering catalog organized by semester, subject, unit, and resource.
- Search academic resources and personal notes.
- Create, edit, pin, tag, and organize personal notes with optional subject and unit associations.
- Bookmark subjects, units, and resources for quick access.
- Download supported resources to app-private storage and track download status and progress.
- Open supported PDFs in the in-app viewer; downloaded PDFs can be viewed offline.
- Track study progress and see recent activity and library items.
- Choose a light, dark, or system theme.
- Use the bundled catalog offline, or optionally sync from the companion API.

## Screenshots

Screenshots are not included yet.

## Technology stack

- Kotlin
- Jetpack Compose and Material 3
- AndroidX Navigation and Lifecycle ViewModel
- Room and DataStore Preferences
- Retrofit, OkHttp, and Gson
- Kotlin Coroutines and Flow
- Gradle Kotlin DSL and a version catalog
- Optional companion service: Python, FastAPI, and SQLite

## Architecture

The Android app follows an MVVM-oriented layered structure:

1. **Presentation:** Compose screens and reusable UI components render state and dispatch user actions.
2. **ViewModels:** expose screen state and coordinate UI actions with repositories.
3. **Repositories:** provide academic catalog, notes, bookmarks, downloads, and library operations.
4. **Data sources:** Room persists the local catalog and user data; DataStore persists app preferences; Retrofit accesses the optional API.
5. **Dependency container:** `AppContainer` constructs the database, network client, preferences store, and repositories.

The catalog is initially loaded from `app/src/main/assets/eduvault_catalog.json` into Room. A successful server sync replaces catalog records while keeping personal notes and bookmarks. The database is defined in `EduVaultDatabase`; its exported Room schema is under `app/schemas/`.

## Database and offline functionality

Room stores semesters, subjects, resources, personal notes, bookmarks, downloads, recent activity, search history, and study progress in the app's private data directory. DataStore stores preferences such as theme, default semester, API base URL, and sync status.

On first launch, the app seeds Room from its bundled catalog, so browsing the catalog does not require the companion service. Notes and bookmarks are local. Downloaded files are stored in app-private storage and can be opened without a network connection. Online sync and fetching resources from their source links require connectivity.

The bundled catalog integrity test checks for 4 semesters, 43 subjects, and 122 resources with valid HTTPS URLs. Treat academic links and catalog contents as supplied data; availability and accuracy of third-party resources are not guaranteed by the app.

## Academic data integration

The optional FastAPI service in `backend/main.py` reads `backend/academic_hub.db` in read-only mode. It exposes:

- `GET /api/v1/health` — service status and catalog counts.
- `GET /api/v1/catalog` — the complete catalog used by Android sync.
- `GET /api/v1/semesters` — semester list.
- `GET /api/v1/semesters/{semester_key}/subjects` — subjects for a semester, with an optional `theory_only` filter.
- `GET /api/v1/subjects/{subject_id}/resources` — resources for a subject.
- `GET /api/v1/search?q={query}` — catalog resource search.

The Android app defaults to `http://10.0.2.2:8000/` for an API running on the development machine when using the standard Android emulator. For a physical device, run the API on a reachable host and set its LAN URL in the app's settings. The Android app's network security configuration supports the local development endpoint; use HTTPS for a deployed service.

To run the companion API from the project root in PowerShell:

```powershell
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r backend\requirements.txt
uvicorn backend.main:app --host 0.0.0.0 --port 8000
```

## Project structure

```text
app/
  schemas/                 Exported Room schema
  src/
    androidTest/           Instrumented Android tests
    main/
      assets/              Bundled offline academic catalog
      java/com/eduvault/
        data/               Room, DataStore, API, and repositories
        di/                 App dependency container
        domain/             Academic and app models
        presentation/       Compose screens, components, navigation, and theme
        utils/              Shared utilities
        viewmodel/          Screen ViewModels
      res/                  Android resources
    test/                   Local JVM unit tests
backend/
  academic_hub.db           SQLite catalog for the optional API
  main.py                   FastAPI service
gradle/
  libs.versions.toml        Central dependency and plugin versions
  wrapper/                  Gradle wrapper files
build.gradle.kts
settings.gradle.kts
gradle.properties
gradlew
gradlew.bat
```

## Requirements

- Android Studio with Android SDK Platform 37 and Android Build Tools 36.0.0 installed.
- JDK 25 (the Gradle daemon toolchain is configured for Adoptium JDK 25).
- Python 3 and `pip` only if you want to run the optional companion API.

## Android Studio setup

1. Clone or download this repository and open its root directory in Android Studio.
2. Allow Android Studio to sync the Gradle project and install any missing Android SDK components.
3. Confirm that Gradle uses a full JDK 25 installation.
4. Select an emulator or Android device with API 26 or newer to run the app. API 37 is needed to run the included connected instrumentation tests as configured.
5. Run the `app` configuration. The app can browse its bundled catalog without starting the optional API.

Do not commit a machine-specific `local.properties` file; Android Studio can generate it for the local SDK installation.

## Build

Run commands from the repository root. On Windows PowerShell:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```

On macOS or Linux:

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Testing

Run the JVM unit tests with:

```powershell
.\gradlew.bat testDebugUnitTest
```

The project also includes Compose UI, Room, and DataStore instrumentation tests. With an API 37 emulator or device connected, run:

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

## APK generation

Build a debug APK with `.\gradlew.bat assembleDebug`; install it on a connected device with `.\gradlew.bat installDebug`. A release variant can be assembled with `.\gradlew.bat assembleRelease`. Configure an appropriate release signing setup locally before distributing a release build, and never commit signing keys or credentials.

## Future improvements

- Add reviewed screenshots and accessibility testing.
- Expand automated coverage for repository and UI behavior.
- Add a documented production deployment and HTTPS configuration for the companion API.
- Define a backup/export path for user-created notes and downloaded content.
- Add a continuous-integration workflow for tests and release artifacts.
