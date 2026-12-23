# Project-specific ProGuard/R8 rules for the release build.

# --- Retrofit (also keep the Kotlin metadata so suspend fun signatures survive) ---
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepattributes Exceptions
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-dontwarn retrofit2.KotlinExtensions
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep interface com.example.shalatku.data.ReminderApiService { *; }
-keep interface com.example.shalatku.data.PrayerScheduleApiService { *; }

# --- Gson (field names are matched by reflection, not by index -- keep them as-is) ---
-keepattributes *Annotation*
-keep class com.google.gson.** { *; }
-keep class com.google.gson.stream.** { *; }
-dontwarn com.google.gson.**
# Every class Gson deserializes directly from a network response.
-keep class com.example.shalatku.data.Reminder { <fields>; }
-keep class com.example.shalatku.data.TimingsResponse { <fields>; }
-keep class com.example.shalatku.data.TimingsData { <fields>; }
-keep class com.example.shalatku.data.QiblaResponse { <fields>; }
-keep class com.example.shalatku.data.QiblaData { <fields>; }

# --- Room (the AAR ships most of its own consumer rules; this covers the entities) ---
-keep class com.example.shalatku.data.PrayerLogEntry { *; }
-dontwarn androidx.room.**

# --- Play Services Location (reflection-based Parcelable creators) ---
-keep class com.google.android.gms.location.** { *; }
-dontwarn com.google.android.gms.**
