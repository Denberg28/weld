# Keep Kotlinx Serialization generated serializers for local offline profile models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.denberg28.weld.model.**$$serializer { *; }
-keepclassmembers class com.denberg28.weld.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.denberg28.weld.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
