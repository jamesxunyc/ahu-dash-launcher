# AHU Dash Launcher (v1.0) — Extensible Android Car Head Unit Launcher

**AHU Dash Launcher** is a landscape-first Android Home Launcher (`com.drivedash.launcher`, version `1.0`) built for dashboard-mounted tablets and Android OS car head units.

> **Strict Non-Navigation Design:** AHU Dash Launcher intentionally includes **no maps, no routing, and no turn-by-turn navigation**. GPS is used exclusively for live speed, trip distance/odometer, compass bearing, altitude, GPS signal diagnostics, and querying local weather from the keyless Open-Meteo API.

---

## Key Features (v1)

- **Real-Time GPS Speedometer (`:feature:speedometer`)** — 240° animated radial gauge, ultra-large tabular digits, MPH / KM/H toggle, average speed, max speed, and GPS accuracy.
- **Trip & Distance Tracker (`:feature:trip`)** — Simultaneous Trip A & Trip B counters, persistent total odometer, drive time (`HH:MM:SS`), average speed, and two-tap safety reset.
- **Live Local Weather (`:feature:weather`)** — Keyless [Open-Meteo](https://open-meteo.com/) integration using current coordinates, cached offline automatically with `LIVE` / `CACHED` / `SIM` status chips and condition-aware ambient tints.
- **GPS Status & Satellite Diagnostics (`:feature:gps`)** — Real `GnssStatus` satellite counts (used / in view), 5-bar animated signal strength meter, accuracy, fix age, provider, and raw coordinates (no maps or routing).
- **Compass & Altitude (`:feature:compass`)** — Smooth horizontal heading tape with faded edges (GPS bearing while moving, rotation-vector sensor when stationary) + elevation readout. Zero map UI.
- **Resizable Cockpit Layout & Auto-Fill** — Tap **Layout** in the top status strip (or open **Settings → Dashboard Layout & Sizing**) to cycle speedometer width (`32%` / `40%` / `48%`), resize widgets (`Half` / `Wide` / `Tall` / `Large`), reorder cards (`▲` / `▼`), and automatically stretch lone widgets to fill empty grid spaces.
- **Custom Dock App Buttons & Sizing** — Tap **`+ Add`** in the left dock (or **Settings → Custom Dock Buttons**) to add buttons pointing to any installed app or custom package ID with your own short label and icon style. Long-press any custom dock button (or tap it during **Layout** mode) to edit, reorder, or remove it. Adjust **Button Size** (`Small`/`Medium`/`Large`/`XL`), **Text Size** (`11–17 sp`), or toggle **Show Button Text Labels** off for larger icon-only dock buttons in **Settings → Dock Appearance & Sizing**.
- **Cockpit Shell & App Drawer (`:app`)** — Driver-side left vertical dock with glowing active indicator, live clock/date strip, Day/Night theme toggle, keep-screen-on support, full installed-app drawer with **Pin to Dock** mode, and module toggles in Settings.
- **Built-in Driving Simulator (Demo Mode)** — Test the entire cockpit indoors without driving. Feeds smooth speed, trip distance, GPS satellite lock, heading, elevation, sample weather, and simulated OBD2 engine telemetry. Can be hidden from the dock/status bar via **Settings → Show Demo Button in Dock**.
- **Extensible Plug-In Architecture (`:core:contracts` + `:feature:extensions`)** — Ready-to-implement contracts and dock/dashboard stubs for:
  - **Bluetooth OBD2 (ELM327)** — `Obd2AdapterContract` + live-wired `Obd2DashboardModule`
  - **Local MP3 / USB Player** — `LocalMediaPlayerContract` + `Mp3PlayerDockExtension`
  - **FM / AM / DAB Radio Tuner** — `RadioTunerContract` + `RadioDockExtension`
  - **Bluetooth HFP Phone** — `HandsFreePhoneContract` + `PhoneDockExtension`

---

## Module Architecture

```text
AHU Dash Launcher/
├── app/                     # Home Launcher shell (CATEGORY_HOME), dock, app drawer, settings
├── core/
│   ├── contracts/           # UnitSystem, TelemetrySnapshot, TelemetryBus, DashboardModule, DockExtension, future contracts
│   ├── designsystem/        # Dark/Light cockpit palettes, tabular typography, CockpitCard / MetricTile / PillButton
│   └── data/                # TripTrackerEngine, OpenMeteoClient, WeatherRepository, GPS & Simulator sources, SharedPreferences
└── feature/
    ├── speedometer/         # HERO_PRIMARY speed gauge module
    ├── trip/                # Trip A/B & odometer module
    ├── weather/             # Open-Meteo local weather module
    ├── gps/                 # GNSS satellite lock, signal bars & fix diagnostics module
    ├── compass/             # Horizontal heading tape & altitude module
    └── extensions/          # OBD2 dashboard card + MP3, Radio & Phone dock extension stubs
```

---

## Building & Testing

Set `JAVA_HOME` (JDK 17+ / Android Studio JBR) and `ANDROID_HOME` to your Android SDK, then run:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME = 'C:\Users\jianc\AppData\Local\Android\Sdk'

.\gradlew.bat testDebugUnitTest
.\gradlew.bat :app:assembleDebug
```

Output APK: `app\build\outputs\apk\debug\app-debug.apk`

Install on a tablet or head unit and set **AHU Dash Launcher** as the default Home app. Tap the **Demo** icon in the left dock anytime to preview live simulated driving data.

---

## Extending AHU Dash Launcher

### 1. Add a Bluetooth ELM327 OBD2 Reader
1. Implement `com.drivedash.launcher.core.contracts.Obd2AdapterContract` in `:feature:extensions` (or a new `:feature:obd2` module) to connect over Bluetooth SPP/BLE and poll standard PIDs (`0x0C` RPM, `0x05` coolant temp, `0x11` throttle, `AT RV` battery voltage).
2. Emit each parsed `Obd2Telemetry` snapshot into `container.telemetryBus.publishExternalObd2(telemetry)`.
3. `Obd2DashboardModule` automatically switches from `ELM327 READY` / `SIM` to `LIVE` with zero shell changes.

### 2. Add MP3 Player, Radio, or Hands-Free Phone
1. Implement the matching contract in `:core:contracts/FutureServiceContracts.kt` (`LocalMediaPlayerContract`, `RadioTunerContract`, or `HandsFreePhoneContract`).
2. Update the corresponding `DockExtension.PanelContent(...)` in `:feature:extensions` (or replace it with your own `DockExtension` class).
3. Register it in `DriveDashContainer.moduleRegistry` — it automatically appears in the left dock and in **Settings → Dock Extensions**.

### 3. Add a Custom Dashboard Card
1. Implement `DashboardModule` with a unique `id`, `preferredSlot` (`HERO_PRIMARY` or `SECONDARY_GRID`), and `@Composable fun Content(context: DashboardContext, modifier: Modifier)`.
2. Call `moduleRegistry.registerModule(MyCustomModule())` in `DriveDashContainer`.
3. The launcher renders it automatically and adds a toggle switch in **Settings → Dashboard Modules**.
