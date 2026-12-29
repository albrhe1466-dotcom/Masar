# Retrofit & Gson DTOs
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keep class com.masar.app.data.remote.dto.** { *; }
-keepclassmembers class com.masar.app.data.remote.dto.** { *; }
-keep @com.google.gson.annotations.SerializedName class * { *; }
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Room entities and DAOs
-keep class com.masar.app.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase

# Media3 & ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# OkHttp / Retrofit
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**

# FM Radio reflection bridge
-keep class com.masar.app.radio.** { *; }
