# BULLX Android Console

A native Persian RTL Android companion for the BULLX multichain read-only monitoring stack.

## Android app

- Application ID: `io.bullx.console`
- Version: `1.4.0` (versionCode 6)
- Minimum Android version: Android 8.0 / API 26
- Compile SDK: Android 37.1 (minor API 1); target SDK: Android 36
- UI: Kotlin + Jetpack Compose
- Access-code storage: Android Keystore, AES/GCM
- Network transport: HTTPS only; redirects are not followed for API calls

The app provides a multichain health dashboard, RPC status details, local JSON scan-report import, and a cloud AI chat client for the existing BULLX website API.

## Build APK with GitHub Actions

Every push to `main` that changes `android/**` runs the workflow at `.github/workflows/android-build.yml`. You can also run it manually from the repository's **Actions** tab.

The workflow installs JDK 17, Gradle 9.8.1 and Android SDK Platform 37.1 / Build Tools 36.0.0, builds `assembleDebug`, verifies the package metadata and APK signature, computes SHA-256, and uploads:
- `app-debug.apk`
- `app-debug.apk.sha256`

The same files are attached to a public GitHub Release after a successful build on `main`.

## Configure the app

1. Deploy the BULLX website/API to an HTTPS host that serves `/api/health`, `/api/status`, and `/api/ai`.
2. Set the Workers AI binding named `AI` and secret named `BULLX_ACCESS_CODE` on that server.
3. In the app, enter the HTTPS base URL and the private access code (at least 24 characters). The app encrypts the code in Android Keystore.
4. To analyze scanner output, import a JSON report produced by the BULLX Node scanner.

## Security and capability boundaries

This public repository contains no private key, seed phrase, wallet access token, or personal profit-recipient address. Do not commit secrets here.

The Android app reads health and service status and can send a limited report summary to the configured AI API. It does **not** hold wallets, sign transactions, submit swaps, withdraw assets, or run the Node scanner remotely. The APK built by CI is a debug-signed sideload/test package; Google Play publication requires a separate private release-signing key and release build configuration.


## Finance and wallet (Android 1.4.0)

- Aave V3 flash-loan capacity is read live from reserve configuration and the aToken's available underlying balance; the planner enforces a USD 100 minimum and shows the current maximum per eligible asset.
- EVM private keys are validated and encrypted locally with a dedicated Android Keystore AES-GCM key. The key is never sent to the Worker or GitHub. The derived address is displayed and native gas balance is read from public RPC endpoints.
- This release does not submit a flash loan or transaction. A dedicated, audited Flash Loan Receiver contract and deployed executor integration are still required before funds can be borrowed or profit can be automatically forwarded.
