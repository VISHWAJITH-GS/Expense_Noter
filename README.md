# Expense Noter

Expense Noter is an Android application built with Kotlin and Jetpack Compose to help users track their expenses, manage multiple bank accounts, and keep a tab on loans and EMIs. It offers a sleek and modern UI based on Material 3 guidelines.

## Features

- **Dashboard**: Get a quick overview of your financial health, transactions, bank accounts, and loans.
- **Expense Tracking**: Add, view, and manage daily transactions.
- **Bank Account Management**: Track multiple bank accounts and their balances.
- **Loan & EMI Management**: Keep records of your loans. The app includes background workers to process EMIs automatically.
- **CSV Data Storage**: Instead of a traditional database, all data is efficiently stored in CSV format, ensuring portability.
- **Import/Export Data**: Easily import or export your financial data (CSV format).
- **Custom Storage**: Choose a custom storage location for your expense data.
- **Background Workers**: Uses `WorkManager` for handling EMI deductions (`EMIWorker`) and user reminders (`ReminderWorker`).

## Tech Stack

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose (Material 3)
- **Architecture**: MVVM (Model-View-ViewModel)
- **Asynchronous Processing**: Coroutines
- **Background Tasks**: Android WorkManager
- **Preferences**: Jetpack DataStore

## Project Structure

- `data/`: Contains CSV Managers (`CSVManager`, `AccountsCSVManager`, `LoansCSVManager`) handling the persistence of data in CSV format, and `SettingsDataStore` for app preferences.
- `model/`: Data classes representing the app's entities (`BankAccount`, `Loan`, `Transaction`, `LoanType`, `ViewRange`).
- `ui/`: Jetpack Compose screens (`DashboardScreen`, `SettingsScreen`) and dialogs (`EntryDialog`). The `ExpenseViewModel` resides here to manage UI state and business logic.
- `worker/`: Background tasks handled via `WorkManager` (`EMIWorker`, `ReminderWorker`).
- `widget/`: Contains components related to app widgets (if any).

## Workflow of the App

1. **Initialization**: When the user opens the app, `MainActivity` initializes the `ExpenseViewModel`. The ViewModel interacts with the `SettingsDataStore` and CSV managers to load the existing data into memory.
2. **Dashboard Screen (Default)**: 
   - The user is greeted by the Dashboard. Here, they can view a summary of their transactions.
   - They can use floating action buttons or dialogs (`EntryDialog`) to add a new transaction, a bank account, or a loan.
   - Any modification updates the State in the `ExpenseViewModel`, which immediately persists the change into the respective CSV file via the data layer.
3. **Settings Screen**:
   - The user can navigate to Settings to manage app preferences.
   - Includes data management options like Importing a CSV file, Exporting current data to a CSV, setting a Custom Storage directory, or clearing all data.
   - Interactions use `ActivityResultContracts` to request file access/creation permissions.
4. **Background Operations**:
   - The app utilizes `WorkManager` to silently run in the background. `EMIWorker` checks and processes scheduled Equated Monthly Installments, and `ReminderWorker` triggers notifications for the user.

## Requirements

- Minimum SDK: 24 (Android 7.0 Nougat)
- Target SDK: 36
- Java 11
