# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class ai.pocketops.wear.**$$serializer { *; }
-keepclassmembers class ai.pocketops.wear.** {
    *** Companion;
}
-keepclasseswithmembers class ai.pocketops.wear.** {
    kotlinx.serialization.KSerializer serializer(...);
}
