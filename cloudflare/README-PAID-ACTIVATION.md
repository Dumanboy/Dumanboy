# BULLX Paid Activation (Cloudflare Worker)

The public Android app never contains a shared API secret. Every buyer receives a unique activation code from the operator after paying the fixed monthly price of **100 USDT on TRON (TRC20) for 30 days** through the payment method agreed with [@teltel](https://t.me/teltel).

## Bindings and secrets

- `AI`: Workers AI binding.
- `DB`: D1 database `bullx-license-store`.
- `BULLX_ADMIN_SECRET`: operator-only bearer credential. Only its SHA-256 hash is stored in the private D1 `admin_access` table; the plaintext value is never a Worker binding or public file.

The production D1 database is EU-jurisdiction. Schema: `migrations/0001_license_schema.sql`. It includes an `admin_access` table containing the administrator bearer hash.

## Issue a customer activation code

After payment is confirmed in Telegram, the operator sends a request to:

```bash
curl -sS -X POST "https://bullx-ai-console.bullx-console.workers.dev/api/admin/licenses/new" \
  -H "Authorization: Bearer $BULLX_ADMIN_SECRET" \
  -H "Content-Type: application/json" \
  -d '{"days":30,"plan":"monthly","label":"telegram-buyer"}'
```

The returned `licenseKey` is shown only once. Send it privately to the buyer. `days` defaults to 30; allowed range is 1–3650. Use 0 only for a non-expiring plan.

## List, revoke, and reset

- `GET /api/admin/licenses` lists metadata (never plaintext codes).
- `POST /api/admin/licenses/revoke` with `{"licenseId":"..."}` disables a code immediately.
- `POST /api/admin/licenses/reset-device` with `{"licenseId":"..."}` clears the one-device binding after verifying a phone change.

All admin routes require `Authorization: Bearer <BULLX_ADMIN_SECRET>`.

## Customer flow

1. App displays the contact button to open `https://t.me/teltel` with the installation ID in a prefilled message.
2. Operator confirms price/payment manually and issues a unique license.
3. Buyer enters the `BX1_...` code in app Settings.
4. The Worker hashes the code with SHA-256, checks expiry/revocation, binds the first device ID, and authorizes AI/scan endpoints.
5. The Android app keeps the license encrypted using Android Keystore AES/GCM.

No payment provider or automated payment verification is integrated in this version. Device ID is a pseudonymous installation identifier, not a wallet key. User wallet private keys must never be sent to Telegram or the Worker.


## Automatic TRON USDT payment

- Network: TRON mainnet, TRC20.
- Token contract: `TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t` (official Tether TRC20 USDT).
- Exact amount: `100000000` base units = 100 USDT (6 token decimals).
- Recipient: `TTSUzPQ5z17KPk9pPHrWUHFu4cJTo62W1m`.
- Endpoint: `POST /api/payments/verify`, header `x-bullx-device-id`, JSON `{\"transactionId\":\"<64-hex-txid>\"}`.
- The Worker checks `GET /v1/transactions/{txid}/events?only_confirmed=true` and `POST /walletsolidity/gettransactioninfobyid`; only a matching solidified successful transfer is accepted.
- Transaction IDs are unique in D1. A transaction cannot issue licenses for multiple devices. The generated activation key is encrypted with `BULLX_PAYMENT_ENCRYPTION_KEY` at rest so same-device retries can recover the same code.
- Payment confirmations are not inferred from screenshots or Telegram messages. Only TRON chain data can issue the license automatically.
