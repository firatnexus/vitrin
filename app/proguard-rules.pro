# Vitrin R8 rules. Most libraries (OkHttp, Coil, WorkManager, Compose, kotlinx.serialization)
# ship their own consumer rules; these cover what is specific to this app.

# kotlinx.serialization: keep generated serializers of our @Serializable models.
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-dontnote kotlinx.serialization.**
-keepclassmembers @kotlinx.serialization.Serializable class com.firatnexus.vitrin.** {
    *** Companion;
    static ** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.firatnexus.vitrin.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.firatnexus.vitrin.**$$serializer { *; }

# WorkManager creates the worker reflectively by class name.
-keep class com.firatnexus.vitrin.work.UpdateWorker { <init>(...); }

# Crash stack traces stay readable without shipping source names to logs.
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile
