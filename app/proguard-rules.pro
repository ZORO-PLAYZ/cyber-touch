# Kotlinx serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**

-keepclassmembers class com.cybertouch.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.cybertouch.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# android-gif-drawable
-keep class pl.droidsonroids.gif.** { *; }
