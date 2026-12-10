# Kotlin metadata is retained by the default AGP rules.
# Add app-specific release shrinking rules here as features are introduced.

# kotlinx.serialization: keep generated serializers so BookContentStore's
# chapter cache keeps working in minified (release) builds.
-keepattributes *Annotation*, InnerClasses, EnclosingMethod
-dontnote kotlinx.serialization.**
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class ** {
    kotlinx.serialization.KSerializer serializer(...);
}
