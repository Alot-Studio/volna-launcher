# ==============================================================================
# Volna Launcher (studio.alot.volna.launcher) — Production R8 / ProGuard Rules
# ==============================================================================

# Preserve clean stacktrace line numbers for CrashGuard while stripping local file paths
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*,InnerClasses,EnclosingMethod,Signature

# 1. On-Device GigaAM Speech Engine (k2-fsa/sherpa-onnx JNI bridge)
# Native C++ libsherpa-onnx-jni.so accesses Kotlin/Java config classes & fields via JNI GetFieldID.
-keep class com.k2fsa.sherpa.onnx.** { *; }
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

# 2. Kotlinx Serialization (@Serializable launcher state, backup, config & VolnaPluginContract v1)
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class studio.alot.volna.launcher.**$$serializer { *; }
-keepclassmembers enum studio.alot.volna.launcher.** { *; }
-keepclassmembers class studio.alot.volna.launcher.** {
    *** Companion;
}
-keepclasseswithmembers class studio.alot.volna.launcher.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# 3. Core Android Manifest Entry Points & Isolated :safe Crash-Recovery Process
-keep class studio.alot.volna.launcher.core.HomeActivity { *; }
-keep class studio.alot.volna.launcher.core.SafeModeActivity { *; }
-keep class studio.alot.volna.launcher.core.VolnaDiagnosticsFileProvider { *; }
-keep class studio.alot.volna.launcher.core.LauncherNotificationService { *; }
-keep class studio.alot.volna.launcher.core.LauncherAccessibilityService { *; }
-keep class studio.alot.volna.launcher.wallpaper.VolnaAuroraLiveWallpaperService { *; }

# 4. Jetpack WindowManager Foldable Continuum OEM Extensions
-dontwarn androidx.window.extensions.**
-dontwarn androidx.window.sidecar.**

# 5. Apache Commons Compress (only tar, bzip2 & gzip are used for GigaAM model archives)
-dontwarn org.tukaani.xz.**
-dontwarn com.github.luben.zstd.**
-dontwarn org.brotli.dec.**
-dontwarn org.ow2.asm.**
-dontwarn javax.imageio.**
-dontwarn java.awt.**
-dontwarn org.apache.commons.io.**
-dontwarn org.apache.commons.codec.**

# 6. Android 8.0–12 (API 26–32) ART Class-Verification Isolation
# Prevent R8 from inlining or merging @RequiresApi / @DoNotInline API 28–33 helper classes
# (RuntimeShader, RenderEffect, VibrationEffect$Composition, VibrationAttributes, VibratorManager,
# ApplicationExitInfo, BiometricPrompt, RoleManager) into HomeActivity or Compose lambdas,
# eliminating NoClassDefFoundError on Android 8–12 (e.g. Huawei EMUI / Android 10 SDK 29).
-keep,allowshrinking class studio.alot.volna.launcher.**Api*Helper { *; }
-keepclassmembers class * {
    @androidx.annotation.DoNotInline *;
}
