[中文说明](README_CN.md)

# QuizUnlock TV

Answer one question to extend TV time. Offline US K-8 question bank.

## What it is

QuizUnlock TV is a clean-room, English-only Android TV application. It does not reuse source code or question data from any existing project. The bundled question bank is original, offline, and aligned to US K-8 (Grades 1-8) math, English language arts, and science.

## Features

- English UI and English questions only
- Android TV / TV box focused, remote-control friendly
- Fully offline: no analytics, no ads, no accounts, no network permission
- US K-8 question bank bundled in the APK
- Parent PIN to stop the session
- Signed APK built by GitHub Actions

## Build

Push to `main` to build. Push a tag like `v1.0.0` to publish the signed APK and `SHA256SUMS.txt` to GitHub Releases.

## Install

Download `app-release-signed.apk` from Releases, copy it to a USB drive, and open it with the TV file manager. Allow installation from unknown sources when asked.

## License

MIT. See [LICENSE](LICENSE).
