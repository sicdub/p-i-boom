# Keep Kotlinx Serialization models & enums
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.sicdub.piboom.model.** { *; }

# Keep WebView @JavascriptInterface bridges
-keepattributes JavascriptInterface
-keepclassmembers class com.sicdub.piboom.web.** {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep WorkManager Workers instantiated via reflection
-keep class com.sicdub.piboom.notifications.** extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
