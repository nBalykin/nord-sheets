# Keep Kotlin Serialization models and serializers across all app packages (model.*, sync.*, etc.)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.nordsheets.stage4.**$$serializer { *; }
-keepclassmembers class com.nordsheets.stage4.** {
    *** Companion;
}
-keepclasseswithmembers class com.nordsheets.stage4.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class com.nordsheets.stage4.** { *; }

# Keep OkHttp / Jsoup optional platform dependencies quiet
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.jsoup.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**
