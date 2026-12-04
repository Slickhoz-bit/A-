# A+ Study Bench

A study app for CompTIA A+ Core 1 (220-1201) and Core 2 (220-1202).

**Open it:** https://slickhoz-bit.github.io/A-/

## What it does

- **Flashcards with spaced review.** Answer from memory first, then check. Cards come back after 1, 3, 7, 14 and 30 days. An "Ask why" note saves with each card.
- **Practice quizzes.** 10 or 25 questions, weighted by each domain's share of the exam, with shuffled answers and an explanation for every question.
- **Ports drill** for the 14 ports on the 220-1201 objectives.
- **Must-know lists** with a "Test me" recall mode.
- **In-depth mode.** Switch **Quick / In depth** at the top. In depth shows a full explanation, a real-world example, photos and diagrams on every card, plus why each wrong quiz answer is wrong. In Quick mode each item has a **Go deeper** link instead.
- **Practice exams.** Up to 90 questions in 90 minutes per Core, starting with 3 labs, weighted by domain. Flag, jump around, submit, then get an estimated 100-900 score and a full review.
- **Labs.** 14 hands-on tasks like the exam's performance-based questions: put steps in order, match items, or configure a SOHO router or a static IP.
- **Weak spots, Photo ID and Acronyms.** Drill the questions and cards you miss most, identify hardware from photos, and study the A+ acronym list.
- **Search and readiness.** Search every card and topic; a readiness score per Core blends mastery, quiz accuracy and your last practice exam.
- **Android extras.** A daily study reminder (skipped on days you've studied) and Share backup.
- **Case studies.** 12 troubleshooting scenarios in the **Cases** tab, worked one step at a time.
- **Progress by domain**, plus copy-and-paste backup to move progress between devices.

## Android app

Download the latest APK from **[Releases](https://github.com/Slickhoz-bit/A-/releases/latest)** and open it on your phone. The first time, Android asks you to allow installs from your browser or file manager.

The app is a small native shell (`android/`) that shows the study site full screen:

- **Study content updates** arrive through the site. When a new version is live, the app shows an **Update now** bar. You don't need a new APK.
- **App updates:** on launch the app checks GitHub Releases. If a newer APK is published, it offers **Download**. Install it over the old one, and your progress is kept.
- **Offline:** after the first launch the app works offline. If the very first launch has no connection, it opens a bundled copy of the page.

### Building a new APK

Change the number in `android/version.txt` (for example to `1.0.1`) and commit to `main`. The **Build Android app** workflow builds a signed APK and publishes it as release `v1.0.1`, and installed apps will offer it. Pushing a tag such as `v1.0.1` does the same. Only bump this when the Android shell changes: study content reaches the app through the web update without a new APK.

**Signing key:** `android/signing/release.jks` (password `aplusbench`) is committed so every build is signed with the same key, which Android needs to update in place. It's in a public repo, so anyone could sign an APK with it. Only install APKs from this repo's Releases page. To lock it down, add repo secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD`; the workflow uses them when they're set. A different key means uninstalling the old app once, which erases its progress, so back up first.

## Install the web app instead

- **Android (Chrome):** open the link, then tap **Install app** under "What's new", or use the menu → **Add to Home screen**.
- **iPhone (Safari):** tap Share → **Add to Home Screen**.

Once installed it works offline.

## In-app updates

The app checks `version.json` when it opens, when you come back to it, and every 30 minutes. If a newer version is published, a bar at the top offers **Update now**. After updating, it shows what changed.

### Releasing a new version

Change the version number in all three places, using the same number:

1. `index.html`: `APP_VERSION`, and add an entry at the top of `CHANGELOG`.
2. `version.json`: `version`, `date` and `notes`.
3. `sw.js`: `CACHE` (for example `aplus-1.0.1`).

Commit to `main`. GitHub Pages publishes the change within a minute or two, and open copies of the app will offer the update.

## Files

| File | Purpose |
|---|---|
| `index.html` | The whole app |
| `version.json` | Latest version number and notes, read by the update check |
| `sw.js` | Service worker: offline use and fresh files on update |
| `manifest.webmanifest`, `icons/` | Home-screen install |
| `photos/` | Hardware photos from Wikimedia Commons; `credits.json` lists author and license for each |
| `tools/fetch_photos.py` | Used by the **Fetch photos** workflow: add an entry to `photos/list.json` (a `query` to get candidates, or a `title` to download), then run `tools/embed_photos.py` |

Progress is stored in your browser on each device. Use **Back up or move progress** to carry it between devices.

Study aid written from the public exam objectives. Not affiliated with CompTIA. Photos are from Wikimedia Commons under CC0, public domain, CC BY or CC BY-SA licenses, credited in the app under each photo.
