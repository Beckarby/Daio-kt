# R8 / ProGuard rules for DAIO (Compose Multiplatform + Ktor + SQLDelight + kotlinx.serialization)

-keepattributes *Annotation*, InnerClasses, Signature, Exceptions, EnclosingMethod
-keepattributes SourceFile, LineNumberTable

# kotlinx.serialization
-keepclassmembers class **$$serializer { *; }
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.beckarby.daio.**$$serializer { *; }
-keep class com.beckarby.daio.core.network.dto.** { *; }
-keepclassmembers class com.beckarby.daio.** {
    *** Companion;
}
-dontwarn kotlinx.serialization.**

# Ktor
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-dontwarn java.lang.management.**
-keep class io.ktor.client.engine.okhttp.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**

# SQLDelight generated database + AndroidX SQLite
-keep class com.beckarby.daio.core.database.** { *; }
-dontwarn app.cash.sqldelight.**

# Compose resources are read by path from assets
-keep class org.jetbrains.compose.resources.** { *; }
-keep class daio_kt.**.generated.resources.** { *; }

# Coroutines
-dontwarn kotlinx.coroutines.debug.**
