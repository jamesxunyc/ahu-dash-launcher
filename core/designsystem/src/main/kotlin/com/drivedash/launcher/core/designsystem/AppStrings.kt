package com.drivedash.launcher.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.drivedash.launcher.core.contracts.AppLanguage
import com.drivedash.launcher.core.contracts.AutoThemeTrigger
import com.drivedash.launcher.core.contracts.CompassStyle
import com.drivedash.launcher.core.contracts.DockButtonIcon
import com.drivedash.launcher.core.contracts.DockButtonSize
import com.drivedash.launcher.core.contracts.DockLabelSize
import com.drivedash.launcher.core.contracts.HeroWidthPreset
import com.drivedash.launcher.core.contracts.MaintenanceKind
import com.drivedash.launcher.core.contracts.ThemeMode
import com.drivedash.launcher.core.contracts.WeatherCondition
import com.drivedash.launcher.core.contracts.WidgetSizePreset
import java.util.Locale

@Immutable
interface AppStrings {
  // Common actions
  val close: String
  val cancel: String
  val save: String
  val reset: String
  val done: String
  val edit: String
  val refresh: String
  val open: String
  val confirmQuestion: String
  val tapToConfirm: String
  val grant: String
  val active: String
  val live: String
  val sim: String
  val wait: String
  val cached: String
  val offline: String
  val ready: String
  val playing: String
  val paused: String
  val idle: String
  val muted: String
  val mute: String
  val unmute: String
  val play: String
  val stop: String
  val all: String
  val on: String
  val off: String
  val widthLabel: String
  val fillSuffix: String

  // Dock & Top Status Strip
  val dockHome: String
  val dockApps: String
  val dockDemo: String
  val dockAuto: String
  val dockDay: String
  val dockNight: String
  val dockSet: String
  val dockMp3: String
  val dockRadio: String
  val dockPhone: String
  val dockObd2: String
  val statusSimulator: String
  val statusGpsNeeded: String
  val statusGpsLocked: String
  val statusSearchingGps: String
  val statusEditLayout: String
  val statusGrantGps: String
  val statusTryDemo: String
  val statusLayout: String
  val emptyModulesMessage: String

  // Settings
  val settingsTitle: String
  val settingsSubtitle: String
  val settingsSectionUnitsDisplay: String
  val settingsLanguage: String
  val systemDefaultLanguage: String
  val settingsMeasurementSystem: String
  val settingsImperial: String
  val settingsMetric: String
  val settingsCockpitTheme: String
  val themeAuto: String
  val themeDark: String
  val themeLight: String
  val settingsAutoThemeTrigger: String
  val triggerSunriseTitle: String
  val triggerSunriseDesc: String
  val triggerSystemTitle: String
  val triggerSystemDesc: String
  val triggerSensorTitle: String
  val triggerSensorDesc: String
  val noSensorBadge: String
  val settingsCompassStyle: String
  val compassRound: String
  val compassTape: String
  val settings24hClock: String
  val settings24hClockSub: String
  val settingsGpsTime: String
  val settingsKeepScreenOn: String
  val settingsKeepScreenOnSub: String
  val settingsSectionTelemetry: String
  val settingsDemoMode: String
  val settingsDemoModeSub: String
  val settingsShowDemoButton: String
  val settingsShowDemoButtonSub: String
  val settingsGpsPermission: String
  val settingsGpsGrantedSub: String
  val settingsGpsNotGrantedSub: String
  val statusGranted: String
  val settingsTotalOdometer: String
  val settingsTotalOdometerSub: String
  val settingsResetOdo: String
  val settingsSectionLayout: String
  val settingsAutoFill: String
  val settingsAutoFillSub: String
  val settingsSpeedoWidth: String
  val settingsResizeReorder: String
  val settingsSectionModules: String
  val settingsSectionDockSizing: String
  val settingsButtonSize: String
  val settingsShowDockLabels: String
  val settingsShowDockLabelsSub: String
  val settingsButtonTextSize: String
  val settingsSectionCustomDock: String
  val settingsNoCustomDock: String
  val settingsAddCustomDockButton: String
  val settingsSectionExtensions: String
  val stubBadge: String

  // Enum sizing & icons
  val sizeSmall: String
  val sizeMedium: String
  val sizeLarge: String
  val sizeXLarge: String
  val widgetHalf: String
  val widgetWide: String
  val widgetTall: String
  val widgetLarge: String
  val iconAppIcon: String
  val iconMusic: String
  val iconRadio: String
  val iconPhone: String
  val iconCar: String
  val iconCamera: String
  val iconChat: String
  val iconPodcast: String
  val iconStar: String
  val iconBolt: String

  // App Drawer & Dock Button Editor
  val appsTitle: String
  val appsPinHint: String
  val appsCountSuffix: String
  val appsDonePinning: String
  val appsPinToDock: String
  val appsNoneFound: String
  val dockEditorAddTitle: String
  val dockEditorEditTitle: String
  val dockEditorSubtitle: String
  val dockEditorSaveChanges: String
  val dockEditorAddToDock: String
  val dockEditorStep1: String
  val dockEditorSearchHint: String
  val dockEditorNoMatching: String
  val dockEditorCustomPkgLabel: String
  val dockEditorStep2: String
  val dockEditorPreviewBadge: String
  val dockEditorSelectAppPrompt: String
  val dockEditorTip: String
  val dockEditorButtonLabel: String
  val dockEditorLabelPlaceholder: String
  val dockEditorIconStyle: String
  val dockEditorPositionRemoval: String
  val dockEditorMoveUp: String
  val dockEditorMoveDown: String
  val dockEditorRemoveButton: String

  // Speedometer
  val speedoTitle: String
  val speedoSimActive: String
  val speedoLiveGps: String
  val speedoNoGpsFix: String
  val speedoAvgSpeed: String
  val speedoMaxSpeed: String
  val speedoAccuracy: String
  val speedoDemo: String

  // Trip Tracker
  val tripTitle: String
  val tripA: String
  val tripB: String
  val tripDriveTime: String
  val tripAvg: String
  val tripOdometer: String

  // Weather
  val weatherTitle: String
  val weatherAwaitingGps: String
  val weatherFeels: String
  val weatherWind: String
  val weatherHumidity: String
  val condClear: String
  val condPartlyCloudy: String
  val condCloudy: String
  val condFog: String
  val condDrizzle: String
  val condRain: String
  val condSnow: String
  val condThunderstorm: String
  val condUnknown: String

  // GPS Status
  val gpsTitle: String
  val gpsLocked: String
  val gpsSearching: String
  val gpsOff: String
  val gpsNoPermission: String
  val gpsQualityPermission: String
  val gpsQualityDisabled: String
  val gpsQualityAcquiring: String
  val gpsQualityExcellent: String
  val gpsQualityStrong: String
  val gpsQualityGood: String
  val gpsQualityFair: String
  val gpsQualityWeak: String
  val gpsSatsDetailSuffix: String
  val gpsGrantHint: String
  val gpsListeningPrefix: String
  val gpsSatellites: String
  val gpsAccuracy: String
  val gpsFixAge: String
  val gpsSource: String
  val gpsRawFix: String

  // Compass & Altitude
  val compassTitle: String
  val compassHeading: String
  val compassAltitude: String

  // OBD2
  val obd2CardTitle: String
  val obd2PanelTitle: String
  val obd2Connect: String
  val obd2Manage: String
  val obd2Disconnect: String
  val obd2Pairing: String
  val obd2Connected: String
  val obd2Disconnected: String
  val obd2Simulated: String
  val obd2EngineRpm: String
  val obd2Coolant: String
  val obd2Battery: String
  val obd2Throttle: String
  val obd2FuelLoad: String
  val obd2ObdSpeed: String
  val obd2SimStream: String
  val obd2TapConnectHint: String
  val obd2PairHint: String
  val obd2PairedAdapters: String
  val obd2BtPermissionHint: String
  val obd2GrantBt: String
  val obd2NoPaired: String
  val obd2LivePids: String
  val obd2DtcHeader: String
  val obd2ScanDtcs: String
  val obd2ClearDtcs: String
  val obd2ConfirmClear: String
  val obd2NoFaults: String
  val obd2ClearedMsg: String
  val obd2ConnectDtcHint: String

  // MP3 Player
  val mp3CardTitle: String
  val mp3PanelTitle: String
  val mp3NoTrackPlaying: String
  val mp3TapOpenHint: String
  val mp3NoTrackSelected: String
  val mp3TapSongHint: String
  val mp3Library: String
  val mp3Rescan: String
  val mp3Scanning: String
  val mp3PermissionHint: String
  val mp3GrantAudio: String
  val mp3EmptyLibraryHint: String
  val mp3IndexedSuffix: String

  // Radio Tuner
  val radioCardTitle: String
  val radioPanelTitle: String
  val radioTuner: String
  val radioBuffering: String
  val radioInternetRadio: String
  val radioLiveStream: String
  val radioSeek: String
  val radioStepDown: String
  val radioStepUp: String
  val radioStations: String
  val radioAddStream: String
  val radioName: String
  val radioStreamUrl: String

  // Hands-Free Phone
  val phonePanelTitle: String
  val phoneIncoming: String
  val phoneOnCall: String
  val phoneBtConnected: String
  val phoneStandby: String
  val phonePairHint: String
  val phoneSpeaker: String
  val phoneSpeakerOn: String
  val phoneAnswer: String
  val phoneHangUp: String
  val phoneEnterNumber: String
  val phoneCall: String
  val phoneFavorites: String
  val phoneRecents: String
  val phoneAdd: String
  val phoneGrantPerms: String
  val phoneNumber: String
  val phoneNoFavorites: String
  val phoneNoRecents: String
  val phoneNoRecentsPerm: String

  // Module & Extension descriptions (Settings lists)
  val modSpeedoSub: String
  val modTripSub: String
  val modWeatherSub: String
  val modGpsSub: String
  val modCompassSub: String
  val modMp3Sub: String
  val modRadioSub: String
  val modObd2Sub: String
  val extMp3Sub: String
  val extRadioSub: String
  val extPhoneSub: String
  val extObd2Sub: String

  // v1.2 Widgets: Phone Quick-Dial, Drive Session / Fatigue, Inclinometer & G-Force, Maintenance
  val phoneQuickDialTitle: String
  val phoneDialer: String
  val phoneQuickDialEmpty: String
  val phoneAddFavorites: String
  val driveSessionTitle: String
  val driveSessionDriving: String
  val driveSessionIdle: String
  val driveSessionTakeBreak: String
  val driveSessionRestRecommended: String
  val driveSessionTime: String
  val driveSessionMoving: String
  val driveSessionActivePct: String
  val driveSessionBreakAlert: String
  val motionTitle: String
  val motionGForce: String
  val motionTilt: String
  val motionPitch: String
  val motionRoll: String
  val motionLateral: String
  val motionLongitudinal: String
  val motionPeakG: String
  val motionZero: String
  val motionResetPeak: String
  val motionNoSensor: String
  val maintTitle: String
  val maintPanelTitle: String
  val maintOk: String
  val maintDueSoon: String
  val maintOverdue: String
  val maintLogService: String
  val maintOilChange: String
  val maintTireRotation: String
  val maintAirFilter: String
  val maintBrakeCheck: String
  val maintCustomService: String
  val maintLeftSuffix: String
  val maintOverdueSuffix: String
  val maintInterval: String
  val maintAddReminder: String
  val maintServiceName: String
  val maintEvery: String
  val maintAllGood: String
  val modPhoneQuickDialSub: String
  val modDriveSessionSub: String
  val modMotionSub: String
  val modMaintSub: String
  val extMaintSub: String

  fun maintenanceKindLabel(kind: MaintenanceKind): String = when (kind) {
    MaintenanceKind.OIL_CHANGE -> maintOilChange
    MaintenanceKind.TIRE_ROTATION -> maintTireRotation
    MaintenanceKind.AIR_FILTER -> maintAirFilter
    MaintenanceKind.BRAKE_CHECK -> maintBrakeCheck
    MaintenanceKind.CUSTOM -> maintCustomService
  }

  fun languageOptionLabel(language: AppLanguage): String = when (language) {
    AppLanguage.SYSTEM -> systemDefaultLanguage
    else -> language.nativeName
  }

  fun themeModeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.AUTO -> themeAuto
    ThemeMode.DARK -> themeDark
    ThemeMode.LIGHT -> themeLight
  }

  fun autoThemeTriggerLabel(trigger: AutoThemeTrigger): String = when (trigger) {
    AutoThemeTrigger.SUNRISE_SUNSET -> triggerSunriseTitle
    AutoThemeTrigger.SYSTEM_HEADLIGHTS -> triggerSystemTitle
    AutoThemeTrigger.LIGHT_SENSOR -> triggerSensorTitle
  }

  fun autoThemeTriggerDescription(trigger: AutoThemeTrigger): String = when (trigger) {
    AutoThemeTrigger.SUNRISE_SUNSET -> triggerSunriseDesc
    AutoThemeTrigger.SYSTEM_HEADLIGHTS -> triggerSystemDesc
    AutoThemeTrigger.LIGHT_SENSOR -> triggerSensorDesc
  }

  fun compassStyleLabel(style: CompassStyle): String = when (style) {
    CompassStyle.ROUND -> compassRound
    CompassStyle.TAPE -> compassTape
  }

  fun widgetSizeLabel(preset: WidgetSizePreset): String = when (preset) {
    WidgetSizePreset.COMPACT -> widgetHalf
    WidgetSizePreset.WIDE -> widgetWide
    WidgetSizePreset.TALL -> widgetTall
    WidgetSizePreset.LARGE -> widgetLarge
  }

  fun dockButtonSizeLabel(size: DockButtonSize): String = when (size) {
    DockButtonSize.COMPACT -> sizeSmall
    DockButtonSize.MEDIUM -> sizeMedium
    DockButtonSize.LARGE -> sizeLarge
    DockButtonSize.XLARGE -> sizeXLarge
  }

  fun dockLabelSizeLabel(size: DockLabelSize): String = when (size) {
    DockLabelSize.SMALL -> sizeSmall
    DockLabelSize.MEDIUM -> sizeMedium
    DockLabelSize.LARGE -> sizeLarge
    DockLabelSize.XLARGE -> sizeXLarge
  }

  fun dockButtonIconLabel(icon: DockButtonIcon): String = when (icon) {
    DockButtonIcon.APP_ICON -> iconAppIcon
    DockButtonIcon.MUSIC -> iconMusic
    DockButtonIcon.RADIO -> iconRadio
    DockButtonIcon.PHONE -> iconPhone
    DockButtonIcon.CAR -> iconCar
    DockButtonIcon.CAMERA -> iconCamera
    DockButtonIcon.CHAT -> iconChat
    DockButtonIcon.PODCAST -> iconPodcast
    DockButtonIcon.STAR -> iconStar
    DockButtonIcon.BOLT -> iconBolt
  }

  fun weatherConditionLabel(condition: WeatherCondition): String = when (condition) {
    WeatherCondition.CLEAR -> condClear
    WeatherCondition.PARTLY_CLOUDY -> condPartlyCloudy
    WeatherCondition.CLOUDY -> condCloudy
    WeatherCondition.FOG -> condFog
    WeatherCondition.DRIZZLE -> condDrizzle
    WeatherCondition.RAIN -> condRain
    WeatherCondition.SNOW -> condSnow
    WeatherCondition.THUNDERSTORM -> condThunderstorm
    WeatherCondition.UNKNOWN -> condUnknown
  }

  fun moduleTitle(id: String, fallback: String): String = when (id) {
    "speedometer" -> speedoTitle
    "trip_tracker" -> tripTitle
    "weather" -> weatherTitle
    "gps_status" -> gpsTitle
    "compass_altitude" -> compassTitle
    "mp3_now_playing" -> mp3CardTitle
    "radio_now_playing" -> radioCardTitle
    "obd2_diagnostics" -> obd2CardTitle
    "phone_quick_dial" -> phoneQuickDialTitle
    "drive_session" -> driveSessionTitle
    "inclinometer_gforce" -> motionTitle
    "maintenance_reminders" -> maintTitle
    else -> fallback
  }

  fun moduleSubtitle(id: String, fallback: String): String = when (id) {
    "speedometer" -> modSpeedoSub
    "trip_tracker" -> modTripSub
    "weather" -> modWeatherSub
    "gps_status" -> modGpsSub
    "compass_altitude" -> modCompassSub
    "mp3_now_playing" -> modMp3Sub
    "radio_now_playing" -> modRadioSub
    "obd2_diagnostics" -> modObd2Sub
    "phone_quick_dial" -> modPhoneQuickDialSub
    "drive_session" -> modDriveSessionSub
    "inclinometer_gforce" -> modMotionSub
    "maintenance_reminders" -> modMaintSub
    else -> fallback
  }

  fun extensionTitle(id: String, fallback: String): String = when (id) {
    "ext_mp3" -> mp3CardTitle
    "ext_radio" -> radioCardTitle
    "ext_phone" -> phonePanelTitle
    "ext_obd2" -> obd2PanelTitle
    "ext_maintenance" -> maintPanelTitle
    else -> fallback
  }

  fun extensionShortLabel(id: String, fallback: String): String = when (id) {
    "ext_mp3" -> dockMp3
    "ext_radio" -> dockRadio
    "ext_phone" -> dockPhone
    "ext_obd2" -> dockObd2
    "ext_maintenance" -> maintTitle
    else -> fallback
  }

  fun extensionSubtitle(id: String, fallback: String): String = when (id) {
    "ext_mp3" -> extMp3Sub
    "ext_radio" -> extRadioSub
    "ext_phone" -> extPhoneSub
    "ext_obd2" -> extObd2Sub
    "ext_maintenance" -> extMaintSub
    else -> fallback
  }
}

object EnglishStrings : AppStrings {
  override val close = "Close"
  override val cancel = "Cancel"
  override val save = "Save"
  override val reset = "Reset"
  override val done = "Done"
  override val edit = "Edit"
  override val refresh = "Refresh"
  override val open = "Open"
  override val confirmQuestion = "Confirm?"
  override val tapToConfirm = "Tap to Confirm"
  override val grant = "Grant"
  override val active = "ACTIVE"
  override val live = "LIVE"
  override val sim = "SIM"
  override val wait = "WAIT"
  override val cached = "CACHED"
  override val offline = "OFFLINE"
  override val ready = "READY"
  override val playing = "PLAYING"
  override val paused = "PAUSED"
  override val idle = "IDLE"
  override val muted = "Muted"
  override val mute = "Mute"
  override val unmute = "Unmute"
  override val play = "Play"
  override val stop = "Stop"
  override val all = "All"
  override val on = "ON"
  override val off = "OFF"
  override val widthLabel = "Width"
  override val fillSuffix = "Fill"

  override val dockHome = "Home"
  override val dockApps = "Apps"
  override val dockDemo = "Demo"
  override val dockAuto = "Auto"
  override val dockDay = "Day"
  override val dockNight = "Night"
  override val dockSet = "Set"
  override val dockMp3 = "MP3"
  override val dockRadio = "Radio"
  override val dockPhone = "Phone"
  override val dockObd2 = "OBD2"
  override val statusSimulator = "SIMULATOR"
  override val statusGpsNeeded = "GPS NEEDED"
  override val statusGpsLocked = "GPS LOCKED"
  override val statusSearchingGps = "SEARCHING GPS"
  override val statusEditLayout = "EDIT LAYOUT"
  override val statusGrantGps = "Grant GPS"
  override val statusTryDemo = "Try Demo"
  override val statusLayout = "Layout"
  override val emptyModulesMessage = "No dashboard modules enabled — open Settings to turn modules back on."

  override val settingsTitle = "Cockpit Settings"
  override val settingsSubtitle = "AHU Dash Launcher v1.2 • Real-time driving cockpit (no navigation)"
  override val settingsSectionUnitsDisplay = "Units & Display"
  override val settingsLanguage = "Language"
  override val systemDefaultLanguage = "System Default"
  override val settingsMeasurementSystem = "Measurement System"
  override val settingsImperial = "Imperial (MPH / °F)"
  override val settingsMetric = "Metric (KM/H / °C)"
  override val settingsCockpitTheme = "Cockpit Theme"
  override val themeAuto = "Auto"
  override val themeDark = "Dark"
  override val themeLight = "Daylight"
  override val settingsAutoThemeTrigger = "Auto Day/Night Trigger"
  override val triggerSunriseTitle = "Sunrise / Sunset"
  override val triggerSunriseDesc = "Offline GPS solar calculation (falls back to 7 AM – 7 PM without GPS)"
  override val triggerSystemTitle = "System / Headlights"
  override val triggerSystemDesc = "Follows Android night mode & head unit headlight signal"
  override val triggerSensorTitle = "Light Sensor"
  override val triggerSensorDesc = "Uses ambient light sensor with anti-flicker smoothing"
  override val noSensorBadge = "NO SENSOR"
  override val settingsCompassStyle = "Compass Widget Style"
  override val compassRound = "Round Compass"
  override val compassTape = "Horizontal Tape"
  override val settings24hClock = "24-Hour Clock"
  override val settings24hClockSub = "Use 24h military time in the status bar"
  override val settingsGpsTime = "Use GPS Date & Time"
  override val settingsKeepScreenOn = "Keep Screen On"
  override val settingsKeepScreenOnSub = "Prevent head unit display from sleeping"
  override val settingsSectionTelemetry = "Telemetry & Testing"
  override val settingsDemoMode = "Driving Simulator (Demo Mode)"
  override val settingsDemoModeSub = "Generate smooth speed, trip, GPS, compass, weather & OBD2 data"
  override val settingsShowDemoButton = "Show Demo Button in Dock"
  override val settingsShowDemoButtonSub = "Hide the Demo shortcut from the dock and status bar"
  override val settingsGpsPermission = "GPS Permission"
  override val settingsGpsGrantedSub = "Granted (speed, trip, GPS status, heading & weather)"
  override val settingsGpsNotGrantedSub = "Not granted yet"
  override val statusGranted = "GRANTED"
  override val settingsTotalOdometer = "Total Odometer"
  override val settingsTotalOdometerSub = "Clears lifetime tracked distance"
  override val settingsResetOdo = "Reset Odo"
  override val settingsSectionLayout = "Dashboard Layout & Sizing"
  override val settingsAutoFill = "Auto-Fill Empty Spaces"
  override val settingsAutoFillSub = "Stretch lone widgets to fill remaining row width automatically"
  override val settingsSpeedoWidth = "Speedometer Width"
  override val settingsResizeReorder = "Resize & Reorder Widgets"
  override val settingsSectionModules = "Dashboard Modules"
  override val settingsSectionDockSizing = "Dock Appearance & Sizing"
  override val settingsButtonSize = "Button Size"
  override val settingsShowDockLabels = "Show Button Text Labels"
  override val settingsShowDockLabelsSub = "Turn off for larger, cleaner icon-only dock buttons"
  override val settingsButtonTextSize = "Button Text Size"
  override val settingsSectionCustomDock = "Custom Dock Buttons"
  override val settingsNoCustomDock = "No custom app buttons added yet. Tap + Add Custom App Button below."
  override val settingsAddCustomDockButton = "+ Add Custom App Button"
  override val settingsSectionExtensions = "Dock Extensions"
  override val stubBadge = "STUB"

  override val sizeSmall = "Small"
  override val sizeMedium = "Medium"
  override val sizeLarge = "Large"
  override val sizeXLarge = "XL"
  override val widgetHalf = "Half"
  override val widgetWide = "Wide"
  override val widgetTall = "Tall"
  override val widgetLarge = "Large"
  override val iconAppIcon = "App Icon"
  override val iconMusic = "Music"
  override val iconRadio = "Radio"
  override val iconPhone = "Phone"
  override val iconCar = "Car"
  override val iconCamera = "Camera"
  override val iconChat = "Messages"
  override val iconPodcast = "Podcast"
  override val iconStar = "Favorite"
  override val iconBolt = "Quick"

  override val appsTitle = "Applications"
  override val appsPinHint = "Tap any app to pin or unpin it from the left dock"
  override val appsCountSuffix = "installed apps — tap to launch"
  override val appsDonePinning = "Done Pinning"
  override val appsPinToDock = "Pin to Dock"
  override val appsNoneFound = "No launchable apps found"
  override val dockEditorAddTitle = "Add Custom Dock Button"
  override val dockEditorEditTitle = "Edit Dock Button"
  override val dockEditorSubtitle = "Pick any installed app or enter a package ID, then customize its dock icon and label"
  override val dockEditorSaveChanges = "Save Changes"
  override val dockEditorAddToDock = "Add to Dock"
  override val dockEditorStep1 = "1. CHOOSE TARGET APP"
  override val dockEditorSearchHint = "Search installed apps"
  override val dockEditorNoMatching = "No matching installed apps — you can still enter a package ID below."
  override val dockEditorCustomPkgLabel = "Custom Package ID (optional)"
  override val dockEditorStep2 = "2. CUSTOMIZE BUTTON"
  override val dockEditorPreviewBadge = "DOCK PREVIEW"
  override val dockEditorSelectAppPrompt = "Select an app on the left"
  override val dockEditorTip = "Tip: Add, edit, reorder, or remove custom dock buttons anytime in Settings."
  override val dockEditorButtonLabel = "Button Label (short)"
  override val dockEditorLabelPlaceholder = "e.g. Spotify, Dashcam"
  override val dockEditorIconStyle = "Icon Style"
  override val dockEditorPositionRemoval = "Dock Position & Removal"
  override val dockEditorMoveUp = "Move Up"
  override val dockEditorMoveDown = "Move Down"
  override val dockEditorRemoveButton = "Remove Button from Dock"

  override val speedoTitle = "Speedometer"
  override val speedoSimActive = "SIMULATOR ACTIVE"
  override val speedoLiveGps = "LIVE GPS"
  override val speedoNoGpsFix = "NO GPS FIX"
  override val speedoAvgSpeed = "Avg Speed"
  override val speedoMaxSpeed = "Max Speed"
  override val speedoAccuracy = "Accuracy"
  override val speedoDemo = "DEMO"

  override val tripTitle = "Trip Tracker"
  override val tripA = "TRIP A"
  override val tripB = "TRIP B"
  override val tripDriveTime = "Drive Time"
  override val tripAvg = "Avg"
  override val tripOdometer = "Odometer"

  override val weatherTitle = "Weather"
  override val weatherAwaitingGps = "Awaiting GPS fix or Demo Mode for local weather"
  override val weatherFeels = "Feels"
  override val weatherWind = "Wind"
  override val weatherHumidity = "Humidity"
  override val condClear = "Clear"
  override val condPartlyCloudy = "Partly cloudy"
  override val condCloudy = "Cloudy"
  override val condFog = "Fog"
  override val condDrizzle = "Drizzle"
  override val condRain = "Rain"
  override val condSnow = "Snow"
  override val condThunderstorm = "Thunderstorm"
  override val condUnknown = "Unknown"

  override val gpsTitle = "GPS Status"
  override val gpsLocked = "LOCKED"
  override val gpsSearching = "SEARCHING"
  override val gpsOff = "GPS OFF"
  override val gpsNoPermission = "NO PERMISSION"
  override val gpsQualityPermission = "Permission Needed"
  override val gpsQualityDisabled = "Provider Disabled"
  override val gpsQualityAcquiring = "Acquiring Fix…"
  override val gpsQualityExcellent = "Excellent Signal"
  override val gpsQualityStrong = "Strong Signal"
  override val gpsQualityGood = "Good Signal"
  override val gpsQualityFair = "Fair Signal"
  override val gpsQualityWeak = "Weak Signal"
  override val gpsSatsDetailSuffix = "satellites in view"
  override val gpsGrantHint = "Grant location for speed, trip & signal"
  override val gpsListeningPrefix = "Listening on"
  override val gpsSatellites = "Satellites"
  override val gpsAccuracy = "Accuracy"
  override val gpsFixAge = "Fix Age"
  override val gpsSource = "Source"
  override val gpsRawFix = "RAW FIX"

  override val compassTitle = "Heading & Altitude"
  override val compassHeading = "Heading"
  override val compassAltitude = "Altitude"

  override val obd2CardTitle = "OBD2 Diagnostics"
  override val obd2PanelTitle = "Bluetooth ELM327 OBD2"
  override val obd2Connect = "Connect"
  override val obd2Manage = "Manage"
  override val obd2Disconnect = "DISCONNECT"
  override val obd2Pairing = "PAIRING"
  override val obd2Connected = "CONNECTED"
  override val obd2Disconnected = "DISCONNECTED"
  override val obd2Simulated = "SIMULATED"
  override val obd2EngineRpm = "Engine RPM"
  override val obd2Coolant = "Coolant"
  override val obd2Battery = "Battery"
  override val obd2Throttle = "Throttle"
  override val obd2FuelLoad = "Fuel / Load"
  override val obd2ObdSpeed = "OBD Speed"
  override val obd2SimStream = "Simulated ELM327 stream (Demo Mode)"
  override val obd2TapConnectHint = "Tap Connect to pair a Bluetooth ELM327 adapter"
  override val obd2PairHint = "Pair your ELM327 adapter in Android Bluetooth settings, then tap Connect"
  override val obd2PairedAdapters = "PAIRED ADAPTERS"
  override val obd2BtPermissionHint = "Bluetooth permission is required to list paired ELM327 adapters and open an SPP diagnostics stream."
  override val obd2GrantBt = "Grant Bluetooth Access"
  override val obd2NoPaired = "No paired Bluetooth devices found. Pair your ELM327 reader in Android Settings first."
  override val obd2LivePids = "LIVE ENGINE PIDS"
  override val obd2DtcHeader = "DIAGNOSTIC TROUBLE CODES (MODE 03 / 04)"
  override val obd2ScanDtcs = "Scan DTCs"
  override val obd2ClearDtcs = "Clear DTCs"
  override val obd2ConfirmClear = "Tap to Confirm Clear"
  override val obd2NoFaults = "No active fault codes."
  override val obd2ClearedMsg = "Fault codes cleared (Mode 04)."
  override val obd2ConnectDtcHint = "Connect your ELM327 reader to scan or clear check-engine fault codes."

  override val mp3CardTitle = "Music Player"
  override val mp3PanelTitle = "MP3 Audio Player"
  override val mp3NoTrackPlaying = "No track playing"
  override val mp3TapOpenHint = "Tap Open to browse MP3 files & folders"
  override val mp3NoTrackSelected = "No Track Selected"
  override val mp3TapSongHint = "Tap a song on the right to start playback"
  override val mp3Library = "LIBRARY"
  override val mp3Rescan = "Rescan"
  override val mp3Scanning = "Scanning…"
  override val mp3PermissionHint = "Allow audio storage access so AHU Dash Launcher can scan MP3 files from internal storage and USB drives."
  override val mp3GrantAudio = "Grant Audio Access"
  override val mp3EmptyLibraryHint = "Copy MP3 files to your device or USB drive and tap Rescan."
  override val mp3IndexedSuffix = "track(s) indexed from local & USB storage"

  override val radioCardTitle = "FM / Radio"
  override val radioPanelTitle = "Radio Tuner"
  override val radioTuner = "Tuner"
  override val radioBuffering = "BUFFER"
  override val radioInternetRadio = "Internet Radio"
  override val radioLiveStream = "Live Stream"
  override val radioSeek = "Seek"
  override val radioStepDown = "− Step"
  override val radioStepUp = "+ Step"
  override val radioStations = "STATIONS"
  override val radioAddStream = "+ Add Stream"
  override val radioName = "Name"
  override val radioStreamUrl = "Stream URL"

  override val phonePanelTitle = "Hands-Free Phone"
  override val phoneIncoming = "INCOMING"
  override val phoneOnCall = "ON CALL"
  override val phoneBtConnected = "BT CONNECTED"
  override val phoneStandby = "STANDBY"
  override val phonePairHint = "Pair a phone via Bluetooth HFP or use device calling"
  override val phoneSpeaker = "Speaker"
  override val phoneSpeakerOn = "Speaker On"
  override val phoneAnswer = "Answer"
  override val phoneHangUp = "Hang Up"
  override val phoneEnterNumber = "Enter number"
  override val phoneCall = "Call"
  override val phoneFavorites = "Favorites"
  override val phoneRecents = "Recents"
  override val phoneAdd = "+ Add"
  override val phoneGrantPerms = "Grant Phone & Call Log Permissions"
  override val phoneNumber = "Number"
  override val phoneNoFavorites = "No quick-dial favorites yet. Tap + Add to save a contact for one-tap calling."
  override val phoneNoRecents = "No recent calls found."
  override val phoneNoRecentsPerm = "Grant Phone & Call Log permissions to display recent calls."

  override val modSpeedoSub = "Live GPS digital gauge with average and peak speed"
  override val modTripSub = "Dual Trip A/B counters, drive time, and persistent odometer"
  override val modWeatherSub = "Keyless Open-Meteo local weather with offline cache"
  override val modGpsSub = "Satellite lock, signal strength, accuracy & fix diagnostics"
  override val modCompassSub = "Traditional round compass or heading tape with elevation (no map)"
  override val modMp3Sub = "Now-playing MP3 track status, progress & quick transport controls"
  override val modRadioSub = "Live FM/AM/DAB frequency or stream status & quick tuner controls"
  override val modObd2Sub = "Live ELM327 RPM, coolant, battery, throttle & DTC codes"
  override val extMp3Sub = "Local & USB music library with shuffle, repeat & folders"
  override val extRadioSub = "FM / AM / DAB tuner presets + live internet radio streams"
  override val extPhoneSub = "Bluetooth HFP hands-free dialer, favorites & recent calls"
  override val extObd2Sub = "Bluetooth ELM327 adapter pairing, live PIDs & fault codes"

  override val phoneQuickDialTitle = "Phone"
  override val phoneDialer = "Dialer"
  override val phoneQuickDialEmpty = "No quick-dial favorites yet"
  override val phoneAddFavorites = "+ Add Favorites"
  override val driveSessionTitle = "Drive Session"
  override val driveSessionDriving = "DRIVING"
  override val driveSessionIdle = "IDLE"
  override val driveSessionTakeBreak = "TAKE BREAK"
  override val driveSessionRestRecommended = "Rest break recommended"
  override val driveSessionTime = "Session Time"
  override val driveSessionMoving = "Moving"
  override val driveSessionActivePct = "Active"
  override val driveSessionBreakAlert = "Break"
  override val motionTitle = "Inclinometer & G-Force"
  override val motionGForce = "G-Force"
  override val motionTilt = "Tilt"
  override val motionPitch = "Pitch"
  override val motionRoll = "Roll"
  override val motionLateral = "Lat G"
  override val motionLongitudinal = "Lon G"
  override val motionPeakG = "Peak G"
  override val motionZero = "Zero"
  override val motionResetPeak = "Reset Peak"
  override val motionNoSensor = "No accelerometer sensor detected"
  override val maintTitle = "Maintenance"
  override val maintPanelTitle = "Service & Maintenance"
  override val maintOk = "OK"
  override val maintDueSoon = "DUE SOON"
  override val maintOverdue = "OVERDUE"
  override val maintLogService = "Log Service"
  override val maintOilChange = "Oil Change"
  override val maintTireRotation = "Tire Rotation"
  override val maintAirFilter = "Air Filter"
  override val maintBrakeCheck = "Brake Check"
  override val maintCustomService = "Custom Service"
  override val maintLeftSuffix = "left"
  override val maintOverdueSuffix = "overdue"
  override val maintInterval = "Interval"
  override val maintAddReminder = "+ Add Reminder"
  override val maintServiceName = "Service Name"
  override val maintEvery = "Every"
  override val maintAllGood = "All reminders up to date"
  override val modPhoneQuickDialSub = "One-tap favorite contacts & active Bluetooth call controls"
  override val modDriveSessionSub = "Moving vs idle split timer and rest-break fatigue alert"
  override val modMotionSub = "Pitch/roll tilt gauge and live lateral/longitudinal G-meter"
  override val modMaintSub = "Offline odometer countdowns for oil, tires & service"
  override val extMaintSub = "Manage vehicle service reminders and intervals"
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { EnglishStrings }
val LocalAppLocale = staticCompositionLocalOf { Locale.ENGLISH }

fun stringsFor(
  language: AppLanguage,
  systemLocale: Locale = Locale.getDefault(),
): AppStrings = when (language.resolveEffective(systemLocale)) {
  AppLanguage.ENGLISH -> EnglishStrings
  AppLanguage.CHINESE_SIMPLIFIED -> ChineseSimplifiedStrings
  AppLanguage.CHINESE_TRADITIONAL -> ChineseTraditionalStrings
  AppLanguage.SPANISH -> SpanishStrings
  AppLanguage.JAPANESE -> JapaneseStrings
  AppLanguage.KOREAN -> KoreanStrings
  AppLanguage.FRENCH -> FrenchStrings
  AppLanguage.GERMAN -> GermanStrings
  AppLanguage.SYSTEM -> EnglishStrings
}
