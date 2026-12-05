# Hex BT Off

Personal Android app that turns Bluetooth, Wi-Fi or Hotspot off after a timer (Android 15, Java, no dependencies).

Android 13+ blocks apps from disabling Bluetooth directly, so when the timer fires an
Accessibility Service opens Quick Settings and taps the Bluetooth tile.

## Use
1. Install the APK, open the app, tap **Accessibility settings** and turn on **Hex BT Off**.
2. Pick Bluetooth, Wi-Fi or Hotspot. Enter minutes (or tap 15m / 30m / 60m) and tap **Start timer**.

## Build
- Android Studio: open the folder and run.
- GitHub: every push to `main` builds an APK (Actions tab, artifact `HexBtOff-debug`).

## Shizuku (recommended, works with screen off or locked)
1. Install [Shizuku](https://shizuku.rikka.app) and start it (Wireless debugging, no root).
2. Open Hex BT Off and tap **Allow** on the banner.
3. When the timer ends the app runs `svc bluetooth disable`, `svc wifi disable` or
   `cmd wifi stop-softap` directly. No tile tapping and no screen wake-up needed.
If Shizuku is not running, the app falls back to the accessibility method. Shizuku must be
started again after every reboot.

## Quick Settings tile
Edit your Quick Settings tiles and add **Hex timer**. Tap it to start the last-used timer
(default 30 min, same target), tap again to cancel. It shows the minutes left.

## Contributing
Open source under the MIT License. Issues and pull requests are welcome.
Please keep it Java, dependency-free, and minimal.

## License
MIT, see [LICENSE](LICENSE).

## Notes
- Wi-Fi and Hotspot use the same Quick Settings tap. Phone brands name tiles differently
  (for example "Internet" on Pixel). If it does not tap, type your tile name in the optional field.
- Hotspot state has no public API, so the timer always taps the tile; if the hotspot is already off, it would turn it on.
