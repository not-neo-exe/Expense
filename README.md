# Expense

Expense is an offline Android app for recording daily personal spending and generating clear monthly reports that are easy to review or transfer to paper.

## Download APK (Normal way)

The installable APK is available right in the repository root:

- **[Expense-v1.0.0-debug.apk](./Expense-v1.0.0-debug.apk)**

You can also download it from the [Releases](https://github.com/not-neo-exe/Expense/releases/latest) page.

**Install steps:**
1. Download `Expense-v1.0.0-debug.apk`.
2. Open it on your Android device (Android 8.0+).
3. Allow installs from your browser/file manager if prompted.

## Build from Source (Developer way)

All source/build files are in the [`source/`](./source/) directory.

### 1. Clone the repository

```bash
git clone https://github.com/not-neo-exe/Expense.git
cd Expense/source
```

### 2. Configure the Android SDK

Create a `local.properties` file inside `source/` (ignored by git):

```properties
sdk.dir=/path/to/your/android-sdk
```

Alternatively, set `ANDROID_HOME` or `ANDROID_SDK_ROOT`.

### 3. Build the debug APK

```bash
gradle :app:assembleDebug
```

Or open the `source/` directory in Android Studio and let it sync/build.

Output:

```text
source/app/build/outputs/apk/debug/app-debug.apk
```

### 4. Install via ADB

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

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

- Kotlin, Jetpack Compose + Material 3, MVVM
- Room (SQLite), Coroutines + Flow, Navigation Compose
- Gradle Kotlin DSL

## Project Structure

```text
Expense-v1.0.0-debug.apk   # Ready-to-install APK
source/                    # Android project source
  app/
    src/main/java/com/expense/app/
      backup/ data/ di/ domain/ export/ pdf/ ui/ util/
    src/main/res/
    schemas/
  build.gradle.kts
  settings.gradle.kts
  gradle.properties
```

## Running Tests

From `source/`:

```bash
gradle :app:testDebugUnitTest
```

## Data & Privacy

- All data is stored locally on-device in Room/SQLite.
- No internet permission is required for core functionality.
- Money is stored internally as paise (`Long`) to avoid floating-point errors.
- Category removal preserves historical expense snapshots so reports remain accurate.
- Backups are versioned JSON files and are validated before restore.

## AI Disclaimer

AI tools were used during the development of this project.

## License

This project is licensed under the [GNU General Public License v3.0](LICENSE).
