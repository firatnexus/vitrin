<p align="center"><img src="docs/assets/banner.svg" alt="Vitrin" width="100%"></p>

<h1 align="center">Vitrin</h1>
<p align="center"><b>Your releases, on display.</b><br>A personal Android app store for the APKs in your own GitHub releases.</p>

<p align="center">
  <a href="https://github.com/firatnexus/vitrin/actions/workflows/build.yml"><img alt="Build" src="https://github.com/firatnexus/vitrin/actions/workflows/build.yml/badge.svg"></a>
  <a href="https://github.com/firatnexus/vitrin/releases/latest"><img alt="Release" src="https://img.shields.io/github/v/release/firatnexus/vitrin?include_prereleases&label=release"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84">
  <img alt="Kotlin + Compose" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF">
  <a href="LICENSE"><img alt="MIT" src="https://img.shields.io/badge/license-MIT-E0482B"></a>
</p>

<p align="center"><b>English</b> · <a href="README.tr.md">Türkçe</a></p>

> Vitrin is **not an official GitHub app**. It is not affiliated with, endorsed or sponsored by GitHub, Inc.

## What it does

Vitrin ("shop window" in Turkish) reads the repositories **you own** on GitHub, finds the latest
release that contains an `.apk`, and shows them like an app store: browse, read release notes, see
screenshots from the README, download, install with the system installer and get notified when a new
version is published.

## Screenshots

> Placeholders — real device screenshots will be added later. No mock-ups are used here on purpose.

| Today | Detail | Updates | Settings |
|---|---|---|---|
| _screenshot pending_ | _screenshot pending_ | _screenshot pending_ | _screenshot pending_ |

## Features

- **Today** — editorial home with a swipeable parallax featured card (most recently updated app),
  sections for *New arrivals*, *Updates available* and *All apps*.
- **Discover** — every repository you own (public and private, all pages) whose latest release has
  at least one `.apk`. Repositories of other owners are never listed or installed.
- **Detail** — name, version, size, date, Markdown release notes (long notes fold after ~8 lines
  with "Read more"), snap-scrolling gallery of **portrait phone screenshots** from `docs/screenshots/`
  or the README (banners, logos, badges, SVGs and wide images are skipped; the section is hidden when
  nothing fits), previous versions, and why the button says Update / Open.
- **Install** — cancellable download with progress ring, SHA-256 check against GitHub's published
  asset digest, Android `PackageInstaller`. **Every install shows the system confirmation**; nothing is
  installed silently. Clear guidance screen when the "Install unknown apps" permission is missing.
- **Get / Update / Open** state decided by package name, versionCode, versionName and — when two
  releases contain the same version — the SHA-256 of the installed file. A tag that differs from the
  version inside the APK is shown ("Tag v2.0.1 · app 2.0.0 (code 2)"). Pre-releases (rc, beta, alpha)
  get a "Pre-release" badge and are not counted as updates unless enabled in Settings.
- **Real names and icons** — the installed app's launcher label, else the README title, else a
  prettified repo name. Icons from the installed app, a PNG in the repository, or a few kilobytes of
  the release APK read with HTTP range requests (see [DESIGN.md](docs/DESIGN.md#real-app-icons-v020)).
- **Updates tab + background checks** with WorkManager (off / 6 / 12 / 24 h) and notifications like
  “mira-atlas v0.2.0 is ready”. MIUI / HyperOS battery guide in Settings.
- **Signature mismatch** is detected before installing and explained: “This version is signed with a
  different key. Uninstall the old one first.” with a button to the system uninstall screen.
- **Self-update** — Vitrin updates itself from `firatnexus/vitrin` releases like any other app.
- **Offline cache** with ETag / conditional requests; clear errors for invalid token, missing
  permission, rate limit and no internet.
- **Profile** — tap the avatar on Today: name, bio, location/company/link, apps / installed /
  downloads, the 5 latest releases across all repos and your profile README (text and links only,
  starts collapsed). "Open on GitHub", "Change token" and "Sign out" live here.
- **Five dark palettes** (Night ink — default, Cocoa, OLED black, Deep forest, Graphite), each with
  a matching light variant; all text pairs WCAG AA, checked in unit tests. See `docs/DESIGN.md`.
- **Xiaomi / Redmi / POCO** phones get a single "Allow running in the background" button (only
  shown when the battery exemption is missing).
- **Turkish and English** (follows the system, switchable in Settings), dark and light themes,
  **reduce motion** support.

## How it works

1. `GET /user` and `GET /user/repos?affiliation=owner` (all pages) with your token.
2. For each repository, `GET /repos/{owner}/{repo}/releases`; the newest release with an `.apk` asset wins.
3. Responses are cached on disk with their `ETag`; the next request is sent with `If-None-Match`
   (a `304` doesn't count against the rate limit).
4. Downloads use the release asset API (`Accept: application/octet-stream`) and follow the redirect to
   GitHub's release CDN. The token is only sent to `api.github.com`, never to the CDN.
5. After each refresh Vitrin reads each new release APK's manifest with HTTP range requests (package
   name, versionCode/versionName, label, icon) without downloading the whole file.
6. The downloaded APK is hashed (SHA-256) and compared with the `digest` GitHub publishes for the
   asset (when present), parsed for package name/version/signature, then handed to `PackageInstaller`.

## Install

1. Open the [latest release](https://github.com/firatnexus/vitrin/releases/latest) on your phone and
   download `vitrin-x.y.z.apk`.
2. Allow your browser / file manager to install unknown apps when Android asks.
3. Open Vitrin and paste a token (see below).

Builds are debug-signed with a fixed debug key kept in this repo, so future versions install as
updates over older ones.

## Create a token

Use a **fine-grained personal access token**:

1. GitHub → **Settings** → **Developer settings** → **Personal access tokens** → **Fine-grained tokens** → **Generate new token**
   ([direct link](https://github.com/settings/personal-access-tokens/new)).
2. **Resource owner:** your account. **Repository access:** *All repositories* (or only the ones you want in Vitrin).
3. **Repository permissions:**
   - **Contents → Read-only**
   - **Metadata → Read-only** (added automatically)
   - nothing else.
4. Generate, copy, paste into Vitrin.

## Privacy & security

- The token is encrypted with an AES-GCM key held in the **Android Keystore** and stored only on the device. It's never logged.
- Network traffic goes only to `api.github.com` and GitHub's release/content hosts (`*.github.com`,
  `*.githubusercontent.com`) over HTTPS. Any other host is refused in code; cleartext is disabled.
- No analytics, no ads, no crash reporters, no third-party services.
- `allowBackup` is off, so the token isn't copied into cloud backups.
- Vitrin only reads from GitHub. It never writes to any repository.
- Vitrin asks for `QUERY_ALL_PACKAGES` so it can tell which of your apps are installed and at what version.

## Signature mismatch

Android only installs an update if it's signed with the **same key** as the installed app. If a
release was signed with a different key (for example a debug build from another machine), Vitrin
shows: *“This version is signed with a different key. Uninstall the old one first.”* and opens the
system uninstall screen for you. Uninstalling deletes that app's data.

## Build from source

There is no need for a local machine: GitHub Actions builds every push and pull request
(`.github/workflows/build.yml`):

- `./gradlew testReleaseUnitTest assembleRelease` on JDK 17 (R8, resource shrinking, baseline
  profile), artifacts kept for 3 days.
- The Gradle cache is written only on `main`.
- Pushing a tag `v*` attaches `vitrin-<version>.apk` to the GitHub Release.

Locally (optional): `./gradlew assembleRelease` with JDK 17 and the Android SDK (API 35).
Release builds are signed with the committed fixed key (`app/debug.keystore`), so they update earlier
Vitrin builds in place.

## Tech

Kotlin 2.1 · Jetpack Compose (Material 3, shared element transitions) · Navigation Compose ·
WorkManager · DataStore · kotlinx.serialization · OkHttp · Coil · AndroidX Palette ·
Android Keystore. No Hilt, no Room. minSdk 26, targetSdk 35.
Fonts: Instrument Serif, Instrument Sans, JetBrains Mono (SIL OFL). Design notes: [docs/DESIGN.md](docs/DESIGN.md).

## Roadmap

- Real screenshots in this README
- Pinning / hiding apps, choosing between multiple APKs (ABI splits)
- Per-app pre-release channel (today it is one global switch)
- Optional release-signed builds

## License

[MIT](LICENSE) © firatnexus
