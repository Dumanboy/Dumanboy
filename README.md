# BULLX — public Android build

This repository hosts the public BULLX Android console source archive and its GitHub Actions build pipeline.

- Source archive: `BULLX-ANDROID-PUBLIC-v1.2.1.zip`
- Android app id: `io.bullx.console`
- Version: `1.2.1` (versionCode 4)
- Minimum Android: 8.0 (API 26)

The Actions workflow extracts the source archive, runs the Node.js core and website tests, builds an Android debug APK, verifies its package metadata and APK signature, and uploads the APK plus SHA-256 checksum as an artifact and GitHub Release asset.

**Security:** this is a public repository. Do not commit private keys, seed phrases, real access codes, or personal wallet addresses. Runtime wallet configuration is kept out of this repository. The Android console only uses the project's existing read-only APIs; it does not sign or submit blockchain transactions.
