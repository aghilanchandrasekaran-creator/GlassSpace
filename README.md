# GlassSpace

GlassSpace is a minimalist, widget-first tasks and daily habit tracker app for Android. It combines a frosted glass interface with sticky-note accent themes, fast capture, a built-in streak calendar, and separate resizable home-screen widgets for checking off tasks and habits without opening the app.

> Status: early-stage local-first project

## Why GlassSpace?

Most productivity apps make you open the full app for small updates. GlassSpace is designed for quick actions:

- Add a task from the app, the home-screen widget, or the quick-add overlay.
- Check off a task directly from the widget.
- Tap a task in the widget to edit it.
- Keep the interface calm, compact, and visually focused.

## Features

- Separate **Tasks** and **Habits** sections with independent home-screen widgets powered by Jetpack Glance.
- Create, edit, tag, filter, complete, delete (with Undo), and clear completed tasks.
- Track daily habits with a built-in streak bar, monthly calendar (Green fill, Crossed out, or Both), and live midnight rollover across time zones and DST changes.
- Built-in daily habit reminders with a frosted-glass wheel time picker, notification channel, snooze/mark-done actions, and reboot/time-change rescheduling.
- Local offline storage using Room (v4 with non-destructive migrations) and atomic toggle transactions.
- Quick-add and quick-edit overlays above the home screen with draft preservation across rotation.
- Dark and Light appearance modes, live widget transparency preview, corner sharpness, strikeout styles, haptics, subtle chimes, and independent confetti celebrations.
- Ten accent themes with synced adaptive launcher icons:
  - Amber Sticky
  - Obsidian
  - Sage Mint
  - Lavender
  - Coral Note
  - Sky Frost
  - Crimson
  - Tangerine
  - Aqua Teal
  - Orchid
- Persistent preferences using DataStore with graceful I/O error recovery.

## Screenshots

Screenshots will be added here as the UI stabilizes.

## Requirements

- Android 7.0 or newer (API 24+).
- Android Studio with the Android SDK configured.
- Android SDK 36 for the current project configuration.
- A Java runtime supported by the Android Gradle Plugin version used by this project.

The current project uses Gradle 9.3.1 through the Gradle wrapper.

## Build and run

Clone the repository:

```bash
git clone https://github.com/aghilanchandrasekaran-creator/GlassNote.git
cd GlassNote
```

Run the unit and Robolectric tests:

```bash
./gradlew testDebugUnitTest
```

Build a debug APK:

```bash
./gradlew assembleDebug
```

The generated APK will be placed under:

```text
app/build/outputs/apk/debug/
```

Note: The repository currently provides the Unix `gradlew` wrapper. On Windows, run commands through Git Bash or WSL, or run `gradle wrapper` to generate `gradlew.bat`.

## Add the widgets

1. Install and open GlassSpace.
2. Long-press an empty area of the Android home screen.
3. Choose **Widgets**.
4. Find **Tasks** or **Habits** under **GlassSpace**.
5. Drag it to the home screen and resize it as needed.

The app also includes a **Pin Widget** action on both the Tasks and Habits screens where the launcher supports Android's widget-pinning API.

## Architecture

GlassSpace is a native Kotlin Android app built with Jetpack Compose.

```text
Compose screens (Tasks / Habits)
      ↓
TaskViewModel / HabitViewModel
      ↓
TaskRepository / HabitRepository
   ↙        ↘
Room       DataStore
database   preferences
      ↓
Jetpack Glance widgets + AlarmManager reminders/midnight refresh
```

Important modules:

- `app/src/main/java/com/example/ui/screens` — Tasks and Habits Compose screens.
- `app/src/main/java/com/example/ui/quickadd` — quick-add and quick-edit overlay.
- `app/src/main/java/com/example/ui/celebration` — home-screen celebration overlay.
- `app/src/main/java/com/example/data/local` — Room entities, atomic DAOs, migrations, and DataStore preferences.
- `app/src/main/java/com/example/data/repository` — task/habit repositories and coalesced widget sync.
- `app/src/main/java/com/example/reminder` — daily habit alarm scheduling, actions, and boot/time-change rescheduling.
- `app/src/main/java/com/example/widget` — Tasks & Habits Jetpack Glance widgets and midnight refresh receiver.

## Privacy and data

GlassSpace is strictly local-first with no `INTERNET` permission, no analytics, and no cloud sync. Cloud and device-transfer backups are disabled (`android:allowBackup="false"`) and database/DataStore paths are excluded in the backup XML rules so personal tasks and habits are not backed up in plaintext.

The project does not currently include an encrypted export/import workflow.

## Current limitations

- No cross-device synchronization or account login.
- No task due dates or recurring tasks (daily reminders apply to Habits).
- No manual drag-to-reorder for tasks or habits.
- No JSON/CSV export and import.
- No published Play Store release yet.

## Roadmap

1. Add undo support for clearing completed tasks and habit deletion.
2. Add encrypted local export/import.
3. Add due dates and recurring tasks.
4. Expand accessibility, localization, and large-font support.
5. Add signed release publishing documentation and changelogs.

## Contributing

Contributions are welcome. Before opening a pull request:

1. Keep the widgets fast and easy to use.
2. Add or update Robolectric tests for behavior changes.
3. Verify both compact and expanded widget sizes.
4. Run `./gradlew testDebugUnitTest` locally.
5. Explain user-facing changes in the pull request description.

## License

No license file has been added yet. Until a license is included, the repository's code should not be assumed to be available for unrestricted reuse.
