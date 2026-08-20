# Add project specific ProGuard rules here.

# --- Retrofit ---
# Retrofit does reflection on generic parameters to pick the right converter
# for @Body/@Query/etc. Without these, R8 erases that info and requests like
# @Body FeedbackRequest resolve to "java.lang.Object" at runtime, failing
# with "Unable to create converter for class java.lang.Object" — this is
# exactly what broke feedback sending in the release build (worked fine in
# debug, where nothing is stripped).
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepattributes AnnotationDefault
-keepattributes Exceptions

-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn kotlin.Unit
-dontwarn retrofit2.KotlinExtensions

-keepclasseswithmembers,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-keepclassmembers,allowshrinking,allowoptimization class kotlin.coroutines.Continuation

# --- kotlinx.serialization ---
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.tomasz.brickscanner.**$$serializer { *; }
-keepclassmembers class com.tomasz.brickscanner.** {
    *** Companion;
}
-keepclasseswithmembers class com.tomasz.brickscanner.** {
    kotlinx.serialization.KSerializer serializer(...);
}
