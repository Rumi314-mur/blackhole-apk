# ProGuard / R8 rules for Black Hole Lab (v1.0.0)
-keepattributes *Annotation*

# Preserve Kotlin metadata & coroutines
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}
