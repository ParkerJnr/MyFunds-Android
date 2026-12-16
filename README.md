# MyFunds Android

A native Android rebuild of MyFunds, built with Kotlin and Jetpack Compose.

## Stack
- Kotlin
- Jetpack Compose + Material 3
- Supabase Auth and Postgres for cloud accounts
- Room for local/offline data (planned)

## Project status
The native foundation is being built independently from the MyFunds website. The website remains unchanged.

## Features planned
- Overview dashboard and spending summaries
- Transactions (income and expenses)
- Budgets and category limits
- Savings goals
- Reports and spending charts
- Supabase registration, sign-in and cloud sync
- Guest mode with local persistence
- Offline-first data handling

## Build
Open this project in Android Studio and allow Gradle to sync. The GitHub Actions workflow will also build a debug APK on pushes and pull requests.
