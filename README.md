# BULLX Android Console

A native multilingual Android companion for the BULLX multichain read-only monitoring stack.

## Android app

- Application ID: `io.bullx.console.v18` (side-by-side install; the older package is preserved)
- Version: `1.8.0` (versionCode 15)
- Minimum Android version: Android 8.0 / API 26
- Compile SDK: Android 37.1 (minor API 1); target SDK: Android 36
- UI: Kotlin + Jetpack Compose
- Languages: Persian, English, Russian, and Simplified Chinese, selectable in Settings
- Customer license storage: Android Keystore, AES/GCM
- Activation: one-time activation code per device; first redemption binds the license to that device for 30 days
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
2. Bind Workers AI as `AI` and the D1 database `bullx-license-store` as `DB`; store the SHA-256 hash of the operator-only bearer key in the private D1 `admin_access` table. The plaintext admin key is not a Worker binding or public file.
3. Buyers contact [@teltel on Telegram](https://t.me/teltel), agree payment with the operator at the fixed monthly price of **100 USDT on TRON (TRC20) for 30 days per device**, then receive a personal `BX1_...` activation code.
4. Enter the code in Settings. The server validates it and binds it to the installation's device ID; codes can expire, be revoked, and be reset by the operator.
5. Buyers may either enter a one-time `BX1_...` code or pay exactly 100 USDT to the fixed TRON-TRC20 wallet, submit the TXID for automatic solidified-receipt verification, and receive a device-bound 30-day code. TXIDs are unique and cannot be reused. Codes are retained encrypted locally with Android Keystore. The admin credential and database are never included in the APK.
6. To analyze scanner output, import a JSON report produced by the BULLX Node scanner.

## Security and capability boundaries

This public repository contains no private key, seed phrase, wallet access token, or personal profit-recipient address. Do not commit secrets here.

The Android app reads health and service status and can send a limited report summary to the configured AI API. It does **not** hold wallets, sign transactions, submit swaps, withdraw assets, or run the Node scanner remotely. The APK built by CI is a debug-signed sideload/test package; Google Play publication requires a separate private release-signing key and release build configuration.


## Finance and wallet (Android 1.7.0)

- Aave V3 flash-loan capacity is read live from reserve configuration and the aToken's available underlying balance; the planner enforces a USD 100 minimum and shows the current maximum per eligible asset.
- EVM private keys are validated and encrypted locally with a dedicated Android Keystore AES-GCM key. The key is never sent to the Worker or GitHub. The derived address is displayed and native gas balance is read from public RPC endpoints.
- This release does not submit a flash loan or transaction. A dedicated, audited Flash Loan Receiver contract and deployed executor integration are still required before funds can be borrowed or profit can be automatically forwarded.


## Paid access operations

- The app does not collect card details or process payments. Payment terms are arranged manually in the Telegram conversation with `@teltel`.
- To issue a 30-day key, send `POST /api/admin/licenses/new` with `Authorization: Bearer <BULLX_ADMIN_SECRET>` and JSON `{\"days\":30,\"plan\":\"monthly\",\"label\":\"buyer\"}`. The response contains the plaintext activation code once; deliver it privately to the buyer.
- `POST /api/admin/licenses/revoke` with `{\"licenseId\":\"...\"}` revokes a license. `POST /api/admin/licenses/reset-device` with the same body unbinds a buyer's device after a verified device change. `GET /api/admin/licenses` lists metadata only; hashes and plaintext keys are never returned.
- Keep `BULLX_ADMIN_SECRET` private. Never put it in the Android app, website JavaScript, GitHub, a public README, or Telegram messages to customers.


## Multi-protocol borrowability checks (1.5.1)

- Aave V3: reads reserve borrowing/flash-loan flags, pause/freeze state, collateral LTV configuration, and available underlying liquidity.
- Morpho Blue: public Read API market discovery by loan token and collateral token, plus current immediate market liquidity and separately reported reallocatable liquidity.
- Euler V2: EVK vault discovery by underlying debt asset; checks vault visibility, current cash, borrow cap, and vault-level borrow availability.
- Compound III: Comet markets are registered for Ethereum, Arbitrum, Base, Optimism and Polygon, but live checks are intentionally gated until a dedicated RPC binding is configured for the selected chain (`COMPOUND_RPC_ETHEREUM`, `COMPOUND_RPC_ARBITRUM`, `COMPOUND_RPC_BASE`, `COMPOUND_RPC_OPTIMISM`, or `COMPOUND_RPC_POLYGON`). When enabled, only the Comet base asset is borrowable; listed collateral assets are reported separately.
- Coverage is chain-scoped: Aave V3 is checked on the configured six EVM networks; Morpho Blue is checked on Ethereum, Arbitrum, Base, Optimism and Polygon; Euler V2 on Ethereum, Arbitrum, Base and BNB Chain. Compound III requires the dedicated per-chain RPC binding above. Symbols resolve from the configured chain token list or Euler's index; for other or newly listed assets, enter the exact chain-specific ERC-20 contract address. It does not claim coverage of every token or every DeFi market globally.
- Results are read-only capability and liquidity indicators. They do not prove a specific wallet can borrow: collateral value, LTV, health factor, user-level restrictions, caps, oracle status, fees, gas and transaction simulation still apply.

- The Morpho collateral flag means a listed market has a positive LLTV; it does not mean the user's position is liquid or that the market has enough immediately available loan liquidity. Morpho loan liquidity and reallocatable liquidity are reported separately.


### TRON USDT payment

- Network: TRON mainnet, TRC20 only.
- Asset: official USDT contract `TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t` (6 decimals).
- Receiver: `TTSUzPQ5z17KPk9pPHrWUHFu4cJTo62W1m`.
- Amount: exactly 100 USDT for 30 days on one device.
- The API checks the solidified TRON receipt, transfer event contract, recipient, amount and execution status. Each transaction hash can activate only one license.
- If automatic verification is unavailable or still pending, send the TXID and device ID to `@teltel` for manual assistance. Wait for the app's success message before assuming activation.
