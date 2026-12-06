<p align="center"><img src="docs/logo.png" width="96" alt="Hex Snooze logo"></p>

# Hex Snooze

Personal Android app that turns Bluetooth, Wi-Fi, Hotspot or Mobile Data off after a timer (Android 15, Java, no dependencies).

No other app is needed. The app targets Android 9 (API 28) on purpose: on Android 15 that
keeps `BluetoothAdapter.disable()` and `WifiManager.setWifiEnabled(false)` working, so
Bluetooth and Wi-Fi switch off directly, even with the screen off or locked.
Hotspot has no such API, so it uses an optional Accessibility Service that taps the
Quick Settings tile (the phone must be unlocked for that). Mobile Data is the same:
its direct toggle needs a system-only permission most phones refuse, so it also
falls back to tapping the Quick Settings tile.

## Screens
- **Home** is minimal: the countdown ring, the targets (tap one or more of Bluetooth, Wi-Fi, Hotspot,
  Mobile Data), minutes, presets and one Start button. The gear icon opens **Settings**.
- **Settings** holds Sleep mode, Safety guards, Per-target timers, Schedules (up to 4),
  Turn back on, Start when device connects, Idle auto-off, Start when charging, Battery trigger, the
  accessibility shortcut and the optional tile name.

## Use
1. Install the APK and open the app. For Hotspot and Mobile Data only, enable the accessibility service when asked.
2. Pick Bluetooth, Wi-Fi, Hotspot or Mobile Data. Enter minutes (or tap 15m / 30m / 60m) and tap **Start timer**.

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

## Idle auto-off
Switch on **Idle auto-off** and pick how long a target may sit unused (5, 10, 15 or 30 minutes,
default 10). Bluetooth turns off when it is on but no device is connected, Wi-Fi when it is on
but not connected to a network, and Hotspot when it is on with no client connected. The check
runs every 5 minutes and also resets when a device connects or disconnects.

## Safety guards
Safety guards are on by default. A turn-off is skipped (and retried every 5 minutes, for up to
60 minutes) while you are in a call, while audio is playing, or when an alarm is due in the
next 10 minutes (the alarm guard only blocks Bluetooth, which may play the alarm). When
Sleep mode is on, the audio guard is skipped because Sleep mode already waits for audio to stop.

## Turn back on
Switch on **Turn back on** and pick a time (for example 07:00). After Hex Snooze turns Bluetooth,
Wi-Fi or Mobile Data off, it turns it on again at the next occurrence of that time. Hotspot is not supported.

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
Select more than one chip on Home (for example Bluetooth + Wi-Fi + Mobile Data) and one timer turns them all off.

## Presets
Set a target and minutes, tap **+ Save current**, and give it a name (for example "Sleep 45m").
Tapping a preset chip starts that timer at once. Long-press a chip to delete it. Up to 8 presets.

## Schedules (up to 4)
Open **Schedules** in Settings and tap **Add** (up to 4). Tap a schedule to pick its time, the
target(s) it turns off, and the days it runs (Mon-Fri, Weekend, individual days, or every day).
Tap the switch on a row to turn that schedule on or off; long-press a row to delete it.
Schedules are set up again after a reboot or update. An old single daily schedule is
migrated to one schedule automatically.

## Per-target timers
Switch on **Per-target timers** in Settings and tap the row to set different minutes for
Bluetooth, Wi-Fi, Hotspot and Mobile Data (default 30 each). When more than one target is selected on Home,
Start begins one timer per target instead of one shared timer; the Home ring shows the
earliest turn-off. With a single target, or with this switch off, the old shared timer is used.

## Start when charging
Switch on **Start timer when charging** and tap the row to set the minutes and targets
(default 30 minutes, using the targets selected on Home at that time). Plugging the charger
in starts that timer (unless one is already running); unplugging cancels only that
charging-started timer, not a timer you started by hand.

## Battery trigger
Switch on **Battery trigger** and tap the row to pick a level (10, 15, 20, 25 or 30%,
default 20%) and the targets (default Bluetooth + Wi-Fi). When the battery drops to or
below that level, the targets that are on are turned off. When the battery recovers to
10 points above the level, or when you plug the charger in and **Restore when charging**
is on (default), the turned-off targets are turned back on. Hotspot is turned off like
the others but never turned back on. The battery is checked every 15 minutes, and also
right away when Android reports the battery as low. If a safety guard blocks the
turn-off (for example you are in a call), it is not recorded and the next check tries again.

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
- Hotspot state has no public API, so it is read by reflection (`isWifiApEnabled` /
  `getWifiApState`). Before tapping the tile the app checks the state: if the hotspot is
  already off it is left alone and never tapped; if the state cannot be read, the tap is
  skipped so it cannot turn the hotspot on by mistake. After a tap the app verifies the
  state after about 1.5 seconds and retries the tap once if it is still on.
- Mobile Data is the same story: its state is read by reflection (`isDataEnabled` /
  `getDataEnabled`) and its direct toggle (`setDataEnabled`) needs the system-only
  `MODIFY_PHONE_STATE` permission, which most phones refuse. When the direct call is
  refused, Hex Snooze falls back to tapping the Quick Settings tile (so the
  accessibility service must be on for Mobile Data, like Hotspot). If the state cannot
  be read, the tap is skipped so it cannot turn mobile data on by mistake.
- Because it targets API 28, the app cannot be published on Google Play. Sideloading and F-Droid are fine.
- If a direct call is refused by your phone, the app falls back to the accessibility method.
