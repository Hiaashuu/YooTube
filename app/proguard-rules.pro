# R8 / ProGuard optimization for smaller release APK
-repackageclasses 'o'
-allowaccessmodification
-optimizationpasses 3

# Keep crash stack traces readable
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*,InnerClasses,EnclosingMethod,Signature,Exceptions

# NewPipeExtractor / Rhino / NanoJson / Jsoup (public API only so unused internals shrink)
-keep class org.schabi.newpipe.extractor.** { public *; }
-keep class com.grack.nanojson.** { public *; }
-keep class org.jsoup.** { public *; }
-keep class org.mozilla.javascript.** { public *; }
-keep class org.mozilla.classfile.ClassFileWriter
-dontwarn org.mozilla.javascript.tools.**
-dontwarn javax.script.**
-dontwarn java.beans.**
-dontwarn org.ietf.jgss.**
-dontwarn javax.annotation.**
-dontwarn jdk.dynalink.**
-dontwarn org.jsoup.**

# Kotlin & Coroutines
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**
-dontwarn kotlinx.coroutines.**
-keepclassmembers class kotlinx.coroutines.** { *; }

# AndroidX / Parcelable
-dontwarn androidx.**
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

# Strip debug/verbose/info android.util.Log calls in release
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
