# Kairo Tracker

Kairo is a minimalist study consistency tracker that runs side-by-side as a **Web App**, **Installable PWA**, and **Native Android APK**.

## Screenshots

<p align="center">
  <img src="./screenshots/1-home.png" alt="Kairo Home &amp; Contribution Graph" width="210" />
  <img src="./screenshots/2-focus.png" alt="Kairo Focus Mode" width="210" />
  <img src="./screenshots/3-plugins.png" alt="Kairo Coding Sync" width="210" />
  <img src="./screenshots/4-friends.png" alt="Kairo Friends Head-to-Head" width="210" />
</p>

## Core Features
- **Auto-Recording Focus Mode:** Wall-clock Pomodoro and Stopwatch timer that records your real focused minutes automatically—even when your phone screen locks.
- **Coding Platform Sync:** Connects directly to **GitHub**, **LeetCode**, **Codeforces**, and **AtCoder** (plus quick tracking for **CodeChef** and **GeeksforGeeks**) to record daily commits and solved problems.
- **52-Week Activity Graph & Insights:** Visualizes daily consistency, streaks, weekly totals, and study routines.
- **Friends & Head-to-Head:** Search existing Kairo profiles in your database or share an invite link to compare 52-week study graphs side by side.
- **Automatic Web & Cloud Sync:** Saves automatically in browser storage (`localStorage` + `IndexedDB`) and syncs across laptop and phone via `server.py` (`kairo_cloud.db`).

## Build Android APK on GitHub
1. Push this repository to GitHub on the `main` branch (including `.github/workflows/build-apk.yml`).
2. Open **Actions → Build Kairo Android APK** and download the `kairo-android-apk` artifact.
3. Unzip and install `app-debug.apk` on your Android phone.

## Run Cloud Sync & Web Server (Optional)
```bash
python3 server.py
```
Deploy `server.py` on any HTTPS host (Render, Railway, Fly.io, or a VPS), then paste your HTTPS URL in **Profile & Settings → Cloud & Web Sync**.
