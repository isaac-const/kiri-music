# Kiri Music: regras do R8

# Kuromoji lê o dicionário por classes e recursos do próprio jar.
-keep class com.atilika.kuromoji.** { *; }

# InnerTubeX não traz regras próprias: mantém os modelos e serializadores dos pedidos
# e respostas, que o Ktor procura em tempo de execução.
-keep class com.metrolist.innertubex.models.** { *; }
-keepclassmembers class com.metrolist.innertubex.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepattributes *Annotation*, InnerClasses, Signature
