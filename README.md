# AHU Dash Launcher

**Current Version:** `v1.0` (`versionCode = 1`, `versionName = "1.0"`)

**AHU Dash Launcher** is an extensible, landscape-first Android Home Launcher (`com.drivedash.launcher`) built for dashboard-mounted tablets and Android OS car head units.

> **Strict Non-Navigation Design:** AHU Dash Launcher intentionally includes **no maps, no routing, and no turn-by-turn navigation**. GPS is used exclusively for live speed, trip distance/odometer, compass bearing, altitude, GPS signal diagnostics, and querying local weather from the keyless Open-Meteo API.

---

## Key Features (`v1.0`)

- **Real-Time GPS Speedometer (`:feature:speedometer`)** — Animated 240° radial gauge with multi-stop gradient sweep, glowing tip orb, numeric scale ticks, ultra-large tabular digits, MPH / KM/H toggle, average speed, max speed, and GPS accuracy.
- **Trip & Distance Tracker (`:feature:trip`)** — Simultaneous Trip A & Trip B counters, persistent total odometer, drive time (`HH:MM:SS`), average speed, and two-tap safety reset.
- **Live Local Weather (`:feature:weather`)** — Keyless [Open-Meteo](https://open-meteo.com/) integration using current coordinates, cached offline automatically with `LIVE` / `CACHED` / `SIM` status chips and condition-aware ambient tints.
- **GPS Status & Satellite Diagnostics (`:feature:gps`)** — Real `GnssStatus` satellite counts (used / in view), 5-bar animated signal strength meter, accuracy, fix age, provider, and raw coordinates (no maps or routing).
- **Compass & Altitude (`:feature:compass`)** — Smooth edge-faded horizontal heading tape (GPS bearing while moving, rotation-vector sensor when stationary) and elevation readout.
- **Resizable Cockpit Layout & Auto-Fill** — Tap **Layout** in the top status strip (or open **Settings → Dashboard Layout & Sizing**) to cycle speedometer width (`32%` / `40%` / `48%`), resize widgets (`Half` / `Wide` / `Tall` / `Large`), reorder cards (`▲` / `▼`), and automatically stretch lone widgets to fill empty grid spaces.
- **Custom Dock App Buttons & Sizing** — Tap **`+ Add`** in the left dock (or **Settings → Custom Dock Buttons**) to add buttons pointing to any installed app or custom package ID with your own short label and icon style. Long-press any custom dock button (or tap it during **Layout** mode) to edit, reorder, or remove it. Adjust **Button Size** (`Small` / `Medium` / `Large` / `XL`), **Text Size** (`11–17 sp`), or disable **Show Button Text Labels** for larger icon-only dock buttons in **Settings → Dock Appearance & Sizing**.
- **Dark & Daylight Cockpit Themes** — Sleek OLED dark instrument cluster theme plus a crisp, high-contrast shaded Daylight mode with opaque tinted active states for easy daytime visibility.
- **Built-in Driving Simulator (Demo Mode)** — Test the entire cockpit indoors without driving. Feeds smooth speed, trip distance, GPS satellite lock, heading, elevation, sample weather, and simulated OBD2 engine telemetry. The dock **Demo** button can be hidden in **Settings → Show Demo Button in Dock**.
- **Extensible Plug-In Architecture (`:core:contracts` + `:feature:extensions`)** — Ready-to-implement contracts and dock/dashboard stubs for:
  - **Bluetooth OBD2 (ELM327)** — `Obd2AdapterContract` + live-wired `Obd2DashboardModule`
  - **Local MP3 / USB Player** — `LocalMediaPlayerContract` + `Mp3PlayerDockExtension`
  - **FM / AM / DAB Radio Tuner** — `RadioTunerContract` + `RadioDockExtension`
  - **Bluetooth HFP Phone** — `HandsFreePhoneContract` + `PhoneDockExtension`

---

## Module Architecture

```text
AHU Dash Launcher/
├── app/                     # Home Launcher shell (CATEGORY_HOME), dock, app drawer, editor, settings
├── core/
│   ├── contracts/           # UnitSystem, TelemetrySnapshot, TelemetryBus, DashboardModule, DockExtension, WidgetLayout, DockSizing
│   ├── designsystem/        # Dark/Light cockpit palettes, tabular typography, CockpitCard / MetricTile / PillButton / ProgressBar
│   └── data/                # TripTrackerEngine, OpenMeteoClient, WeatherRepository, GPS/GNSS & Simulator sources, SharedPreferences
└── feature/
    ├── speedometer/         # HERO_PRIMARY speed gauge module
    ├── trip/                # Trip A/B & odometer module
    ├── weather/             # Open-Meteo local weather module
    ├── gps/                 # GNSS satellite lock, signal bars & fix diagnostics module
    ├── compass/             # Horizontal heading tape & altitude module
    └── extensions/          # OBD2 dashboard card + MP3, Radio & Phone dock extension stubs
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
- Signing: To sign with your own release key, create a gitignored `keystore.properties` in the project root with `storeFile`, `storePassword`, `keyAlias`, and `keyPassword` (otherwise it falls back to the local debug key for convenience).
- Install on a tablet or Android head unit and select **AHU Dash Launcher** as the default Home app.
- Prebuilt release APKs are published on [GitHub Releases](https://github.com/jamesxunyc/ahu-dash-launcher/releases).

---

## Pending Features & Versioning

All planned features and future enhancements are tracked in **[pending.md](pending.md)**.

**Versioning rule:** Whenever a feature change is large enough (such as completing a new core module or major UX upgrade), roll `versionCode` and `versionName` forward in `app/build.gradle.kts` and the Settings subtitle, update this `README.md` (Current Version, Key Features, Changelog), check off completed items in `pending.md`, and tag a new release on GitHub.

---

## Extending AHU Dash Launcher

### 1. Add a Bluetooth ELM327 OBD2 Reader
1. Implement `com.drivedash.launcher.core.contracts.Obd2AdapterContract` in `:feature:extensions` (or a new `:feature:obd2` module) to connect over Bluetooth SPP/BLE and poll standard PIDs (`0x0C` RPM, `0x05` coolant temp, `0x11` throttle, `AT RV` battery voltage).
2. Emit each parsed `Obd2Telemetry` snapshot into `container.telemetryBus.publishExternalObd2(telemetry)`.
3. `Obd2DashboardModule` automatically switches from `ELM327 READY` / `SIM` to `LIVE` with zero shell changes.

### 2. Add MP3 Player, Radio, or Hands-Free Phone
1. Implement the matching contract in `core/contracts/src/main/kotlin/com/drivedash/launcher/core/contracts/FutureServiceContracts.kt` (`LocalMediaPlayerContract`, `RadioTunerContract`, or `HandsFreePhoneContract`).
2. Update the corresponding `DockExtension.PanelContent(...)` in `:feature:extensions` (or replace it with your own `DockExtension` class).
3. Register it in `DriveDashContainer.moduleRegistry` — it automatically appears in the left dock and in **Settings → Dock Extensions**.

### 3. Add a Custom Dashboard Card
1. Implement `DashboardModule` with a unique `id`, `preferredSlot` (`HERO_PRIMARY` or `SECONDARY_GRID`), and `@Composable fun Content(context: DashboardContext, modifier: Modifier)`.
2. Call `moduleRegistry.registerModule(MyCustomModule())` in `DriveDashContainer`.
3. The launcher renders it automatically and adds a toggle switch in **Settings → Dashboard Modules**.

---

## Changelog

### `v1.0` (Initial Release)
- Complete non-navigation landscape-first Android Home Launcher (`minSdk = 26`, `targetSdk = 35`).
- Added Speedometer, Trip A/B & Odometer, Open-Meteo Weather, GNSS GPS Status, Compass & Altitude, and ELM327-ready OBD2 modules.
- Added resizable auto-fill dashboard layout, custom dock app buttons with editable icon/label, customizable dock button & text sizing with icon-only mode, hideable Demo Simulator button, and OLED Dark / shaded Daylight themes.
- Published extensible contracts for future Bluetooth OBD2, Local MP3 Player, Radio Tuner, and Hands-Free Phone integrations.
