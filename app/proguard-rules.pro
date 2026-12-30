# Keep kotlinx.serialization serializers used by Models.kt and ContentRepository.kt
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.cognitiveprep.app.model.**$$serializer { *; }
-keepclassmembers class com.cognitiveprep.app.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.cognitiveprep.app.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
