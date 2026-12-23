#!/usr/bin/env python3
"""Verify all .xo files in the Android asset directory can be authenticated/decrypted."""
from pathlib import Path
from cryptography.hazmat.primitives.ciphers.aead import AESGCM

KEY = bytes.fromhex("6eba06230c14029b067ca1ee75a9ec1e11fd76ccdda8b85a73ad7fd5f1b5ecf1")
ROOT = Path("app/src/main/assets/web")
files = sorted(ROOT.glob("*.xo"))
if not files:
    raise SystemExit("FAIL: no .xo files found")
for path in files:
    data = path.read_bytes()
    if len(data) < 32 or data[:4] != b"KXO1":
        raise SystemExit(f"FAIL: invalid .xo header: {path.name}")
    try:
        AESGCM(KEY).decrypt(data[4:16], data[16:], None)
    except Exception as exc:
        raise SystemExit(f"FAIL: authentication/decryption error: {path.name}") from exc
    print(f"OK: {path.name}")
print(f"PASS: {len(files)} encrypted pages verified")
