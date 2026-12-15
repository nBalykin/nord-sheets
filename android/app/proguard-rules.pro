# Keep Kotlin Serialization models and serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.nordsheets.stage4.model.**$$serializer { *; }
-keepclassmembers class com.nordsheets.stage4.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.nordsheets.stage4.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.nordsheets.stage4.model.** { *; }

# Keep OkHttp / Jsoup
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.jsoup.**
