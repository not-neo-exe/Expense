# Expense

Expense is an offline Android app for recording daily personal spending and generating clear monthly reports that are easy to review or transfer to paper.

## Highlights

- **Fast daily entry** - amount, description, category, payment method, and a date that defaults to today.
- **Dashboard** - current month total, transaction count, daily average, category overview, and recent transactions.
- **History** - date-grouped transactions with search, month/category/payment filters, sorting, edit, and delete.
- **Reports** - monthly totals, category and payment breakdowns, daily trend, and previous-month comparison.
- **Paper-friendly PDF** - A4 monthly report with summary, category/payment totals, full transaction table, repeated headers, and grand total.
- **CSV export** - export transactions for spreadsheet use.
- **Local backup/restore** - versioned JSON backup via Android Storage Access Framework.
- **Private by default** - fully offline; no accounts, ads, analytics, or unnecessary internet permissions.

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3
- **Architecture**: MVVM
- **Database**: Room (SQLite)
- **Async**: Kotlin Coroutines + Flow
- **Navigation**: Navigation Compose
- **Build**: Gradle Kotlin DSL

## Project Structure

```text
app/
  src/main/java/com/expense/app/
    backup/        Backup/restore models and manager
    data/          Room database, DAOs, entities, preferences, repositories
    di/            Manual dependency container
    domain/        Domain models, repository interfaces, money/date utilities
    export/        CSV export
    pdf/           PDF report generation, pagination, preview/files
    ui/            Compose screens, components, theme, navigation, ViewModels
    util/          Document/file helpers
  src/main/res/    Android resources
  schemas/         Exported Room schemas
```

## Requirements

- **JDK**: 17
- **Android SDK**: Platform/API 34 installed
- **Android Studio** (recommended) or a command-line Gradle installation
- **Minimum device/AVD**: Android 8.0 (API 26)

## Installation

### Option 1: Normal way (download APK)

1. Go to the [Releases](https://github.com/not-neo-exe/Expense/releases/latest) page.
2. Download the latest `Expense-v*.apk` asset.
3. On your Android device, open the APK and install it.  
   You may need to allow installs from your browser or file manager (Android 8.0+ required).

### Option 2: Build from source (developer way)

#### 1. Clone the repository

```bash
git clone https://github.com/not-neo-exe/Expense.git
cd Expense
```

#### 2. Configure the Android SDK

Create a `local.properties` file in the project root (this file is ignored by git):

```properties
sdk.dir=/path/to/your/android-sdk
```

Alternatively, set the `ANDROID_HOME` or `ANDROID_SDK_ROOT` environment variable to your Android SDK location.

#### 3. Build the debug APK

If you have a Gradle installation available:

```bash
gradle :app:assembleDebug
```

You can also open the project in Android Studio and let it sync/build using the IDE-managed Gradle setup.

The debug APK will be generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

#### 4. Install on a device or emulator

With a device/emulator connected and `adb` available:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Running Tests

Unit tests are located under `app/src/test/`.

```bash
gradle :app:testDebugUnitTest
```

> Note: Running tests requires the test dependencies to be available in your Gradle cache/environment.

## Data & Privacy

- All data is stored locally on-device in Room/SQLite.
- No internet permission is required for core functionality.
- Money is stored internally as paise (`Long`) to avoid floating-point errors.
- Category removal preserves historical expense snapshots so reports remain accurate.
- Backups are versioned JSON files and are validated before restore.

## Reports

- **PDF**: Generates an A4 monthly report suitable for printing, including a complete transaction table and grand total.
- **CSV**: Exports transaction data with safe escaping for spreadsheet compatibility.

## AI Disclaimer

AI tools were used during the development of this project. All generated code and content should be reviewed before use in production or critical contexts.

## License

This project is licensed under the [GNU General Public License v3.0](LICENSE).
