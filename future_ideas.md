# Future Ideas for Hotspot Widget

## Features to Consider Adding Later

### Display Features
- [ ] Data usage monitoring — track estimated data consumed while hotspot is active

### Interaction Features
- [ ] Haptic feedback on toggle — vibration patterns to confirm user action
- [ ] Disable toggle if battery below X% — prevent hotspot activation when battery is critically low
- [ ] Quick settings shortcut — long-press widget to jump to Settings

### UI/UX Features
- [ ] Support for resizable widgets — allow users to scale between 2x2 and 4x4
- [ ] Widget refresh on system state change — listen for broadcast changes from system
- [ ] Toast notifications — show confirmation after toggle (success/failure)
- [ ] Loading state animation — visual feedback while toggling

### Backend Features
- [ ] Custom update frequency — configurable refresh rate via widget settings
- [ ] Persistent state caching — cache last known state for faster display
- [ ] Error recovery — auto-retry on network errors

### Waiting on Android Support
Nice to have, not essential. As of Android 17, ordinary apps can't reliably read
either value. Revisit when a new Android version makes them available.
- [ ] Display hotspot name (SSID) — show which network is being broadcast.
      Blocked: [`TetheringInterface.getSoftApConfiguration()`](https://developer.android.com/reference/android/net/TetheringInterface#getSoftApConfiguration())
      (Android 16+) is only filled in for the app that supplied the hotspot
      settings, or for holders of the system-only `NETWORK_SETTINGS` permission
- [ ] Show connected device count — how many devices are connected to the hotspot.
      Blocked: the client-list calls are [restricted system APIs](https://source.android.com/docs/core/connect/wifi-softap)

## Notes
- OnePlus Nord N200 running Android 12 is the current test device
- Current implementation uses Material You dynamic theming
- Widget uses explicit confirmation buttons with auto-dismiss on success
