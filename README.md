# BULLX Android Console

A native multilingual Android console for BULLX multichain market analysis and user-confirmed EVM spot swaps.

## Android app

- Application ID: `io.bullx.console.v18` (side-by-side install; the older package is preserved)
- Version: `1.10.0` (versionCode 18)
- Minimum Android version: Android 8.0 / API 26
- Compile SDK: Android 37.1 (minor API 1); target SDK: Android 36
- UI: Kotlin + Jetpack Compose
- Languages: Persian, English, Russian, and Simplified Chinese, selectable in Settings
- Customer license storage: Android Keystore, AES/GCM
- Activation: one-time activation code per device; first redemption binds the license to that device for 30 days
- Network transport: HTTPS only; redirects are not followed for API calls

The Android Finance screen includes a multi-provider flash liquidity directory for Aave V3, Aave GHO FlashMinter, Morpho Blue, DODO V2, SparkLend, Curve crvUSD FlashLender, and configured Uniswap V3 / PancakeSwap V3 flash pools. This is a market-discovery view only; it does not submit flash loans. Coverage is limited to the configured chains, tokens and indexed sources.

The app provides a multichain health dashboard, live V3 quotes, local JSON scan-report import, cloud AI analysis, and user-confirmed ERC-20 spot swaps signed locally on the Android device.

## Build APK with GitHub Actions

Every push to `main` that changes `android/**`, `cloudflare/**` or the workflow runs the pipeline at `.github/workflows/android-build.yml`.

Main-branch releases are built with a persistent PKCS#12 release key. To stay within Cloudflare's per-secret size limit, the active Worker endpoint reads `BULLX_ANDROID_SIGNING_META`, `BULLX_ANDROID_SIGNING_KEYSTORE_PART_1`, and `BULLX_ANDROID_SIGNING_KEYSTORE_PART_2` (additional numbered parts are supported). The legacy `BULLX_ANDROID_SIGNING_BUNDLE` secret remains as a fallback and should not be removed until a later migration is explicitly verified. The runner receives signing material only after presenting a GitHub Actions OIDC token restricted to this repository's `main` workflow. The signing key is never committed to this repository. Pull-request validation builds a debug APK; main-branch releases use `assembleRelease`, verify package/version/signature, calculate SHA-256, upload the APK and checksum, and publish both as a GitHub Release.

To provision or rotate the signing key, use the trusted-device scripts under `scripts/` and keep `bullx-android-signing-bundle.json` plus the `.p12` file private and backed up offline. The split-secret helper `scripts/prepare_cloudflare_android_signing_parts.py` prints the required Secret names and copies one selected value to the Android clipboard without displaying it. Create the listed Secrets in Cloudflare Dashboard → Workers & Pages → `bullx-ai-console` → Settings → Variables and Secrets. For the current two-part bundle, create `BULLX_ANDROID_SIGNING_META`, `BULLX_ANDROID_SIGNING_KEYSTORE_PART_1`, and `BULLX_ANDROID_SIGNING_KEYSTORE_PART_2`. Never paste secret values into GitHub, chat, logs or source files. Keep the same `.p12` key for every future update and retain a secure offline backup.

## Configure the app

1. Deploy the BULLX website/API to an HTTPS host that serves `/api/health`, `/api/status`, and `/api/ai`.
2. Bind Workers AI as `AI` and the D1 database `bullx-license-store` as `DB`; store the SHA-256 hash of the operator-only bearer key in the private D1 `admin_access` table. The plaintext admin key is not a Worker binding or public file.
3. Each device costs **100 USDT on TRON (TRC20) for 30 days**. In Settings, copy the payment wallet, send the exact amount, paste the TRON transaction hash, then tap **Verify payment & activate**. The Worker verifies the solidified USDT Transfer on-chain and issues a device-bound `BX1_...` activation code. Telegram [@teltel](https://t.me/teltel) is available for support or fallback.
4. Enter the code in Settings. The server validates it and binds it to the installation's device ID; codes can expire, be revoked, and be reset by the operator.
5. The one-time activation code is redeemed once, then retained encrypted locally with Android Keystore for subsequent API calls on that same device. The admin credential and database are never included in the APK.
6. To analyze scanner output, import a JSON report produced by the BULLX Node scanner.

## Security and capability boundaries

This public repository contains no private key, seed phrase, wallet access token, or personal profit-recipient address. Do not commit secrets here.

The Android app can sign and submit exact-input ERC-20 spot swaps through the officially deployed Uniswap V3 SwapRouter02 contracts on the six configured EVM networks. Quotes are fetched again immediately before execution, the exact swap is simulated, slippage is bounded by a user-selected minimum output, and token approval is limited to the exact input amount. Signing uses the optional EVM key from Android Keystore-backed local storage; the key is never sent to the Worker. Each swap requires a separate explicit confirmation. The app does **not** execute flash loans or automated arbitrage: those require a separate deployed and audited Flash Loan Receiver/Executor. It also does not withdraw or forward profits automatically. Blockchain consensus makes on-chain state independently verifiable; it does not by itself guarantee the security of the app, website, wallet or smart contracts.


## Activation and first-use guidance (Android 1.9.0)

- The saved license is revalidated with the Worker when the app opens. The active settings page then shows only the Telegram support address and website address.
- The first launch displays a full overview of BULLX, flash loans, the spot-trading workflow, flash-loan limits and security model. Each tab also has a one-time explanatory dialog with an **I understand** confirmation.
- The app keeps the same application ID and uses the persistent release signing key configured through the OIDC-protected Worker endpoint. Proper in-place updates therefore retain SharedPreferences, Android Keystore entries and the device ID.
- Earlier APKs were built with runner-generated debug certificates. Android cannot install the first persistent-key release over an APK signed by a different certificate. This is a one-time signing transition: an existing installation may need removal before installing the first persistent-key APK. Since uninstalling removes local encrypted preferences and the install ID, an affected device-bound license may need a support reset through `@teltel`. After this transition, future releases must keep the same `.p12` key.

## Finance, wallet and spot trading (Android 1.9.0)

- Aave V3 flash-loan capacity is read live from reserve configuration and the aToken's available underlying balance; the planner enforces a USD 100 minimum and shows the current maximum per eligible asset.
- EVM private keys are validated and encrypted locally with a dedicated Android Keystore AES-GCM key. The key is never sent to the Worker or GitHub. The derived address is displayed and native gas balance is read from public RPC endpoints.
- Direct spot swaps support the configured token list on BNB Chain, Ethereum, Polygon, Arbitrum, Optimism and Base. The app requests Uniswap V3 Quoter V2 quotes, applies 0.1–3.0% slippage bounds, simulates calldata, uses exact-amount approvals and waits for transaction receipts.
- A quote is not a guarantee of execution or profit. Gas costs, price movement, pool liquidity, token behavior, RPC quality and MEV can change the outcome. The user must verify token addresses and review every transaction confirmation.
- Flash Loan execution and automated cross-DEX arbitrage remain unavailable until a dedicated Receiver/Executor is implemented, independently audited, deployed and verified on each target network. This limitation does not disable the separate user-confirmed spot-swap feature.


## Paid access operations

- The app does not collect card details or process payments. Payment can be verified automatically after the buyer submits a TRON TXID; the Worker checks a solidified USDT TRC20 Transfer to the configured wallet and issues a device-bound activation code. Telegram support remains available at `@teltel`.
- To issue a 30-day key, send `POST /api/admin/licenses/new` with `Authorization: Bearer <BULLX_ADMIN_SECRET>` and JSON `{\"days\":30,\"plan\":\"monthly\",\"label\":\"buyer\"}`. This endpoint is for exceptional manually verified cases only; automatic TRON payments are handled by `POST /api/payments/verify`.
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
