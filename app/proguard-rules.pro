# ==============================================================================
# ProGuard / R8 Rules for My Activity - Sandeep Sir OS
# ==============================================================================

# Preserve stack trace readability & generic/annotation metadata
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,AnnotationDefault
-renamesourcefileattribute SourceFile

# AndroidX Keep annotations
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep <init>(...);
    @androidx.annotation.Keep <fields>;
    @androidx.annotation.Keep <methods>;
}

# App entry points, Services, and Manifest-referenced components
-keep public class com.example.MainActivity { *; }
-keep public class com.example.features.music.playback.MusicPlaybackService { *; }
-keep public class com.example.features.music.nowplaying.ExternalMediaListenerService { *; }
-keep public class * extends android.app.Service { *; }
-keep public class * extends android.service.notification.NotificationListenerService { *; }

# Keep app data models (Room, Firestore, DataStore, Navigation routes)
-keep class com.example.core.data.local.** { *; }
-keep class com.example.core.data.remote.** { *; }
-keep class com.example.core.navigation.AppRoute** { *; }

# Kotlinx Serialization (type-safe navigation & JSON persistence)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.**$$serializer { *; }
-keepclassmembers class com.example.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclassmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keep,includedescriptorclasses class <1>$$serializer { *; }
-keepclassmembers enum com.example.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Room Database & generated implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class * extends androidx.room.RoomDatabase_Impl { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.example.**_Impl { *; }
-dontwarn androidx.room.paging.**

# DataStore & Coroutines
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}
-dontwarn kotlinx.coroutines.debug.**

# Firebase, Firestore, Auth, App Check & Play Services
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn com.google.api.client.**
-dontwarn io.grpc.**
-dontwarn io.perfmark.**
-dontwarn javax.annotation.**

# Credential Manager & Google Identity
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**

# Media3 / ExoPlayer / MediaSession
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# CameraX & ML Kit Barcode Scanning
-keep class androidx.camera.** { *; }
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.odml.** { *; }
-dontwarn androidx.camera.**
-dontwarn com.google.mlkit.**

# Coil image loading
-keep class coil.** { *; }
-dontwarn coil.**
-dontwarn okio.**
-dontwarn okhttp3.**

# Suppress harmless warnings from transitive reflection/annotation libs
-dontwarn java.lang.instrument.**
-dontwarn sun.misc.Unsafe
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn com.google.j2objc.annotations.**
-dontwarn org.checkerframework.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn kotlin.reflect.**
