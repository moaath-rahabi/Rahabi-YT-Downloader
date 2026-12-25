# youtubedl-android core & ffmpeg wrappers
-keep class com.yausername.** { *; }
-dontwarn com.yausername.**

# Jackson databind/annotations used internally by youtubedl-android (YoutubeDLUpdater, VideoInfo)
-keepattributes *Annotation*,EnclosingMethod,Signature,InnerClasses
-keep class com.fasterxml.jackson.** { *; }
-dontwarn com.fasterxml.jackson.**
-dontwarn org.w3c.dom.bootstrap.DOMImplementationRegistry
-dontwarn javax.xml.**
-dontwarn java.beans.**

# Apache Commons IO / Compress used by youtubedl-android archive extraction
-keep class org.apache.commons.** { *; }
-dontwarn org.apache.commons.**
-dontwarn org.tukaani.xz.**
