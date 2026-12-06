<p align="center">
  <img src="docs/logo.png" width="96" alt="Hex Snooze logo">
</p>

<h1 align="center">Hex Snooze</h1>

<p align="center">
  <strong>Turn Bluetooth, Wi-Fi, Hotspot, or Mobile Data off automatically — after a timer, on a schedule, or when they're no longer needed.</strong>
</p>

<p align="center">
  <a href="https://github.com/ToxinAU/Hex-Assembly/releases"><img src="https://img.shields.io/github/v/release/ToxinAU/Hex-Assembly?label=latest%20release" alt="Latest release"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue.svg" alt="MIT License"></a>
  <img src="https://img.shields.io/badge/platform-Android%209%2B-green.svg" alt="Android 9+">
  <img src="https://img.shields.io/badge/language-Java-orange.svg" alt="Java">
  <img src="https://img.shields.io/badge/dependencies-none-lightgrey.svg" alt="No dependencies">
</p>

---

## What it is

Hex Snooze is a small, focused Android app that switches radios off for you so you don't have to remember to. Set a timer before bed, schedule a nightly switch-off, or let the app notice that Bluetooth has been sitting unused — and it handles the rest.

It is written in plain Java with **zero dependencies**, and it deliberately targets Android 9 (API 28). On Android 15 that keeps the direct switch-off calls working, so Bluetooth and Wi-Fi turn off reliably even with the screen off or locked.

> **No account. No ads. No tracking. No internet permission.** Everything runs on your phone.

## Features

| Feature | What it does |
| --- | --- |
| **Sleep timer** | Turn off one or more targets after 15, 30, 60, or 90 minutes — or any number you type. |
| **Per-target timers** | Give Bluetooth, Wi-Fi, Hotspot, and Mobile Data different countdowns. |
| **Presets** | Save up to 8 named presets ("Sleep 45m") and start one with a single tap. |
| **Schedules** | Up to 4 daily schedules, each with its own time, targets, and days (weekdays, weekends, or custom). |
| **Idle auto-off** | Turn a target off after it sits unused for 5–30 minutes (default 10). |
| **Battery trigger** | Turn targets off when the battery drops below a level you choose (default 20%), and back on when it recovers or you plug in. |
| **Start when charging** | Plugging the charger in starts a timer automatically. |
| **Start when a device connects** | Connecting a chosen headphone or speaker starts a timer automatically. |
| **Places** | Arriving home or at work switches targets off; leaving switches others off after a short delay. |
| **Profiles** | Sleep, Work, and Travel — one tap sets the timer, targets, and switches, and starts the timer. |
| **Mobile data limit** | Warns at 80% of your daily or monthly mobile data, and switches Mobile Data off at the limit. |
| **Car disconnect** | When your car's Bluetooth disconnects, a timer starts; reconnecting cancels it. |
| **Battery Saver** | When Battery Saver turns on, Hotspot switches off automatically. |
| **Sleep mode** | Never cuts your audio — waits until playback has stopped before switching off. |
| **Safety guards** | Skips the switch-off during a call, while audio is playing, or when an alarm is due soon, and retries later. |
| **Turn back on** | Switch Bluetooth, Wi-Fi, or Mobile Data back on at a time you choose (e.g. 07:00). |
| **Widget & Quick Settings tile** | Start or cancel the timer from your home screen or Quick Settings, with a live countdown. |
| **History & stats** | Last 50 events plus a count of switch-offs and an estimate of time kept off. |

## Quick start

1. Download the latest APK from the [**Releases**](https://github.com/ToxinAU/Hex-Assembly/releases) page (`HexSnooze-vX.Y.N.apk`) and install it.
2. Pick your targets — Bluetooth, Wi-Fi, Hotspot, Mobile Data — enter the minutes, and tap **Start timer**.
3. For Hotspot and Mobile Data only: enable the accessibility service when asked. Those two have no direct switch-off API, so the app taps their Quick Settings tile instead (details below).

That's it. Everything else — schedules, idle detection, battery trigger — is optional and lives in **Settings** (gear icon).

## How it works

**Direct switch-off (Bluetooth, Wi-Fi).** Because the app targets API 28, `BluetoothAdapter.disable()` and `WifiManager.setWifiEnabled(false)` still work on Android 15, even with the screen off or locked.

**Quick Settings tap (Hotspot, Mobile Data).** These have no public switch-off API, so the app uses an optional Accessibility Service to tap the tile. Before tapping, it reads the current state by reflection and **never taps blindly**:

- Already off → left alone, never tapped.
- State can't be read → tap skipped, so it can't switch the radio *on* by mistake.
- After a tap, the state is verified and the tap is retried once if it didn't take.

For Mobile Data, the direct toggle needs the system-only `MODIFY_PHONE_STATE` permission, which most phones refuse — so the tile tap is the normal path there.

## Screens

- **Home** — countdown ring, target chips, minutes, presets, one Start/Cancel button.
- **Settings** — Sleep mode, Safety guards, Per-target timers, Schedules, Profiles, Places, Turn back on, Start when device connects, Car disconnect, Idle auto-off, Start when charging, Battery trigger, Mobile data limit, accessibility shortcut, and the optional tile name.
- **History** — the last 50 events with stats at the top.

## Details

### Sleep mode
When the timer ends, the app waits until music or video has stopped — two quiet checks 20 seconds apart, up to 60 minutes — then switches the target off.

### Safety guards
On by default. A switch-off is skipped, and retried every 5 minutes for up to 60 minutes, while you are in a call, while audio is playing, or when an alarm is due within 10 minutes (the alarm guard only blocks Bluetooth, which may play the alarm). When Sleep mode is on, the audio guard is skipped because Sleep mode already waits for audio to stop.

### Schedules
Open **Schedules** in Settings and tap **Add** (up to 4). Each schedule has its own time, targets, and days. Tap a row to edit it, use its switch to pause it, long-press to delete it. Schedules are restored after a reboot or app update.

### Battery trigger
Pick a battery level (10–30%, default 20%) and targets (default Bluetooth + Wi-Fi). When the battery drops to that level, the targets that are on switch off. They come back on when the battery recovers 10 points above the level, or when you plug in and **Restore when charging** is on. Hotspot is switched off like the others but never switched back on. The battery is checked every 15 minutes and immediately when Android reports it as low.

Switch on **Turn Hotspot off in Battery Saver** (default on) and Hotspot also switches off the moment Battery Saver turns on — even if the battery trigger itself is off.

### Places
Switch on **Places** and set up Home and Work by Wi-Fi name — either use the Wi-Fi you are connected to right now, or type the name. Then pick what happens:

- **Arriving home** turns Mobile Data off by default; **leaving home** turns Wi-Fi off after 5 minutes (default).
- **Arriving at work** turns Hotspot off by default; **leaving work** turns Bluetooth off after 5 minutes.

Leaving waits for the delay and checks the Wi-Fi name again before acting, so a brief drop-out does nothing. Places use the connected Wi-Fi name only — no GPS and no Google Play Services. Android 10+ needs the location permission to read the Wi-Fi name, which is why Places asks for it.

### Profiles
Open **Profiles** in Settings for the three built-in profiles — Sleep, Work, and Travel. Tap one to apply it: it sets the Home targets and minutes, switches Sleep mode, Idle auto-off, and Battery trigger as that profile defines, and starts its timer immediately. Long-press a profile to edit its minutes, targets, and switches. Defaults: Sleep is 45 minutes, Bluetooth + Wi-Fi + Mobile Data, all three switches on; Work is 30 minutes, Bluetooth + Hotspot, idle and battery on; Travel is 60 minutes, Bluetooth + Hotspot, battery on.

### Mobile data limit
Switch on **Mobile data limit** and pick a daily limit (100 MB–2 GB, default 500 MB) and a monthly limit (1–10 GB, off by default). At 80% of a limit you get a warning; at the limit, Mobile Data switches off. If a safety guard blocks the switch-off, the next check (every 60 minutes) tries again. Usage is measured with Android's TrafficStats — device-wide mobile bytes since the last reset — so a reboot restarts the count from that day's/month's baseline.

### Car disconnect
Switch on **Turn off when car disconnects** and choose your car's Bluetooth device. When it disconnects, a timer starts (default 5 minutes, Bluetooth); if it reconnects before the timer ends, the timer is cancelled. A timer you started by hand is never replaced.

### Notifications
While a timer runs, an ongoing notification shows the live countdown with **+10 min** and **Cancel**. One minute before the timer ends you get a heads-up with the same actions (only for timers longer than a minute). When it ends, you get a short confirmation.

## Permissions

| Permission | Why it's needed |
| --- | --- |
| Location (fine / coarse) | Read the connected Wi-Fi name for Places. Only requested when you switch Places on. |
| Bluetooth / Bluetooth Admin | Switch Bluetooth off and detect connected devices. |
| Access / Change Wi-Fi State | Switch Wi-Fi off and detect the connected network. |
| Access Network State | Detect whether Wi-Fi or mobile data is the active network. |
| Wake Lock | Briefly wake the screen for the Quick Settings tap fallback. |
| Receive Boot Completed | Restore schedules and timers after a reboot or update. |

No location, contacts, phone-state, or internet permission is requested.

## Build

**Android Studio:** open the folder and run.

**Command line:**

```bash
gradle assembleRelease -PversionCode=<run number>
```

Every push to `main` builds an R8-shrunk release APK in GitHub Actions and publishes it as a new **Release**.

### Permanent signing key (recommended)

Without a key, releases are signed with a temporary CI key, so each new release must be installed after uninstalling the old one. Create a key once and add four repository secrets (**Settings → Secrets and variables → Actions**):

```bash
keytool -genkeypair -v -keystore hexsnooze.jks -alias hexsnooze -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 hexsnooze.jks    # value for KEYSTORE_BASE64
```

Secrets: `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS` (`hexsnooze`), `KEY_PASSWORD`. Back up the `.jks` file and never commit it.

## Limitations

- Because it targets API 28, the app **cannot be published on Google Play**. Sideloading and F-Droid are fine.
- Phone brands name Quick Settings tiles differently (e.g. "Internet" on Pixel). If the fallback tap misses, type your tile name in the **Advanced** field in Settings.
- Battery and idle checks run on a 15- / 5-minute poll, so under Doze they are best-effort rather than exact to the second.
- Places are Wi-Fi names, not GPS positions: two places sharing one Wi-Fi name cannot be told apart, and the Wi-Fi name can only be read when location is on and the permission is granted.
- Mobile data usage is measured device-wide with TrafficStats; it counts all mobile bytes and restarts after a reboot.
- Hotspot and Mobile Data state is read by reflection, which is device-dependent. When the state can't be read, the app skips the tap rather than risk switching the radio on.

## Contributing

Open source under the MIT License. Issues and pull requests are welcome — please keep it Java, dependency-free, and minimal.

## License

MIT — see [LICENSE](LICENSE).
