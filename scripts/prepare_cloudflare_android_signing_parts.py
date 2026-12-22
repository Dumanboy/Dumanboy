#!/usr/bin/env python3
"""Prepare small Cloudflare Worker Secrets from the local BULLX signing bundle.

Usage:
  python3 scripts/prepare_cloudflare_android_signing_parts.py list
  python3 scripts/prepare_cloudflare_android_signing_parts.py BULLX_ANDROID_SIGNING_META
  python3 scripts/prepare_cloudflare_android_signing_parts.py BULLX_ANDROID_SIGNING_KEYSTORE_PART_1
"""
import base64
import json
import pathlib
import re
import shutil
import subprocess
import sys

BUNDLE_PATH = pathlib.Path.home() / "BULLX-SIGNING" / "bullx-android-signing-bundle.json"
CHUNK_SIZE = 3000
MAX_PARTS = 12

def load_bundle():
    if not BUNDLE_PATH.is_file():
        raise SystemExit("ERROR: BULLX signing bundle file was not found.")
    try:
        bundle = json.loads(BUNDLE_PATH.read_text(encoding="utf-8"))
        keystore = bundle["keystoreBase64"]
        if not isinstance(keystore, str) or len(keystore) < 100:
            raise ValueError("invalid keystore data")
        decoded = base64.b64decode(keystore, validate=True)
        if len(decoded) < 1000:
            raise ValueError("keystore data is too small")
        if len(bundle["storePassword"]) < 24 or len(bundle["keyPassword"]) < 20:
            raise ValueError("password validation failed")
        if not re.fullmatch(r"[-A-Za-z0-9_]{1,60}", bundle["keyAlias"]):
            raise ValueError("alias validation failed")
        if len(keystore) % 4:
            raise ValueError("Base64 length is not divisible by four")
        return bundle
    except Exception:
        raise SystemExit("ERROR: signing bundle validation failed; no secret values were printed.")

def secret_values(bundle):
    raw = bundle["keystoreBase64"]
    parts = [raw[i:i + CHUNK_SIZE] for i in range(0, len(raw), CHUNK_SIZE)]
    if not parts or len(parts) > MAX_PARTS:
        raise SystemExit("ERROR: keystore requires an unsupported number of chunks.")
    meta = {
        "storePassword": bundle["storePassword"],
        "keyPassword": bundle["keyPassword"],
        "keyAlias": bundle["keyAlias"],
        "keystoreParts": len(parts),
    }
    values = {"BULLX_ANDROID_SIGNING_META": json.dumps(meta, separators=(",", ":"))}
    for index, part in enumerate(parts, 1):
        values[f"BULLX_ANDROID_SIGNING_KEYSTORE_PART_{index}"] = part
    return values

def main():
    bundle = load_bundle()
    values = secret_values(bundle)
    if len(sys.argv) != 2:
        raise SystemExit("Usage: python3 scripts/prepare_cloudflare_android_signing_parts.py list|SECRET_NAME")
    requested = sys.argv[1]
    if requested == "list":
        for name, value in values.items():
            print(f"{name}  ({len(value)} characters)")
        print("No secret values were displayed.")
        return
    if requested not in values:
        raise SystemExit("ERROR: unknown secret name. Run the command with 'list'.")
    setter = shutil.which("termux-clipboard-set")
    getter = shutil.which("termux-clipboard-get")
    if not setter or not getter:
        raise SystemExit("ERROR: Termux:API clipboard commands are unavailable.")
    payload = values[requested]
    try:
        subprocess.run([setter], input=payload, text=True, check=True, timeout=20)
        result = subprocess.run([getter], capture_output=True, text=True, check=True, timeout=20)
        if result.stdout != payload:
            raise RuntimeError("clipboard verification mismatch")
    except Exception:
        raise SystemExit("ERROR: clipboard copy or verification failed.")
    print(f"COPIED_AND_VERIFIED: {requested}")
    print(f"Length: {len(payload)} characters")
    print("The secret value was not printed.")

if __name__ == "__main__":
    main()
