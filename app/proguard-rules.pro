# Keep Kotlinx Serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.ultron.hud.data.**$$serializer { *; }
-keepclassmembers class com.ultron.hud.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.ultron.hud.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
