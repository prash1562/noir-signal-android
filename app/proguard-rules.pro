# Kotlin Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.aioutofbox.radar.data.remote.dto.**$$serializer { *; }
-keepclassmembers class com.aioutofbox.radar.data.remote.dto.** { *** Companion; }
-keep,includedescriptorclasses class com.aioutofbox.radar.data.seed.**$$serializer { *; }
-keepclassmembers class com.aioutofbox.radar.data.seed.** { *** Companion; }
-keepclasseswithmembers class com.aioutofbox.radar.** {
    @kotlinx.serialization.Serializable <fields>;
}

# Retrofit
-dontwarn okhttp3.**
-dontwarn okio.**
-keepattributes Signature, Exceptions
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# Room
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Media3
-keep class androidx.media3.** { *; }

# ONNX Runtime Android (Kitten TTS 2 Pico)
-keep class ai.onnxruntime.** { *; }
-dontwarn ai.onnxruntime.**
