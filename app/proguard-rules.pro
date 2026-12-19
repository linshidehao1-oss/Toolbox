# Keep Kotlin Serialization routes, payloads, and serializers for R8 release builds
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.navigation.**$$serializer { *; }
-keepclassmembers class com.example.navigation.** {
    *** Companion;
}
-keepclassmembers class com.example.data.model.** {
    *** Companion;
}
-keep,includedescriptorclasses class com.example.data.model.**$$serializer { *; }

# Keep Room Database, DAOs, and Entities
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-dontwarn androidx.room.paging.**

# Keep AndroidX ViewModel / SavedState constructors used by viewModel(factory = ...)
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    <init>(...);
}

# Keep Kotlin Coroutines internal fields and suppress optional debug/JVM warnings
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.debug.**
-dontwarn sun.misc.Unsafe

-keep,includedescriptorclasses class com.example.network.**$$serializer { *; }
-keepclassmembers class com.example.network.** {
    *** Companion;
}

# OkHttp optional JVM TLS platforms
-dontwarn org.bouncycastle.jsse.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**

# ZXing QR generator
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**

# Jetpack Glance ActionCallback & Receivers
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver {
    public <init>();
}

# WorkManager Workers & Data classes
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(...);
}
-keep,includedescriptorclasses class com.example.data.**$$serializer { *; }
-keepclassmembers class com.example.data.** {
    *** Companion;
}

# Media3 ExoPlayer optional decoders & annotations
-dontwarn androidx.media3.**
-keepclassmembers class * implements androidx.media3.exoplayer.source.MediaSource$Factory {
    public <init>(...);
}

# CameraX optional warnings
-dontwarn androidx.camera.**
