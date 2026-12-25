# Keep Kotlinx Serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.sicdub.piboom.model.**$$serializer { *; }
-keepclassmembers class com.sicdub.piboom.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.sicdub.piboom.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
