#!/usr/bin/env bash
set -euo pipefail

command -v keytool >/dev/null 2>&1 || {
  echo "keytool is missing. In Termux install it with: pkg install openjdk-17"
  exit 1
}
command -v python3 >/dev/null 2>&1 || {
  echo "python3 is required."
  exit 1
}

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SIGNING_DIR="$ROOT/.bullx-release-signing"
KEYSTORE="$SIGNING_DIR/bullx-release.p12"
BUNDLE="$ROOT/bullx-android-signing-bundle.json"
ALIAS="bullx-release"

mkdir -p "$SIGNING_DIR"
chmod 700 "$SIGNING_DIR"

if [[ -e "$KEYSTORE" || -e "$BUNDLE" ]]; then
  echo "A BULLX signing file already exists. Refusing to overwrite it."
  echo "Keep the original key for every future app release."
  exit 1
fi

read -r -s -p "Create a strong keystore password (at least 24 characters): " STORE_PASSWORD
printf '\n'
if [[ ${#STORE_PASSWORD} -lt 24 ]]; then
  echo "Password must contain at least 24 characters."
  unset STORE_PASSWORD
  exit 1
fi

echo "Generating the long-lived BULLX Android release key..."
keytool -genkeypair -noprompt \
  -storetype PKCS12 \
  -keystore "$KEYSTORE" \
  -storepass "$STORE_PASSWORD" \
  -keypass "$STORE_PASSWORD" \
  -alias "$ALIAS" \
  -keyalg RSA \
  -keysize 3072 \
  -validity 10000 \
  -dname "CN=BULLX Android Release, OU=Mobile, O=BULLX, C=DE" >/dev/null

KEYSTORE_B64="$(base64 "$KEYSTORE" | tr -d '\r\n')"
export BULLX_SIGNING_BUNDLE_KEYSTORE="$KEYSTORE_B64"
export BULLX_SIGNING_BUNDLE_PASSWORD="$STORE_PASSWORD"
export BULLX_SIGNING_BUNDLE_ALIAS="$ALIAS"

python3 - "$BUNDLE" <<'PY'
import json
import os
import sys

bundle = {
    "keystoreBase64": os.environ["BULLX_SIGNING_BUNDLE_KEYSTORE"],
    "storePassword": os.environ["BULLX_SIGNING_BUNDLE_PASSWORD"],
    "keyAlias": os.environ["BULLX_SIGNING_BUNDLE_ALIAS"],
    "keyPassword": os.environ["BULLX_SIGNING_BUNDLE_PASSWORD"],
}
path = sys.argv[1]
with open(path, "w", encoding="utf-8") as handle:
    json.dump(bundle, handle, separators=(",", ":"))
os.chmod(path, 0o600)
print("Created:", path)
print("The signing bundle is private. Do NOT commit it, upload it to a public repository, or send it in chat.")
PY

unset STORE_PASSWORD KEYSTORE_B64 BULLX_SIGNING_BUNDLE_KEYSTORE BULLX_SIGNING_BUNDLE_PASSWORD BULLX_SIGNING_BUNDLE_ALIAS
chmod 600 "$KEYSTORE"
echo
echo "Next: in Cloudflare Dashboard open Workers & Pages > bullx-ai-console > Settings > Variables and Secrets."
echo "Create a Secret named BULLX_ANDROID_SIGNING_BUNDLE and paste the complete JSON from:"
echo "$BUNDLE"
echo
echo "Keep $KEYSTORE in a secure offline backup. Losing it prevents future in-place app updates."
