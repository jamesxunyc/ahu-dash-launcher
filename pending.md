# Pending Features & Roadmap — AHU Dash Launcher

**Current Version:** `v1.2` (`versionCode = 3`, `versionName = "1.2"`)

> **Strict Non-Goal:** AHU Dash Launcher will **never** include maps, routing, or turn-by-turn navigation. All features focus on real-time driving telemetry, vehicle diagnostics, media, hands-free communication, and cockpit ergonomics.

---

## Versioning & Release Policy

Whenever a completed feature change is substantial (such as shipping one of the core modules below or a major UI/UX overhaul):

1. **Roll the version number forward** in:
   - `app/build.gradle.kts` (`versionCode` +1, `versionName` bumped — e.g. `1.1` → `1.2` for major features, `2.0` for breaking/major redesigns)
   - Settings header subtitle in `app/src/main/kotlin/com/drivedash/launcher/ui/SettingsOverlay.kt`
2. **Update `README.md`**:
   - Update **Current Version**
   - Document the new feature(s) under **Key Features**
   - Add a new entry under **Changelog**
3. **Update `pending.md`**:
   - Check off completed items (`- [x]`) or archive them into the `README.md` changelog
   - Add newly discovered ideas or follow-up work
4. **Tag & release on GitHub**:
   - Create an annotated tag (`git tag -a vX.Y -m "AHU Dash Launcher vX.Y"`)
   - Push `main` and tag, rebuild the optimized release APK, and publish a GitHub Release

---

## Completed Core Modules (`v1.1`)

### Bluetooth OBD2 Port Reader (`:feature:obd2` — `Obd2AdapterContract`)
- [x] Discover and list paired Bluetooth ELM327 adapters (SPP / RFCOMM)
- [x] Auto-connect to the last-used OBD2 adapter on launcher start
- [x] Poll live standard PIDs into `TelemetryBus`:
  - [x] Engine RPM (`0x0C`)
  - [x] Vehicle speed (`0x0D`)
  - [x] Engine coolant temperature (`0x05`)
  - [x] Throttle position (`0x11`)
  - [x] Fuel tank level (`0x2F`)
  - [x] Battery voltage (`AT RV`)
  - [x] Calculated engine load (`0x04`)
- [x] Read and clear diagnostic trouble codes (Mode 03 / 04 DTCs)
- [x] Live OBD2 connection manager & adapter picker panel
- [ ] Optional human-readable DTC code dictionary lookup (e.g., `P0300` → "Random/Multiple Cylinder Misfire")
- [ ] Optional automatic fallback to OBD2 speed on the primary Speedometer when GPS signal is lost

### Local MP3 / USB Audio Player (`:feature:mp3` — `LocalMediaPlayerContract`)
- [x] Scan local device storage and attached USB drives via `MediaStore`
- [x] Background audio playback with `MediaPlayer` and `AudioManager` focus management
- [x] Large driver-friendly transport controls (Play/Pause, Previous/Next, Seek, Shuffle, Repeat)
- [x] Folder filter chips and track metadata display
- [ ] Upgrade playback backend to AndroidX Media3 / ExoPlayer with embedded album art & `MediaSession` steering-wheel keys
- [x] Mini Now-Playing dashboard cards for Music Player and FM / Radio

### FM / AM / DAB Radio Tuner (`:feature:radio` — `RadioTunerContract`)
- [x] FM / AM / DAB band switching, step/seek tuning, and horizontal frequency scale dial
- [x] 6 persistent favorite presets per band (tap to tune, long-press to save)
- [x] Extensible `ACTION_RADIO_TUNE` broadcast hook for head-unit MCU tuner bridges
- [x] Live internet `STREAM` radio playback with curated stations and custom stream editor
- [ ] Vendor-specific MCU serial/JNI tuner bridge plugin (e.g., FYT / MTC / Topway head units)

### Bluetooth Hands-Free Phone (`:feature:phone` — `HandsFreePhoneContract`)
- [x] Bluetooth HFP (`BluetoothHeadset`) connection state monitoring
- [x] Large driver-safe keypad with call timer, Mute, Speaker, Answer & Hang Up controls
- [x] Persistent Quick-Dial favorites and `CallLog` recent calls list
- [ ] Sync full Android phonebook contacts with search

---

## Cockpit UX & Telemetry Enhancements

- [x] Automatic Day / Night theme switching (offline GPS sunrise/sunset, Android system/headlights, or ambient light sensor with anti-flicker smoothing)
- [x] Maintenance & Service Reminders widget linked to odometer (`:feature:maintenance`)
- [x] Hands-Free Phone Quick-Dial dashboard card (`:feature:phone`)
- [x] Inclinometer & G-Force Meter widget (`:feature:inclinometer`)
- [x] Drive Time & Fatigue / Idle Tracker widget (`:feature:trip`)
- [ ] Configurable overspeed warning threshold and visual pulse on the speedometer arc
- [ ] Expanded hourly weather outlook when the Weather widget is resized to `Wide` or `Large`
- [ ] Persistent trip history log with CSV export
- [ ] Selectable cockpit accent color presets to match vehicle interior lighting
- [ ] Export / import dashboard layout and custom dock button configuration (JSON backup)
- [ ] Optional compact bottom media mini-bar for quick MP3 / Radio control from the dashboard
- [ ] On-device UI polish pass for low-resolution / ultrawide head unit screens (e.g., `1024×600`, `1280×480`, `1920×720`)
