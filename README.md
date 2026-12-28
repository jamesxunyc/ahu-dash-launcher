# AHU Dash Launcher

**Current Version:** `v1.2` (`versionCode = 3`, `versionName = "1.2"`)

**AHU Dash Launcher** is an extensible, landscape-first Android Home Launcher (`com.drivedash.launcher`) built for dashboard-mounted tablets and Android OS car head units.

## Designed For

- **Android Head Units Without Continuous Internet:** Built offline-first for vehicles that do not have a constant cellular or Wi-Fi connection while driving. Speedometer, trip/odometer, GPS status, compass/altitude, offline sunrise/sunset auto theme, optional GPS satellite clock, local/USB MP3 playback, FM/AM/DAB radio, Bluetooth ELM327 OBD2, and Hands-Free Phone all work completely offline. Local weather automatically caches its last reading when briefly connected.
- **Low-Spec Hardware & Older Tablets:** Designed to stay snappy on modest head-unit CPUs and limited RAM/storage — lightweight multi-module architecture, zero heavy map SDKs or tile caches, and an R8-minified, resource-shrunk release APK (~1.4 MB).
- **Simple, Distraction-Light Driving Dashboard:** Made for drivers who want a clean, glanceable instrument cluster and quick media/phone controls **without navigation clutter**.

> **Strict Non-Navigation Design:** AHU Dash Launcher intentionally includes **no maps, no routing, and no turn-by-turn navigation**. GPS is used exclusively for live speed, trip distance/odometer, compass bearing, altitude, GPS signal diagnostics, optional satellite date/time sync, offline sunrise/sunset calculation, and querying local weather from the keyless Open-Meteo API when online.

## Screenshots

### Dark Mode
![AHU Dash Launcher — Dark Mode](docs/screenshots/dashboard-dark.png)

### Daylight Mode
![AHU Dash Launcher — Daylight Mode](docs/screenshots/dashboard-daylight.png)

---

## Key Features (`v1.2`)

- **Real-Time GPS Speedometer (`:feature:speedometer`)** — Animated 240° radial gauge with multi-stop gradient sweep, glowing tip orb, numeric scale ticks, ultra-large tabular digits, MPH / KM/H toggle, average speed, max speed, and GPS accuracy.
- **Trip & Distance Tracker (`:feature:trip`)** — Simultaneous Trip A & Trip B counters, persistent total odometer, drive time (`HH:MM:SS`), average speed, and two-tap safety reset.
- **Live Local Weather (`:feature:weather`)** — Keyless [Open-Meteo](https://open-meteo.com/) integration using current coordinates, cached offline automatically with `LIVE` / `CACHED` / `SIM` status chips and condition-aware ambient tints.
- **GPS Status, Satellite Diagnostics & Optional GPS Clock (`:feature:gps`)** — Real `GnssStatus` satellite counts (used / in view), 5-bar animated signal strength meter, accuracy, fix age, provider, raw coordinates (no maps or routing), and an optional **Use GPS Date & Time** setting that derives accurate launcher clock/date and Auto Sunrise/Sunset time from GPS satellites using the monotonic uptime clock.
- **Compass & Altitude (`:feature:compass`)** — Configurable between a traditional **Round Compass** rose (default) and a smooth edge-faded **Horizontal Tape** with shortest-arc animation (GPS bearing while moving, rotation-vector sensor when stationary) and elevation readout.
- **Bluetooth ELM327 OBD2 (`:feature:obd2`)** — Real SPP/RFCOMM ELM327 adapter pairing, auto-reconnect, live Mode 01 PIDs (RPM, speed, coolant temp, throttle, engine load, fuel level, battery voltage `ATRV`), and Mode 03/04 DTC fault-code scanner & clearer.
- **Local MP3 / USB Audio Player (`:feature:mp3`)** — Scans device/USB audio via `MediaStore`, plays local tracks with audio-focus management, large driver-safe transport controls, live scrubber, folder filter chips, shuffle, repeat modes, and a matching **Music Player** now-playing dashboard card.
- **FM / AM / DAB & Stream Radio Tuner (`:feature:radio`)** — Frequency dial with step/seek tuning and 6 persistent presets per band (broadcasts `com.drivedash.launcher.ACTION_RADIO_TUNE` for MCU tuner bridges), live internet `STREAM` playback with curated public stations and custom stream URLs, plus a matching **FM / Radio** now-playing dashboard card.
- **Hands-Free Bluetooth Phone (`:feature:phone`)** — Bluetooth HFP headset status monitoring, large driver-safe keypad, active call timer with Mute/Speaker/Answer/Hang Up controls, persistent Quick-Dial Favorites, `CallLog` recent calls, and a matching **Phone Quick-Dial** dashboard card.
- **Drive Time & Fatigue / Idle Tracker (`:feature:trip`)** — Tracks continuous driving session time split into **Moving** vs. **Idle/Stopped** with an active percentage readout and a configurable rest-break alert (`1h` / `1.5h` / `2h` / `3h` / `Off`).
- **Inclinometer & G-Force Meter (`:feature:inclinometer`)** — Offline accelerometer-powered **G-Force** bull's-eye meter (lateral/longitudinal + peak G reset) and switchable **Pitch/Roll Tilt** horizon dial with one-tap zero level calibration.
- **Maintenance & Service Reminders (`:feature:maintenance`)** — Offline odometer-linked service countdowns (Oil Change, Tire Rotation, Air Filter, plus custom reminders) with `OK` / `DUE SOON` / `OVERDUE` status bars and a full service log & interval manager.
- **Resizable Cockpit Layout & Auto-Fill** — Tap **Layout** in the top status strip (or **Settings → Dashboard Layout & Sizing**) to cycle speedometer width (`32%` / `40%` / `48%`), resize widgets (`Half` / `Wide` / `Tall` / `Large`), reorder cards (`▲` / `▼`), and automatically stretch lone widgets to fill empty grid spaces.
- **Custom Dock App Buttons & Sizing** — Configure buttons in **Settings → Custom Dock Buttons** pointing to any installed app or custom package ID with your own short label and icon style (edit, reorder, or remove there with no `+` clutter in the dock). Adjust **Button Size** (`Small` / `Medium` / `Large` / `XL`), **Text Size** (`11–17 sp`), or disable labels for larger icon-only dock buttons.
- **Dark, Daylight & Auto Cockpit Themes + Driving Simulator** — Defaults to **Auto** mode supporting **Sunrise / Sunset** (default, offline GPS solar math with fallback), **System / Headlights** (Android night mode), or **Ambient Light Sensor** (with anti-flicker hysteresis), alongside OLED dark and crisp shaded Daylight modes, plus a built-in Driving Simulator whose dock button can be hidden in Settings.
- **Multi-Language Support (Zero Restart)** — Defaults to **System Default** (follows the Android head unit's locale) with instant in-app switching in **Settings → Units & Display → Language** across **English**, **Simplified Chinese (`简体中文`)**, **Traditional Chinese (`繁體中文`)**, **Spanish (`Español`)**, **Japanese (`日本語`)**, **Korean (`한국어`)**, **French (`Français`)**, and **German (`Deutsch`)**.

---

## Module Architecture

```text
AHU Dash Launcher/
├── app/                     # Home Launcher shell (CATEGORY_HOME), dock, app drawer, editor, settings
├── core/
│   ├── contracts/           # Shared contracts: TelemetryBus, DashboardModule, DockExtension, OBD2/MP3/Radio/Phone interfaces
│   ├── designsystem/        # Dark/Light cockpit palettes, tabular typography, CockpitCard / MetricTile / PillButton / ProgressBar
│   └── data/                # TripTrackerEngine, OpenMeteoClient, WeatherRepository, GPS/GNSS & Simulator sources, SharedPreferences
└── feature/
    ├── speedometer/         # HERO_PRIMARY speed gauge module
    ├── trip/                # Trip A/B, odometer & Drive Session fatigue/idle tracker
    ├── weather/             # Open-Meteo local weather module
    ├── gps/                 # GNSS satellite lock, signal bars & fix diagnostics module
    ├── compass/             # Round compass / horizontal heading tape & altitude module
    ├── inclinometer/        # Pitch/roll tilt dial & lateral/longitudinal G-Force meter
    ├── maintenance/         # Offline odometer-linked service & maintenance reminders
    ├── obd2/                # Real Bluetooth ELM327 OBD2 driver, PID parser, dashboard card & DTC scanner
    ├── mp3/                 # Local / USB MediaStore audio player & queue engine
    ├── radio/               # FM / AM / DAB tuner + live internet radio streaming
    └── phone/               # Bluetooth HFP dialer, Quick-Dial card, favorites & recents
```

---

## Building, Testing & Installing

Set `JAVA_HOME` (JDK 17+ / Android Studio JBR) and `ANDROID_HOME` to your Android SDK, then run:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME = 'C:\Users\jianc\AppData\Local\Android\Sdk'

.\gradlew.bat testDebugUnitTest
.\gradlew.bat :app:assembleRelease
```

- Output APK: `app\build\outputs\apk\release\app-release.apk` (R8 minified, resource-shrunk, non-debuggable).
- Signing: Create a gitignored `keystore.properties` in the project root with `storeFile`, `storePassword`, `keyAlias`, and `keyPassword` (falls back to the local debug key when absent).
- Prebuilt release APKs are published on [GitHub Releases](https://github.com/jamesxunyc/ahu-dash-launcher/releases).

---

## Pending Features & Versioning

Remaining roadmap items and follow-up enhancements are tracked in **[pending.md](pending.md)**.

**Versioning rule:** Whenever a feature change is large enough, roll `versionCode` and `versionName` forward in `app/build.gradle.kts` and the Settings subtitle, update this `README.md`, check off completed items in `pending.md`, and publish a new GitHub Release.

---

## Changelog

### `v1.2`
- Added **Maintenance & Service Reminders** (`:feature:maintenance`): offline odometer-linked countdowns (Oil Change, Tire Rotation, Air Filter, plus custom items), `OK`/`DUE SOON`/`OVERDUE` progress bars, and a full service log & interval manager.
- Added **Hands-Free Phone Quick-Dial Card** (`:feature:phone`): dashboard widget with up to 4 one-tap Favorite contacts when idle and Answer/Mute/Hang Up call controls during active/incoming calls.
- Added **Inclinometer & G-Force Meter** (`:feature:inclinometer`): accelerometer-powered G-Force bull's-eye meter with peak G reset and switchable Pitch/Roll tilt dial with zero calibration (plus Demo Mode simulation).
- Added **Drive Time & Fatigue / Idle Tracker** (`:feature:trip`): continuous session timer splitting Moving vs Idle/Stopped time with a configurable rest-break alert.
- Localized all 4 new widgets across all 8 supported languages.
- Added live Android **Wi-Fi & Bluetooth** quick status icons in the top status bar between GPS status and the unit toggle.
- Streamlined default widgets to **Speedometer**, **Trip Tracker**, **Drive Session**, **GPS Status**, and **Compass**; moved Drive Session break-hours configuration into Settings with a clickable in-card **Break** quick-cycle chip; removed the duplicate Satellites box from GPS Status.
- Updated **Round Compass** to heading-up mode so the vehicle's forward direction always faces up while the compass rose rotates dynamically.

### `v1.1`
- Implemented **Bluetooth ELM327 OBD2** (`:feature:obd2`): paired adapter discovery, auto-connect, real-time Mode 01 PIDs, battery voltage (`ATRV`), and Mode 03/04 DTC scan/clear.
- Implemented **Local MP3 / USB Audio Player** (`:feature:mp3`): `MediaStore` scanner, folder filters, playback with audio focus, scrubber, shuffle, and repeat modes.
- Implemented **Radio Tuner** (`:feature:radio`): FM/AM/DAB tuning dial with 6 persistent presets per band, `ACTION_RADIO_TUNE` MCU bridge broadcast, and live internet radio streaming with custom stream management.
- Implemented **Hands-Free Phone** (`:feature:phone`): Bluetooth HFP status, driver-safe dial pad, live call timer with Mute/Speaker/Answer/Hang Up, persistent Quick-Dial Favorites, and `CallLog` recents.
- Expanded runtime permissions gracefully (installable on Wi-Fi tablets without telephony/Bluetooth hardware).
- Added matching **Music Player** and **FM / Radio** now-playing dashboard cards, larger status-bar date display, and moved custom dock button management exclusively into Settings (no `+` button in the dock).
- Added configurable **Traditional Round Compass** style (now default, with **Horizontal Tape** option) and shortest-arc bearing animation.
- Added **Auto** day/night theme mode (now default) with configurable **Sunrise / Sunset** (offline GPS solar math), **System / Headlights**, and **Light Sensor** (with anti-flicker hysteresis) triggers.
- Added optional **Use GPS Date & Time** setting syncing launcher clock/date, GPS fix age, and Auto Sunrise/Sunset from GPS satellites via the monotonic uptime clock.
- Added a custom modern speedometer adaptive app icon (with Android 13+ monochrome layer and matching legacy mipmap PNGs).
- Enlarged GPS Status widget stat boxes into a crisp 2×2 grid for better readability (including during simulation).
- Added live **Multi-Language Support** (System Default + English, Simplified/Traditional Chinese, Spanish, Japanese, Korean, French, German) with instant switching in Settings.

### `v1.0`
- Initial non-navigation landscape-first Android Home Launcher (`minSdk = 26`, `targetSdk = 35`).
- Added Speedometer, Trip A/B & Odometer, Open-Meteo Weather, GNSS GPS Status, Compass & Altitude modules.
- Added resizable auto-fill dashboard layout, custom dock app buttons with editable icon/label, customizable dock button & text sizing with icon-only mode, hideable Demo Simulator button, and OLED Dark / shaded Daylight themes.
