# BULLX Console — Android 1.2.1

## Build

The Android project is in this directory. GitHub Actions builds it on pushes to `main` and on manual dispatch.

Pinned toolchain:
- JDK 17
- Android Gradle Plugin 9.4.1
- Gradle 9.8.1
- Kotlin Compose plugin 2.5.0
- Android SDK Platform 37.1
- Android Build Tools 36.0.0
- Jetpack Compose BOM 2026.12.00

Local build (after installing JDK 17, Gradle 9.8.1 and Android SDK 36):

```bash
cd android
gradle --no-daemon clean :app:assembleDebug
```

The installable debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## App setup

Deploy the BULLX website/API to an HTTPS host providing `/api/health`, `/api/status` and `/api/ai`. Configure a Workers AI binding named `AI` and a server secret named `BULLX_ACCESS_CODE`.

Open Settings in the app and enter the base HTTPS URL and the server access code (minimum 24 characters). The access code is encrypted using Android Keystore with AES/GCM.

## Features

- Persian right-to-left multichain dashboard.
- Live RPC health data from the configured BULLX API.
- Service and AI availability view.
- Local JSON scan-report import (maximum 2 MB).
- AI chat with a bounded report summary.
- HTTPS-only URL validation and no redirect following on API requests.

The app does not keep private keys or seed phrases and does not sign or submit blockchain transactions. The underlying Node scanner does not yet have a cloud execution API, so scanner output is imported as a JSON report.
