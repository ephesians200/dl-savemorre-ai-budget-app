# SaveMorre ProGuard Rules

# Keep Kotlin serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.datalink.savemorre.**$$serializer { *; }
-keepclassmembers class com.datalink.savemorre.** { *** Companion; }
-keepclasseswithmembers class com.datalink.savemorre.** { kotlinx.serialization.KSerializer serializer(...); }

# Keep data models for Supabase deserialization
-keep class com.datalink.savemorre.data.models.** { *; }
-keep class com.datalink.savemorre.data.api.** { *; }

# Ktor
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**

# Supabase
-keep class io.github.jan.supabase.** { *; }
-dontwarn io.github.jan.supabase.**

# Coroutines
-keepclassmembernames class kotlinx.** { volatile <fields>; }

# Compose
-dontwarn androidx.compose.**
