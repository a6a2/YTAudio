# Changelog

## 2.4.0 (compatibility release)
### Fixes that matter on specific Android versions
- **Starting playback can no longer crash.** On Android 12+ the system may refuse to start the foreground service; all three start points now go through one guarded helper and show a message instead of crashing.
- **Notifications warning on every version.** It used to appear only on Android 13+. Now it appears whenever notifications are off (including Android 8-12, where the user can switch them off per app) and, after a refusal on Android 13+, opens the system settings page instead of doing nothing.
- **Haptics behave the same everywhere.** Android 13+ already respected the phone's touch-vibration switch and older versions ignored it; now every version follows it.
- **Decoder fallback.** If a phone cannot decode WebM/Opus, playback switches to AAC/M4A, resumes at the same position and remembers the choice. Also available as a manual switch.
- A missing font can no longer break a screen (system font fallback).

### New
- **Settings > Compatibility and background:** AAC/M4A switch plus shortcuts to the system battery, notification and app-info screens.
- Android 13+: per-app language (English / Arabic) in system settings; predictive-back support.
- `docs/COMPATIBILITY.md`: what changes in each Android version and how the app handles it.
- **Emulator test matrix** (Android 8, 9, 11, 12, 13, 14, 15, 16) in `.github/workflows/compat.yml` with `CompatSmokeTest`.


## 2.3.1
### Permissions
- **Removed `ACCESS_NETWORK_STATE`.** The "data saver on mobile data" option needed it, so it is gone; "Always data saver" remains
  (an old "mobile data" choice now counts as "Best quality"). The daily update job no longer depends on it either.

### Updates
- **Removed automatic download and install.** Nothing is installed without you tapping **Update now**, and Android still asks you to confirm.
- **Kept the daily automatic check.**
- The update status is now coloured: **"Latest version" in green**, **"Update available" in red**.
- **Floating (heads-up) notification** when a new version is found, shown once per version.
- A **pop-up in the middle of the home screen** when you open the app and a newer version exists (Update now / Later).
- The old low-importance "updates" notification channel is replaced by a new high-importance one.


## 2.3.0
### New
- **Dark, modern home screen** in IBM Plex Sans Arabic (cards, pill buttons, adaptive dark launcher icon).
- **Haptics:** a light tick on every tap and a click when playback starts (not on every automatic track change). Switch off in Settings.
- **Sleep timer** (15/30/45/60 min with a 10-second fade-out, or end of track) and **playback speed**; tap the notification card to open them.
- **Resume last session** (queue + position) after the idle timer, sleep timer or system closes the app; also a launcher long-press shortcut.
- **Next track is prepared during the last 30 s** so switching is near-instant.
- **Settings screen:** haptics, autoplay on/off, audio quality (best / data saver on mobile data / always saver), pause between tracks (0/1/3 s), auto-close time (5 min–never), and what sharing does while playing.
- Sharing a link while something plays **still replaces the current track** (default). "Add to the queue" is an opt-in setting.
- **Last problem** card with a Copy button (links and tokens are stripped) for bug reports.

### Fixes
- Added the missing `ACCESS_NETWORK_STATE` permission. In 2.2.0 the *background* daily update check could fail silently on some phones (checking from the app was unaffected).

### Under the hood
- The queue rules moved out of the service into a plain, unit-tested `QueueManager`; the main thread never waits on a playlist download.
- New tests: queue navigation, rapid Next taps, paging safety, add-to-queue, session save/restore, quality picking, error-report privacy.

## 2.2.0
- **In-app (over-the-air) updates** from GitHub Releases: daily background check, "Update now" button, optional automatic
  install (Wi-Fi only, never during playback). Downloads are verified against `SHA256SUMS.txt`, must be this app with a higher
  version, and Android enforces the signing key. Can be switched off.
- Help page shows the update status; new notification when an update is available or needs a confirmation tap.
- New permissions: `REQUEST_INSTALL_PACKAGES` (install the update) and `RECEIVE_BOOT_COMPLETED` (keep the daily check after reboot).
- Unit tests for version comparison, release parsing, checksum lookup and download-URL trust.

## 2.1.0
### Security
- Signing key and passwords removed from the repository; signing now comes from CI secrets / local gradle properties
  (**one-time uninstall needed when upgrading from ≤ 2.0.4**).
- Playback service is no longer exported.
- JitPack restricted to `com.github.*` groups.
- CI: read-only token by default, release job only gets write access, wrapper validation, APK checksums,
  unsigned test builds can't be attached to releases.

### Fixes
- Tapping Next/Previous quickly now advances one track per tap (it used to land on the same track).
- A network drop or expired stream link no longer closes the app: it retries up to 3 times and resumes at the same position.
- Rate-limit (HTTP 429) and bot-check errors stop immediately with their own message instead of hammering YouTube by skipping tracks.
- Stale lookups are cancelled, so rapid taps no longer queue up behind old network requests; paging can no longer loop forever.
- Share text that arrives as a `CharSequence` is now read correctly; channel/handle links show "not supported" instead of "not a YouTube link".
- Link matching is case-insensitive.

### Improvements
- Prefers the original audio track on multi-language videos; audio only (video tracks disabled).
- Uses the phone's language and region for YouTube requests.
- Larger buffer for weak networks; Repeat-one replays from memory instead of re-downloading.
- Notification card is persistent; proper adaptive/themed icon; optional launcher help page; RTL support.
- Build: Gradle wrapper, JVM unit tests for link parsing, weekly extractor health check, Dependabot, opt-in R8 rules.
- Removed unused strings and deprecated `values()` calls.
