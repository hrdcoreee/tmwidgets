# Keep AppWidget providers, receivers, workers, and services referenced via reflection / manifest
-keep class com.tmwidgets.app.widget.** { *; }
-keep class com.tmwidgets.app.media.** { *; }

# Keep WorkManager CoroutineWorker constructors
-keepclassmembers class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Keep Kotlin Metadata & enum lookup helpers
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
