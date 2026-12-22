# BULLX automatic TRON USDT payment

## Customer flow

1. The Android app creates a payment order for **exactly 100 USDT**.
2. The app displays the receiving wallet `TTSUzPQ5z17KPk9pPHrWUHFu4cJTo62W1m` and the network **TRON / TRC20 only**.
3. The customer sends exactly 100 USDT TRC20 and pastes the 64-character transaction ID (TXID) into the app.
4. The Worker queries the TRON SolidityNode receipt endpoint. It accepts only a solidified receipt with successful contract execution and a USDT Transfer event whose token contract, recipient, amount, order timestamp and order ID all match.
5. The Worker records the TXID in the unique `payment_orders.tx_hash` column and issues a 30-day `BX1_` license pre-bound to the order's device ID.
6. The app immediately activates the code and stores it encrypted with Android Keystore.

## Verification details

- Network: TRON mainnet.
- Token: official USDT TRC20 contract `TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t`.
- Recipient: `TTSUzPQ5z17KPk9pPHrWUHFu4cJTo62W1m`.
- Amount: exactly 100 USDT (6 decimals; 100000000 base units).
- Confirmation: `POST /walletsolidity/gettransactioninfobyid` must return the transaction in a solidified block and `receipt.result === SUCCESS`.
- Event: ERC-20/TRC-20 `Transfer(address,address,uint256)` log must match the official USDT contract, recipient and amount.
- Replay protection: `payment_orders.tx_hash` is UNIQUE and the order changes from pending to paid in a D1 batch together with license creation.
- Order expiry: 60 minutes. The app can create another order if it expires.
- The API key is bound to the first and only Android device ID. It is not a wallet private key.

## API endpoints

- `POST /api/payments/order` JSON: `{"deviceId":"<32 hex chars>"}`
- `POST /api/payments/verify` JSON: `{"orderId":"...","deviceId":"...","txHash":"<64 hex chars>"}`

Both endpoints are public customer routes but validate the device ID, order ownership, order expiry, on-chain receipt, token contract, recipient, amount and unique TXID. Rate limiting is applied by client IP.

## TronGrid quota

The Worker uses `TRONGRID_API_KEY` as an optional Cloudflare Worker secret. Without a key, TronGrid applies the public rate limits; for public sale volume, create a production key in the TronGrid console and set it as a Worker secret. The key is server-only and must never be embedded in the APK.

## Customer fallback

The app also provides a Telegram deep link to [@teltel](https://t.me/teltel) containing the device ID, order ID and entered TXID. Telegram fallback is for support; it does not bypass on-chain verification or automatically grant a license.
