# Kairo — Study Hours & Purple Contribution Graph

Kairo runs side-by-side as:
1. A **standalone HTML file** (`public/index.html`) that auto-saves in durable web storage (`localStorage` + `IndexedDB`) with zero manual JSON backups.
2. An **installable Phone App (PWA)** (`manifest.json` + `sw.js`).
3. A **native Android APK** via Capacitor + GitHub Actions (`.github/workflows/build-apk.yml`).
4. A **zero-dependency Cloud Sync server** (`server.py` + `kairo_cloud.db`) so users' study graphs, routines, and friends stay synced automatically across devices.

## Automatic Web & Cloud Sync
- By default, every study session and routine check-off is saved automatically in the browser's web storage (`localStorage` + `IndexedDB`).
- To enable **cross-device Cloud Sync** across laptop and phone:
  1. Deploy `server.py` on any HTTPS host (Render, Railway, Fly.io, or your own VPS) using `python3 server.py`.
  2. In Kairo, sign in with Google or Apple ID, open **Profile & Settings → Cloud & Web Sync**, and paste your HTTPS server URL (e.g. `https://kairo.yourdomain.com`).
  3. All changes automatically sync to `kairo_cloud.db` and restore on any device when signing in.

## Install on Phone (PWA or Android APK)
- **PWA (iOS & Android):** Open your hosted HTTPS URL on your phone and tap **Add to Home Screen** / **Install app**.
- **Native Android APK:** Push this folder to GitHub → **Actions** → **Build Kairo Android APK** → download `app-debug.apk`.
