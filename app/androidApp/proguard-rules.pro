# Koin: keep module definitions found via reflection
-keep class org.koin.** { *; }
-dontwarn org.koin.**

# kotlinx.serialization: keep generated serializers of app models
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class com.greenrobotdev.lordofthelinks.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-dontwarn kotlinx.serialization.**

# Room: entities are compiled in; nothing needed beyond defaults

# LiteRT-LM is called from native code and ships no rules of its own
-keep class com.google.ai.edge.litertlm.** { *; }
