<p align="center"><img src="docs/logo.png" width="96" alt="Hex Snooze logo"></p>

# Hex Snooze

Personal Android app that turns Bluetooth, Wi-Fi or Hotspot off after a timer (Android 15, Java, no dependencies).

No other app is needed. The app targets Android 9 (API 28) on purpose: on Android 15 that
keeps `BluetoothAdapter.disable()` and `WifiManager.setWifiEnabled(false)` working, so
Bluetooth and Wi-Fi switch off directly, even with the screen off or locked.
Hotspot has no such API, so it uses an optional Accessibility Service that taps the
Quick Settings tile (the phone must be unlocked for that).

## Screens
- **Home** is minimal: the countdown ring, the targets (tap one or more of Bluetooth, Wi-Fi, Hotspot),
  minutes, presets and one Start button. The gear icon opens **Settings**.
- **Settings** holds Sleep mode, Daily schedule, Turn back on, Start when device connects, the
  accessibility shortcut and the optional tile name.

## Use
1. Install the APK and open the app. For Hotspot only, enable the accessibility service when asked.
2. Pick Bluetooth, Wi-Fi or Hotspot. Enter minutes (or tap 15m / 30m / 60m) and tap **Start timer**.

## Build
- Android Studio: open the folder and run.
- GitHub: every push to `main` builds a small R8-shrunk release APK and publishes it as a new
  **Release** (Releases page, file `HexSnooze-vX.Y.N.apk`).

### Permanent signing key (recommended)
Without a key, releases are signed with a temporary CI key, so each new release must be installed
after uninstalling the old one. To keep updates working, create a key once and add 4 repository secrets
(Settings, Secrets and variables, Actions):

```bash
keytool -genkeypair -v -keystore hexsnooze.jks -alias hexsnooze -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 hexsnooze.jks    # value for KEYSTORE_BASE64
```
Secrets: `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS` (hexsnooze), `KEY_PASSWORD`. Back up the .jks file and never commit it.

## Sleep mode
Turn on **Sleep mode** and the timer will not cut your audio: when it ends, the app waits
until music or video has stopped (two quiet checks 20 seconds apart, up to 60 minutes), then turns
the target off.

## Start when a device connects
Switch on **Start when device connects** and choose a paired headphone or speaker. When it connects,
the timer starts by itself using the minutes and target that were set when you chose the device
(tap the row again to update them). A timer that is already running is not replaced.

## Turn back on
Switch on **Turn back on** and pick a time (for example 07:00). After Hex Snooze turns Bluetooth or
Wi-Fi off, it turns it on again at the next occurrence of that time. Hotspot is not supported.

## Warning
One minute before the timer ends you get a heads-up notification with **+10 min** and **Cancel**
(only for timers longer than a minute).

## Stats
At the top of **History & stats** you see how many turn-offs happened and roughly how long Bluetooth and
Wi-Fi were kept off. It counts from the moment Hex Snooze turns them off until it turns them back on (or,
if you switch them on yourself, until the last time the app saw them still off), so treat it as an estimate.

## Widget
Long-press the home screen, choose Widgets, and add **Hex Snooze**. It shows the target and minutes
selected on Home; one tap starts the timer, and while it runs it shows a live countdown and one tap cancels.

## History
Settings, then **History**, lists the last 50 events (timer started, extended or cancelled, and what was
turned off or on) so you can check that it worked overnight. **Clear** empties it.

## Several targets at once
Select more than one chip on Home (for example Bluetooth + Wi-Fi) and one timer turns them all off.

## Presets
Set a target and minutes, tap **+ Save current**, and give it a name (for example "Sleep 45m").
Tapping a preset chip starts that timer at once. Long-press a chip to delete it. Up to 8 presets.

## Daily schedule
Switch on **Daily schedule**, tap it to pick a time, and the selected target (Bluetooth, Wi-Fi
or Hotspot) is turned off at that time every day. It is set up again after a reboot or update.

## Notification
While a timer runs, an ongoing notification shows the live countdown with **+10 min** and
**Cancel** buttons. When it ends you get a short "Bluetooth turned off" notification.

## Quick Settings tile
Edit your Quick Settings tiles and add **Hex Snooze**. Tap it to start the last-used timer
(default 30 min, same target), tap again to cancel. It shows the minutes left.

## Contributing
Open source under the MIT License. Issues and pull requests are welcome.
Please keep it Java, dependency-free, and minimal.

## License
MIT, see [LICENSE](LICENSE).

## Notes
- Phone brands name Quick Settings tiles differently (for example "Internet" on Pixel).
  If the fallback tap misses, type your tile name in the Advanced field.
- Hotspot state has no public API, so the timer always taps the tile; if the hotspot is already off, it would turn it on.
- Because it targets API 28, the app cannot be published on Google Play. Sideloading and F-Droid are fine.
- If a direct call is refused by your phone, the app falls back to the accessibility method.
