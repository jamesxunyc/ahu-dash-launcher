# Preserve source file and line numbers for readable crash stack traces without debug overhead.
-keepattributes SourceFile,LineNumberTable

# Keep launcher entry points.
-keep public class com.drivedash.launcher.DriveDashApplication
-keep public class com.drivedash.launcher.MainActivity

# Keep enum values()/valueOf() for contract enums persisted in SharedPreferences and JSON.
-keepclassmembers enum com.drivedash.launcher.core.contracts.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep org.json classes referenced during weather/shortcut JSON serialization.
-keep class org.json.** { *; }
