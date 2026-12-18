# OkHttp / Conscrypt optional providers.
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn okhttp3.internal.platform.**

# Keep org.json (bundled with Android, nothing to do) and our data classes.
-keep class ai.enternalrev.assistant.** { *; }
