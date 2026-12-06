# Expense Tracker (Android)

A modern Material 3 Android personal finance application built with **Kotlin** and **Jetpack Compose** for tracking monthly income, daily expenses, categories, and service breakdowns—with **Google Sign-In** and real-time **Firebase Cloud Firestore** backup & multi-device sync.

## Features

- **Monthly Income & Budget Overview**: Track monthly income, total spending, pending vs. paid totals, and remaining balance with quick month-by-month switching.
- **Daily Expense Timeline**: Add, edit, delete, search, and filter expenses by payment status (`All`, `Pending`, `Paid`) or category, grouped cleanly by date.
- **Custom Categories & Services**: Create and toggle custom categories (with icons and colors) and nested services/subcategories from the Settings tab.
- **Live Category Tracking**: Visual category-wise expense breakdowns and quick payment status management.
- **Google Sign-In & Cloud Sync**: Sign in with a Google account using Android Credential Manager to sync data across devices in real time via Cloud Firestore, including automatic one-time migration of existing local Room data on first login.
- **Smooth Flat-Card Dark UI**: Designed with clean Material 3 dark surfaces and background-computed UI state for responsive scrolling.

## Tech Stack

- **Language & UI**: Kotlin 2.2, Jetpack Compose, Material Design 3
- **Architecture**: MVVM with `ViewModel`, Kotlin Coroutines, and `StateFlow`
- **Authentication**: Firebase Authentication + AndroidX Credential Manager (`GetSignInWithGoogleOption`)
- **Cloud Database**: Firebase Cloud Firestore with user-scoped `firestore.rules`
- **Local Cache / Migration**: Room Database (migrated to Firestore on first sign-in)
- **Build & Tooling**: Gradle Kotlin DSL, Android Gradle Plugin 9.1, KSP, Secrets Gradle Plugin

## Security & Public Repository Hygiene

- Secret files (`.env`, `local.properties`) and signing keys (`*.keystore`, `*.jks`, `debug.keystore`) are excluded via `.gitignore`.
- Compiled outputs (`.build-outputs/`, `*.apk`, `*.aab`, `/build`) are ignored so the repository remains lightweight.
- `app/google-services.json` contains standard Firebase client identifiers (not private admin keys). User data privacy is enforced server-side by `firestore.rules`, which restricts every read and write to the authenticated user (`request.auth.uid == userId`).

## Getting Started (Local Build)

1. **Clone the repository**
   ```bash
   git clone https://github.com/<your-username>/<your-repo-name>.git
   cd <your-repo-name>
   ```
2. **Open in Android Studio** (Ladybug or newer recommended with JDK 17/21 and Android SDK 36).
3. **Firebase & Google Sign-In Configuration**
   - If you want to connect your own Firebase project, replace `app/google-services.json` with the config downloaded from your Firebase Console, add your debug/release SHA-1 and SHA-256 fingerprints, enable Google Sign-In in Firebase Auth, and deploy `firestore.rules`.
4. **Run Unit Tests**
   ```bash
   ./gradlew :app:testDebugUnitTest --tests com.example.ExampleUnitTest
   ```
5. **Build Debug APK**
   ```bash
   ./gradlew assembleDebug
   ```
