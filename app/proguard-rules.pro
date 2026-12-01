# kotlinx.serialization keeps its generated serializers via @Serializable.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class mk.display.app.data.remote.** {
    *** Companion;
}
-keepclasseswithmembers class mk.display.app.data.remote.** {
    kotlinx.serialization.KSerializer serializer(...);
}
