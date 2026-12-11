# kotlinx.serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.citg.welcome.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.citg.welcome.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Retrofit / OkHttp
-keepattributes Signature, Exceptions
-dontwarn okhttp3.**
-dontwarn retrofit2.**

# Tink (used by androidx.security-crypto for the device token) refers to
# Error Prone's compile-time annotations, which aren't in the app: nothing
# uses them at run time.
-dontwarn com.google.errorprone.annotations.**
