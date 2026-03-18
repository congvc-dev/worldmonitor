# WorldMonitor ProGuard rules

# Kotlin
-keep class kotlin.** { *; }
-keep class kotlinx.** { *; }

# Ktor
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**

# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class **$$serializer { CREATOR; }
-keep @kotlinx.serialization.Serializable class * { *; }
-keepclassmembers @kotlinx.serialization.Serializable class * {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}

# SQLDelight
-keep class app.worldmonitor.shared.data.local.** { *; }
-dontwarn app.cash.sqldelight.**

# Firebase
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# Koin
-keep class org.koin.** { *; }
-dontwarn org.koin.**

# MapLibre
-keep class org.maplibre.** { *; }
-dontwarn org.maplibre.**

# App models (keep all domain/data models for serialization)
-keep class app.worldmonitor.** { *; }

# Crashlytics — preserve stack traces
-keepattributes SourceFile,LineNumberTable
-keep public class * extends java.lang.Exception
-keep class com.google.firebase.crashlytics.** { *; }

# WorkManager
-keep class androidx.work.** { *; }
-dontwarn androidx.work.**
