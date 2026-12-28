# Hotspot Widget

A minimal Android 12+ home-screen widget that shows Wi-Fi hotspot status and
battery percentage, and toggles the hotspot on/off (with a confirmation dialog)
when tapped.

## Features

- **Compact horizontal widget** — hotspot status on the left, battery on the
  right, separated by a divider; resizable
- **Hotspot status** — on/off, with icon
- **Battery percentage** — with a colour indicator (green/orange/red by level),
  plus a charging badge (a bolt in a dark disc) on the icon corner while the
  device is charging (or full). The badge is neutral, not hue-coded, so it
  reads on any battery-level colour, in light or dark, and for red-green
  colour-blind users
- **Tap to toggle** — tapping the widget opens a confirmation dialog before
  changing the hotspot; the dialog wording adapts to the current state
  (“Turn on?” / “Turn off?”)
- **Live updates** — a small foreground service keeps the battery and hotspot
  readings current, including when the hotspot is changed from Quick Settings or
  elsewhere. Its required ongoing notification is made useful, showing
  `Hotspot: On/Off · Battery NN%`. Redraws are skipped when nothing displayed
  actually changed, so the frequent battery broadcasts stay cheap.
- **Never guesses** — the hotspot state is read through a hidden API that a
  future Android release may change. If it can't be read, the widget shows an
  amber `?` and `Hotspot —` rather than claiming "off", the notification shows
  `Hotspot: —`, and tapping explains that the state is unavailable instead of
  offering a toggle that might do the opposite of what you intend. The same
  applies before the first draw completes.
- **Follows the device theme** — light and dark surfaces; status colours stay
  constant across both.

## Requirements

- **Android 12 or later** (uses the hidden `TetheringManager` API, API 31+)
- **JDK 17**, **Android Studio** (or the bundled Gradle wrapper)
- Built/tested against a **OnePlus Nord N200** (DE2117, Android 12)

## Build & install

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Then add the widget: long-press the home screen → **Widgets** → **Hotspot
Widget** → drag it onto a home screen.

## Which build is on the phone

Tap the battery side of the widget, open the app icon, or look at Android's App
info screen. All three show the same text:

| Build | Shows |
|---|---|
| Release | `1.1.3 build 7` |
| Dev | `1.1.3 build 8 · 1a2b3c4` (`+` at the end: uncommitted changes) |
| Dev, from any other clone | `1.1.3 no build number · 1a2b3c4` |

Versions follow the
[shared release conventions](https://github.com/inquinity/homebrew-tap/blob/HEAD/docs/release_conventions.md#versions-and-build-numbers).
`Version.xcconfig` holds the next release's version and the last release's build
number. Every APK build adds one to the build number, which is also Android's
`versionCode`.

Only one clone issues build numbers: the one on the Mac that builds for real
phones. Mark it once, in that clone:

```bash
git config hotspotwidget.issuesBuildNumbers true
```

Its count lives in `.git/`, so keep using the same clone (its worktrees share
the count).

To release, in that clone on `main`:

1. Run `scripts/bump-version.sh build`, which takes the next number and writes it
   to `Version.xcconfig`.
2. Commit that as `Release <version> build <n>` and add the signed tag
   `v<version>`.
3. Build with `./gradlew assembleRelease`. Without that tag on a clean checkout,
   a release build shows its commit like a dev build.
4. Run `scripts/bump-version.sh revision` and commit it as `chore: start <next>`.
   Until then, any new code refuses to build under the released version.

`scripts/ver`, `build-num`, `build-id` and `bump-version.sh` are unchanged copies
from the tap. Change them there, not here.

## First run — one-time permission

Toggling tethering requires the **WRITE_SETTINGS** (“Modify system settings”)
permission. The first time you tap **Turn On/Off**, the app sends you to the
grant screen; allow it once, then tap the widget again. (Opening the app icon
shows a small setup screen with the current permission status.)

**Android 16 and later** normally refuse the toggle even with this permission:
they accept only `TETHER_PRIVILEGED`, which ordinary apps can't get. There the
widget skips the grant screen, tries the toggle anyway, and opens the system
hotspot settings if Android refuses.

## Permissions

- `WRITE_SETTINGS` — required to turn tethering on/off (user-granted once)
- `CHANGE_NETWORK_STATE` / `ACCESS_NETWORK_STATE` — query/control tethering
- `FOREGROUND_SERVICE` (+ `FOREGROUND_SERVICE_SPECIAL_USE`) — run the live monitor
- `RECEIVE_BOOT_COMPLETED` — restart the monitor after a reboot (only if a
  widget is placed)
- `POST_NOTIFICATIONS` — show the monitor notification (only enforced on
  Android 13+)
- `VIBRATE` — haptic tick on confirm

## Architecture

- **HotspotWidgetProvider** — draws the widget inside `goAsync()` so the draw
  can't be lost to process death; never starts the monitor itself (Android 12+
  forbids starting a foreground service from a broadcast receiver), and stops it
  in `onDisabled`
- **ConfirmToggleActivity** — transparent dialog activity; checks WRITE_SETTINGS,
  then drives the toggle through the service (a widget tap is an allowed
  foreground-service start context). On Android 16+ it toggles directly and stays
  open for the result, because only a visible activity can open the settings page
- **BatteryMonitorService** — foreground service; listens for
  `ACTION_BATTERY_CHANGED` and `TETHER_STATE_CHANGED` (registered `EXPORTED` —
  both are protected system broadcasts, and `NOT_EXPORTED` makes the platform
  drop them), refreshes the widget and notification, and drives the hotspot to
  the state the confirm dialog asked for, with a message if that fails
- **HotspotRepository** — reflects into `TetheringManager.startTethering` /
  `stopTethering` (callback supplied via a `Proxy`) and reads live state via
  `getTetheredIfaces()`
- **BatteryRepository** — reads battery level and charging status
- **BootReceiver** — restarts the monitor on boot if a widget exists

### Layout

Horizontal 3×1 widget: hotspot icon + status on the left, vertical divider,
battery icon + percentage on the right.

`widget_layout` is the live widget and defaults to the unknown state, since it
is what the system shows before a draw lands. `widget_preview` is the picker
preview only and carries illustrative sample values; keep the two in step
visually.

### Known limitations

- On Android 13–15 the message about a failed toggle doesn't appear if the app's
  notifications are off, because Android then hides messages from the background.
- The Android 16 fallback has not been tried on a phone.
- The monitor starts on the first widget tap or at boot, not when the widget is
  placed, because Android 12+ won't let a receiver start a foreground service.
  Between an app update and the next tap, readings can go stale.
- `POST_NOTIFICATIONS` is requested on Android 13+ but has only been exercised
  on Android 12 hardware, where the request correctly no-ops.

## Future ideas

See [future_ideas.md](future_ideas.md) — SSID, connected-device count, haptics,
battery cutoff, data-usage monitoring.
