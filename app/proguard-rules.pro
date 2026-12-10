-keepattributes *Annotation*
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepclassmembers class com.shqpyy.locationuploader.** { *; }
-dontwarn com.shqpyy.locationuploader.**
