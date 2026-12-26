# Preserve coroutine, DataStore, Coil, Media3, and Biometric metadata for R8 release builds
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# DataStore
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Media3 ExoPlayer
-dontwarn androidx.media3.**
-keep class androidx.media3.exoplayer.** { *; }
-keep class androidx.media3.ui.** { *; }

# Coil
-dontwarn coil.**
-keep class coil.** { *; }

# Biometric
-keep class androidx.biometric.** { *; }
