# keep generated serializers (nav routes, json columns)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers @kotlinx.serialization.Serializable class ru.home.tools.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
