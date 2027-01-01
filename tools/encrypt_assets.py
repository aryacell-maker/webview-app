#!/usr/bin/env python3
"""Encrypt LAZARUS HTML pages into AES-256-GCM .xo assets.

Usage:
  python tools/encrypt_assets.py --source public --output app/src/main/assets/web

Expected source layout:
  public/*.html
  public/assets/**

The key must match DecryptFile.java. Do not change it in only one place.
"""
from __future__ import annotations

import argparse
import shutil
from pathlib import Path
import secrets
from cryptography.hazmat.primitives.ciphers.aead import AESGCM

MAGIC = b"KXO1"
KEY = bytes.fromhex("6eba06230c14029b067ca1ee75a9ec1e11fd76ccdda8b85a73ad7fd5f1b5ecf1")
EXCLUDED_HTML = set()


def main() -> None:
    parser = argparse.ArgumentParser(description="Encrypt LAZARUS HTML into .xo files")
    parser.add_argument("--source", default="public", help="Folder containing HTML and assets")
    parser.add_argument("--output", default="app/src/main/assets/web", help="Android web asset output")
    args = parser.parse_args()

    source = Path(args.source).resolve()
    output = Path(args.output).resolve()
    if not source.is_dir():
        raise SystemExit(f"Source folder not found: {source}")

    html_files = sorted(p for p in source.glob("*.html") if p.name.lower() not in EXCLUDED_HTML)
    if not html_files:
        raise SystemExit("No eligible HTML files found.")

    output.mkdir(parents=True, exist_ok=True)

    # Keep existing encrypted pages that are not present in this source folder.
    # Each matching page is overwritten with a freshly encrypted version below.
    cipher = AESGCM(KEY)
    for html in html_files:
        nonce = secrets.token_bytes(12)
        encrypted = MAGIC + nonce + cipher.encrypt(nonce, html.read_bytes(), None)
        (output / (html.stem + ".xo")).write_bytes(encrypted)
        print(f"Encrypted: {html.name} -> {html.stem}.xo")

    source_assets = source / "assets"
    target_assets = output / "assets"
    if target_assets.exists():
        shutil.rmtree(target_assets)
    if source_assets.exists():
        shutil.copytree(source_assets, target_assets)
        print(f"Copied assets: {source_assets} -> {target_assets}")

    print(f"Done: {len(html_files)} pages encrypted.")


if __name__ == "__main__":
    main()
