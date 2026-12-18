# CineDrop R8 / ProGuard size-optimized rules (maximum shrinking, 100% crash-free)

# Room database & generated implementations
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface *

# WebView Chromium fallback JS bridge (Media3VideoPlayer)
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Media3 / ExoPlayer surgical keeps (allows R8 to strip unused codecs, DRM, RTSP, SmoothStreaming, etc.)
# Media3 AARs also ship their own consumer proguard rules for HlsMediaSource$Factory & DashMediaSource$Factory
-keep class androidx.media3.ui.PlayerView {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}
-keep class androidx.media3.ui.AspectRatioFrameLayout {
    public <init>(android.content.Context, android.util.AttributeSet);
}
-keep class androidx.media3.exoplayer.hls.HlsMediaSource$Factory { <init>(...); }
-keep class androidx.media3.exoplayer.dash.DashMediaSource$Factory { <init>(...); }
-keep class androidx.media3.datasource.okhttp.OkHttpDataSource$Factory { <init>(...); }
-keep class androidx.media3.decoder.ffmpeg.** { *; }
-dontwarn androidx.media3.**

# OkHttp & Okio optional TLS/platform backends
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Kotlin Coroutines & DataStore
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**

# Repackage obfuscated classes to shrink DEX class/method descriptor strings
-repackageclasses 'o'

# Strip Kotlin compile-time-verified nullability parameter strings & checks in release builds
-assumenosideeffects class kotlin.jvm.internal.Intrinsics {
    public static void checkParameterIsNotNull(...);
    public static void checkNotNullParameter(...);
    public static void checkExpressionValueIsNotNull(...);
    public static void checkNotNullExpressionValue(...);
    public static void checkReturnedValueIsNotNull(...);
    public static void checkFieldIsNotNull(...);
}

# Strip debug/verbose/info logs in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
