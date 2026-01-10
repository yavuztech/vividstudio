# Keep useful debug info for Crashlytics (mapping is uploaded by the plugin).
-keepattributes SourceFile,LineNumberTable,*Annotation*

# Avoid noisy warnings from common networking libraries.
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-dontwarn okio.**

# If you ever introduce Moshi codegen (@JsonClass(generateAdapter = true)),
# keep generated adapters (safe no-op if none exist).
-keep class **JsonAdapter { *; }
