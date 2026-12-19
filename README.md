# TMWidgets

Коллекция **Android-виджетов в стиле ASCII и классического терминала (TUI)** с приложением-компаньоном на Jetpack Compose и живым WYSIWYG-превью.

## Виджеты (10 шт.)

- **ASCII Часы** — крупные псевдографические цифры (`BLOCK`, `SLIM`, `CLASSIC`), формат 24h/12h, дата, аптайм, командная строка и прогресс дня.
- **Системный монитор (`htop` / `neofetch`)** — батарея (зарядка/температура), RAM, хранилище, сеть, аптайм; поддержка своего ASCII-арта для `neofetch`.
- **Календарь (`cal`)** — сетка месяца с выделением текущей даты `[DD]`, номером недели, RU/EN заголовками, стартом с Пн/Вс и обратным отсчётом `D-N`.
- **Погода (`wttr.in`)** — ASCII-иконки погоды, температура, ощущается как, ветер, влажность и прогноз на `09h / 15h / 21h` (Open-Meteo, без API-ключа).
- **Задачи (`todo.txt`)** — интерактивный список дел с кнопками `[ ✓ DONE ] [ + TASK ] [ ⚙ EDIT ]` и быстрым добавлением прямо с рабочего стола.
- **Помодоро таймер** — таймер фокуса `WORK` / `BREAK` с ASCII-цифрами и кнопками `[ ▶ START ] [ ↻ RESET ] [ ⇄ MODE ]`.
- **Медиаплеер (`cmus`)** — текущий трек, артист, ASCII-эквалайзер, прогресс и кнопки `[ ◄◄ PREV ] [ ▶ PLAY ] [ NEXT ►► ]` (через `NotificationListenerService`).
- **Fortune | Cowsay** — встроенный банк IT/Unix-цитат или своя заметка с ASCII-маскотами (`Cow`, `Tux`, `Cat`).
- **Ping-монитор** — параллельная проверка доступности и задержки хостов (TCP RTT, поддержка `host:port`).
- **GitHub граф** — тепловая карта коммитов блоками `·░▒▓█` и текущий `streak`.

## Оформление

- **12 цветовых тем**: `Phosphor Green`, `Amber CRT`, `Dracula`, `Gruvbox`, `Monochrome`, `Tokyo Night`, `Catppuccin`, `Nord`, `Solarized`, `Cyberpunk`, системная **Material You** (Android 12+) и **Своя палитра** (4 цвета).
- **Встроенные моноширинные шрифты**: `JetBrains Mono`, `Fira Code`, `IBM Plex Mono`, `VT323 Retro` и системный моноширинный.
- **5 стилей рамок**: `┌─┐`, `╔═╗`, `╭─╮`, `+-+`, без рамки.
- **Режим CRT**: сканлайны, свечение фосфора и виньетка.
- **Персонализация**: прозрачность фона, размер текста, свой `user@host` и нижняя подпись.

## Требования

- Android **8.0+ (`minSdk = 26`)**
- JDK **17–25** (сборка проверена на OpenJDK 25 + Gradle Wrapper `9.9.4`)
- Android SDK с платформой **`android-37.1`** (`compileSdk 37.1`, `targetSdk 36`)

## Сборка и тесты

```powershell
# Юнит-тесты (JVM) и сборка debug APK
.\gradlew.bat testDebugUnitTest assembleDebug

# Установка на устройство / эмулятор
adb install -r "app\build\outputs\apk\debug\app-debug.apk"
```

## Лицензия

- Исходный код проекта распространяется под лицензией **GNU General Public License v2.0** — см. [LICENSE](LICENSE).
- Информация о сторонних шрифтах (**SIL Open Font License 1.1**), библиотеках и API приведена в [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).
