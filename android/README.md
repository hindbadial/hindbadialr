# Hind Acc 10.0 — Native Android (Kotlin + Jetpack Compose)

This `/android/` folder is a complete, standalone Android Studio project built with **Kotlin 2.0**, **Jetpack Compose (Material 3)**, **OkHttp**, **Coroutines**, and Android's native **`PdfDocument`** API for A4 PDF ledger exports. It matches the web app's exact UI flow, Dr/Cr badge colors, Indian comma formatting, FY date rules, and `https://a.dnk.co.in/api.php` backend contract.

## Requirements

- **Android Studio Ladybug (2024.2+)** or newer
- **JDK 17** (bundled with Android Studio)
- **Android SDK 35** (installed via Android Studio SDK Manager)

## Build Your APK

1. Copy the `/android/` folder to your computer.
2. Open **Android Studio → Open → select the `android` folder**.
3. Wait for Gradle Sync to finish.
4. Click **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. Your APK will be created at:
   `android/app/build/outputs/apk/debug/app-debug.apk`

For a signed release APK, use **Build → Generate Signed Bundle / APK**.

## Features Included

- **Live API (`https://a.dnk.co.in/api.php`) & Preview Mode** toggle (demo login: `Shree Ganesh Traders` / `1234`).
- **In-memory Bearer token** authentication (`Authorization: Bearer <token>`), HTTPS-only networking (`usesCleartextTraffic="false"`).
- **Light / Dark theme** and **S / M / L / XL text scaling** saved in `SharedPreferences`.
- **Add Voucher** with `1–5` types (Sale locked to Dr, Purchase locked to Cr) and `transdate >= fystart` enforced on both the `DatePicker` and before submit.
- **Accounts CRUD** with live search, Add/Edit/Delete dialogs, opening balances, and Dr/Cr toggles.
- **Financial Reports**: Account Ledger (running balance switch, locked `isopening = 1` rows, New/Edit/Delete icons, closing balance pill, bottom-left A4 PDF share/save button), Receivable, and Payables.
- **Floating icon-only back button** at the bottom-right corner on all screens after login.
