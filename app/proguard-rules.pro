# WebView JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep kotlinx.serialization generated serializers.
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.vidyalayaa.app.**$$serializer { *; }
-keepclassmembers class com.vidyalayaa.app.** { *** Companion; }
-keepclasseswithmembers class com.vidyalayaa.app.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.vidyalayaa.app.data.model.** { *; }

# OkHttp / Conscrypt
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Firebase Messaging & Google Identity Credential Manager
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**

# Coil
-dontwarn coil.**

# Tink used by AndroidX security primitives
-keep class com.google.crypto.tink.** { *; }
-dontwarn com.google.crypto.tink.**
