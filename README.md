# TMWidgets

A collection of **ASCII and classic terminal (TUI) home-screen widgets for Android**, paired with a Jetpack Compose companion app featuring live WYSIWYG previews.

## Widgets (10)

- **ASCII Clock** — large block/box-drawing digits (`BLOCK`, `SLIM`, `CLASSIC`), 24h/12h format, date, uptime, shell prompt line, and day progress bar.
- **System Monitor (`htop` / `neofetch`)** — battery (charging status & temperature), RAM, storage, network, uptime; aligned `htop` bars and custom ASCII art support for `neofetch`.
- **Calendar (`cal`)** — monthly grid with `[DD]` today highlight, week number, EN/RU weekday headers, Monday/Sunday week start, and `D-N` event countdown.
- **Weather (`wttr.in`)** — ASCII weather icons, current temperature, feels-like, wind, humidity, and `09h / 15h / 21h` forecast (powered by Open-Meteo, no API key required).
- **Tasks (`todo.txt`)** — interactive checklist with `[ v DONE ] [ + TASK ] [ * EDIT ]` buttons and quick task entry directly from the home screen.
- **Pomodoro Timer** — `WORK` / `BREAK` focus timer with large ASCII digits and inline `[ > START ] [ RESET ] [ MODE ]` controls.
- **Media Player (`cmus`)** — current track, artist, ASCII equalizer, playback progress bar, and `[ << PREV ] [ > PLAY ] [ NEXT >> ]` controls (via `NotificationListenerService`).
- **Fortune | Cowsay** — built-in IT/Unix quotes or custom notes spoken by ASCII mascots (`Cow`, `Tux`, `Cat`).
- **Ping Monitor** — parallel host availability and TCP RTT latency monitor (supports `host:port`).
- **GitHub Graph** — commit contribution heatmap rendered with `·░▒▓█` blocks and current streak counter.

## Customization & Visuals

- **12 Color Themes**: `Phosphor Green`, `Amber CRT`, `Dracula`, `Gruvbox`, `Monochrome`, `Tokyo Night`, `Catppuccin`, `Nord`, `Solarized`, `Cyberpunk`, system **Material You** (Android 12+), and a **Custom Palette** editor.
- **Bundled Monospace Fonts**: `JetBrains Mono`, `Fira Code`, `IBM Plex Mono`, `VT323 Retro`, plus the system monospace font.
- **5 Border Styles**: `┌─┐`, `╔═╗`, `╭─╮`, `+-+`, and borderless.
- **CRT Mode**: optional scanlines, phosphor glow, and subtle radial vignette.
- **Responsive Grid Sizing**: orientation-aware bounds and a 2-pass column solver that keeps widgets crisp on dense launcher grids (e.g. `5×6`) with a snug background around the terminal frame.
- **Localization**: full **English (`en`)** and **Russian (`ru`)** support with an in-app language switcher (`Style → [ LANGUAGE ]`: `Auto` / `English` / `Русский`).
- **Extras**: adjustable background opacity, text scale, custom `user@host` header, and custom bottom footer.

## Requirements

- Android **8.0+ (`minSdk = 26`)**
- JDK **17–25** (verified with OpenJDK 25 + Gradle Wrapper `9.9.4`)
- Android SDK with **`android-37.1`** platform installed (`compileSdk 37.1`, `targetSdk 36`)

## Build & Tests

```powershell
# Run JVM unit tests and build the debug APK
.\gradlew.bat testDebugUnitTest assembleDebug

# Install onto a connected device or emulator
adb install -r "app\build\outputs\apk\debug\app-debug.apk"
```

## License

- Source code is licensed under the **GNU General Public License v2.0** — see [LICENSE](LICENSE).
- Notices for bundled third-party fonts (**SIL Open Font License 1.1**), libraries, and public APIs are listed in [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).
