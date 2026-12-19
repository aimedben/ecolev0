# Keep Cast OptionsProvider referenced via AndroidManifest meta-data
-keep class com.example.cast.HorizonCastOptionsProvider { *; }

# Keep kotlinx.serialization companions and serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.**$$serializer { *; }
-keepclassmembers class com.example.** {
    *** Companion;
}

# Keep Room generated database implementation
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *

# Suppress harmless optional desktop/test warnings during R8 minification
-dontwarn java.awt.**
-dontwarn javax.imageio.**
-dontwarn org.slf4j.**
