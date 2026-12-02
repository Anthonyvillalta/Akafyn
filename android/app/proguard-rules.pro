# Kotlinx Serialization & Retrofit
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.finanza.data.remote.dto.**$$serializer { *; }
-keep,includedescriptorclasses class com.finanza.core.network.**$$serializer { *; }
-keepclassmembers class com.finanza.data.remote.dto.** { *** Companion; }
-keepclasseswithmembers class com.finanza.data.remote.dto.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.finanza.core.network.BigDecimalStringSerializer { *; }
-keepclassmembers class com.finanza.core.security.SessionModel { *** Companion; }
-keep,includedescriptorclasses class com.finanza.core.security.SessionModel$$serializer { *; }

# WorkManager & Hilt EntryPoint (Notificaciones Push en segundo plano)
-keep class * extends androidx.work.CoroutineWorker { *; }
-keep class * extends androidx.work.ListenableWorker { *; }
-keep class com.finanza.core.notifications.NotificationSyncWorker { *; }
-keep interface com.finanza.core.notifications.NotificationSyncWorker$NotificationWorkerEntryPoint { *; }

# DataStore enums
-keep enum com.finanza.core.datastore.AppThemeMode { *; }

# Google Tink / Android Keystore
-keep class com.google.crypto.tink.** { *; }
-dontwarn com.google.crypto.tink.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Retrofit & OkHttp
-keepattributes Signature
-keepattributes Exceptions
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**

# Eliminar logs de depuración en builds Release
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
