# Hex BT Off

Personal Android app that turns Bluetooth off after a timer (Android 15, Java, no dependencies).

Android 13+ blocks apps from disabling Bluetooth directly, so when the timer fires an
Accessibility Service opens Quick Settings and taps the Bluetooth tile.

## Use
1. Install the APK, open the app, tap **Accessibility settings** and turn on **Hex BT Off**.
2. Enter minutes (or tap 15m / 30m / 60m) and tap **Start timer**.

## Build
- Android Studio: open the folder and run.
- GitHub: every push to `main` builds an APK (Actions tab, artifact `HexBtOff-debug`).

## Contributing
Open source under the MIT License. Issues and pull requests are welcome.
Please keep it Java, dependency-free, and minimal.

## License
MIT, see [LICENSE](LICENSE).
