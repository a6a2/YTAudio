# Android compatibility

**Supported:** Android 8.0 (API 26) and newer, built against API 35. Android 8.x is the floor because it is still ~2% of active
devices while everything older is below 1% each, and going lower would mean guarding many more platform calls
(notification channels, vibration effects, fonts, installer APIs) for almost no extra users. As of late 2026 roughly 44% of active
devices run Android 13 or older, so the older versions are not a corner case.

## Design rule

Everything that differs between Android versions and can fail at run time sits in **one place** (`Compat.kt`), or behind a
plain `SDK_INT` guard next to a single platform call. Playback itself (Media3 `MediaSessionService` + ExoPlayer) adapts to the
version on its own; the app only has to start it correctly, show its controls, and survive the platform's rules.

```
Share sheet / home screen / Settings   (UI: no version logic except guarded platform calls)
        |  Compat.startPlayback(), Compat.notificationsEnabled(), Compat.open...Settings()
        v
PlaybackService  (foreground service)  ->  Media3 session  ->  notification / lock screen / headset / car
        |
        v
QueueManager (pure Kotlin, unit-tested)  +  Resolver (NewPipe)  +  ExoPlayer (decoders differ per phone)
```

## Playback controls: Android 13+ vs 12 and older

| | Android 8 to 12 | Android 13 and newer |
|---|---|---|
| Who draws the media controls | The **notification** (its action buttons) | The **system** (built from the media session's state and custom actions) |
| What the app provides | Media3 notification + Repeat/Close as extra buttons | The same session; Media3 publishes Repeat/Close as session custom actions |
| Extra "YT Audio" card (Repeat / Close) | Kept: some skins hide custom media buttons | Kept for the same reason (phone skins differ) |
| Notification permission | Not asked; the user can still switch the app's notifications off | Runtime permission `POST_NOTIFICATIONS` |

Because both paths come from one Media3 session, there is no separate code per version. The card is a deliberate safety net.

## What changes per version, and how it is handled

| Android | Change | Handling |
|---|---|---|
| 8.0 / 8.1 (26-27) | Notification channels required; foreground services must call `startForeground` within ~5 s; `startForegroundService` needed | Channel created in `onCreate` before any notification; `startCard()` is the first thing every start command does |
| 9 (28) | `FOREGROUND_SERVICE` permission; font weights via `Typeface.create(family, weight)` | Permission declared; weight API guarded by `SDK_INT >= 28` |
| 10 (29) | Background activity starts blocked; predefined vibration effects | Installer confirmation only opened while the app is visible, else via notification; effects guarded by `SDK_INT >= 29` |
| 11 (30) | Package visibility; scoped storage | Only the app's own package and cache directory are touched |
| 12 / 12L (31-32) | Foreground-service starts from the background refused (`ForegroundServiceStartNotAllowedException`); `exported` and PendingIntent mutability explicit; notification trampolines blocked; `VibratorManager` | All starts go through `Compat.startPlayback()` (never crashes); every component declares `exported`; every PendingIntent declares IMMUTABLE/MUTABLE; notification taps open activities or services directly |
| 13 (33) | `POST_NOTIFICATIONS` runtime permission; per-app language; predictive back; `VibrationAttributes` | Asked once from the share sheet, then the home screen links to system settings; `locales_config.xml`; `enableOnBackInvokedCallback`; vibration attributes guarded |
| 14 (34) | Foreground service type and its permission mandatory | `mediaPlayback` type and `FOREGROUND_SERVICE_MEDIA_PLAYBACK` declared; type passed in `startForeground` |
| 15 (35) | Edge-to-edge enforced for apps targeting 35 | Screens use `fitsSystemWindows` so content stays clear of the system bars |
| 16 (36) | Larger-screen and predictive-back behaviours | No orientation locks; back callback enabled; none of the app's dependencies ship native code as far as can be told from their documentation, so 16 KB memory pages should not matter (confirm on a built APK with `unzip -l app-release.apk | grep '\.so'`; no output means no native libraries) |

## Phone-specific, not version-specific

- **Haptics:** Android 13+ hides touch vibrations when the user turned "touch vibration" off, older versions ignore that switch.
  The app checks the setting itself so every version behaves the same.
- **WebM/Opus decoding:** a few phones cannot decode it. On a decoder or container error the app switches to AAC/M4A, retries from the same
  position, and remembers the choice (Settings > Compatibility and background).
- **Battery managers (Xiaomi, Oppo/realme, Vivo, Huawei, Samsung):** may stop background apps regardless of version.
  Settings has shortcuts to the system battery, notification and app-info screens.
- **Fonts:** if the bundled font cannot be loaded the system font is used instead of failing the screen.

## Verifying it

`CompatSmokeTest` runs in `.github/workflows/compat.yml` on emulators for API 26, 28, 30, 31, 33, 34, 35 and 36 (weekly, on demand and
on every release). It checks that the screens open, the font loads, the version-dependent helpers do not throw, and that the foreground
service starts and stops within the platform's rules. Add newer API levels to the matrix as emulator images appear.

**Not covered by automation:** real YouTube playback, Bluetooth/car controls, battery managers on specific phone brands, and the visual
placement of the Repeat/Close buttons on each skin. Please test these on a few real phones, ideally one on Android 8-10, one on 11-12, and one on 13+.
