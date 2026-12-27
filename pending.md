# Pending Features & Roadmap — AHU Dash Launcher

**Current Version:** `v1.0` (`versionCode = 1`, `versionName = "1.0"`)

> **Strict Non-Goal:** AHU Dash Launcher will **never** include maps, routing, or turn-by-turn navigation. All features focus on real-time driving telemetry, vehicle diagnostics, media, hands-free communication, and cockpit ergonomics.

---

## Versioning & Release Policy

Whenever a completed feature change is substantial (such as shipping one of the core modules below or a major UI/UX overhaul):

1. **Roll the version number forward** in:
   - `app/build.gradle.kts` (`versionCode` +1, `versionName` bumped — e.g. `1.0` → `1.1` for major features, `2.0` for breaking/major redesigns)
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
   - Push `main` and tag, rebuild the APK, and publish a GitHub Release

---

## Planned Core Modules

### Bluetooth OBD2 Port Reader (`Obd2AdapterContract`)
- [ ] Discover and pair Bluetooth ELM327 adapters (SPP / BLE)
- [ ] Auto-connect to the last-used OBD2 adapter on launcher start
- [ ] Poll live standard PIDs into `TelemetryBus`:
  - [ ] Engine RPM (`0x0C`)
  - [ ] Vehicle speed fallback when GPS signal is weak (`0x0D`)
  - [ ] Engine coolant temperature (`0x05`)
  - [ ] Throttle position (`0x11`)
  - [ ] Fuel tank level (`0x2F`)
  - [ ] Battery voltage (`AT RV`)
  - [ ] Calculated engine load (`0x04`)
- [ ] Read and clear diagnostic trouble codes (DTCs) with human-readable descriptions
- [ ] Live OBD2 connection status & adapter selector in Settings

### Local MP3 / USB Audio Player (`LocalMediaPlayerContract`)
- [ ] Scan local device storage and attached USB drives for MP3/audio folders
- [ ] Background audio playback backed by AndroidX Media3 / ExoPlayer
- [ ] Large driver-friendly transport controls (Play/Pause, Previous/Next, Seek, Shuffle, Repeat)
- [ ] Album art and track metadata display
- [ ] Steering-wheel media key support (`MediaSession`)
- [ ] Optional mini Now-Playing dashboard card

### FM / AM / DAB Radio Tuner (`RadioTunerContract`)
- [ ] Head unit hardware tuner integration (FM / AM / DAB bands)
- [ ] Manual frequency tuning and auto-seek up/down
- [ ] Configurable favorite station presets
- [ ] RDS station name and scrolling radio text display
- [ ] Quick mute toggle

### Bluetooth Hands-Free Phone (`HandsFreePhoneContract`)
- [ ] Bluetooth HFP connection state monitoring
- [ ] Large driver-safe dial pad
- [ ] Quick-dial favorites and recent calls list
- [ ] Incoming / active call overlay (Answer, Hang Up, Mute, Call Timer)

---

## Cockpit UX & Telemetry Enhancements

- [ ] Automatic Day / Night theme switching (driven by Open-Meteo `is_day` sunrise/sunset data or Android system night mode)
- [ ] Configurable overspeed warning threshold and visual pulse on the speedometer arc
- [ ] Expanded hourly weather outlook when the Weather widget is resized to `Wide` or `Large`
- [ ] Persistent trip history log with CSV export
- [ ] Selectable cockpit accent color presets to match vehicle interior lighting
- [ ] Export / import dashboard layout and custom dock button configuration (JSON backup)
- [ ] Optional compact bottom media mini-bar once MP3 / Radio modules are implemented
- [ ] On-device UI polish pass for low-resolution / ultrawide head unit screens (e.g., `1024×600`, `1280×480`, `1920×720`)
