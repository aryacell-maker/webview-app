# KatRax local encrypted web pages

## Backend
The WebView uses `http://private.panel.biz.id` as its origin. The local HTML is intercepted by Android from `app/src/main/assets/web`, while `/api/...` requests are allowed through to the backend. This keeps API calls same-origin and avoids browser CORS requirements.

## Files
- `app/src/main/assets/web/*.xo`: encrypted HTML pages.
- `app/src/main/assets/web/assets/`: local fonts and images copied from the source folder.
- `DecryptFile.java`: AES-256-GCM decryption.
- `XoAssetLoader.java`: maps local page and asset URLs to app assets.
- `tools/encrypt_assets.py`: re-encrypts edited HTML and copies assets.

## Change an HTML page
1. Keep an editable copy of the source pages in a folder named `public/` (the original source archive has this layout).
2. Edit the required `.html` file and/or files under `public/assets/`.
3. From the repository root, install the tool dependency: `python -m pip install -r requirements.txt`.
4. Run: `python tools/encrypt_assets.py --source public --output app/src/main/assets/web`.
5. Commit the changed `.xo` and asset files to branch `katrax-xo-engine`, then run the Android build workflow.

`ddos.html` is deliberately excluded. The DDoS slide has also been removed from `dashboard.html`.

## Encryption format
Each `.xo` file is `KXO1` + 12-byte random nonce + AES-256-GCM ciphertext/tag. GCM authenticates the encrypted data and detects tampering. The key is embedded in the APK and in the encryption script, so this is obfuscation against casual inspection, not unbreakable protection. If the key is rotated, update both files and re-encrypt every page.

## Important limitations
- The backend URL is HTTP, not HTTPS. Login cookies and API traffic are not encrypted in transit. Use HTTPS before production.
- Remote CDN resources and remote GIFs still require internet. The HTML pages and the bundled assets listed in the archive are local; this is not a fully offline copy of every remote dependency.
- API behavior still depends on the backend being online and serving the expected routes.
