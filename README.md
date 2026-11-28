# Expense

Android expense tracker built with Kotlin, Jetpack Compose, Room, and MVVM.

## Features

- Offline-first expense tracking (no backend, no ads, no analytics)
- Add/edit/delete expenses with amount (INR paise), description, category, payment method, and date
- Home dashboard with monthly total, transaction count, category overview, and recent transactions
- History with date grouping, search, month/category/payment filters, and sort
- Reports with monthly summary, category/payment breakdowns, daily trend, month comparison
- A4 PDF monthly report (preview/share/save), with repeated table headers and page breaks
- CSV export (all transactions / month report context)
- Local JSON backup and restore via Storage Access Framework
- Category and payment method management

## Build

Requirements: Android SDK (API 34), JDK 17.

```bash
cd ~/Random/Expense
# configure SDK path in local.properties if needed
gradle :app:assembleDebug
```

Debug APK output:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Notes

- Monetary values are stored as paise (`Long`) to avoid floating-point errors.
- Room schema is exported to `app/schemas/`.
- Backup format: versioned `expense-backup` JSON.
