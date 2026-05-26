# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class ai.pocketops.phone.**$$serializer { *; }
-keepclassmembers class ai.pocketops.phone.** {
    *** Companion;
}
-keepclasseswithmembers class ai.pocketops.phone.** {
    kotlinx.serialization.KSerializer serializer(...);
}
