# --- Proteção VibeCast Studio ---

# Impede que classes de dados e seus membros sejam renomeados/ofuscados
-keep class com.nandohypesoft.vibecast.data.** { *; }
-keepattributes RuntimeVisibleAnnotations, AnnotationDefault, Signature, EnclosingMethod

# Proteção para Kotlin Serialization
-keepattributes *Annotation*, EnclosingMethod, Signature
-keep class * implements kotlinx.serialization.KSerializer { *; }
-keepclassmembers class ** {
    @kotlinx.serialization.Serializable *;
}
-keepnames @kotlinx.serialization.Serializable class *
-keepclassmembers @kotlinx.serialization.Serializable class * {
    *** Companion;
    *** serializer(...);
}

# Proteção crítica para WorkManager e Room Database (evita crash no startup)
-keep class androidx.work.impl.WorkDatabase { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase { *; }
-keep class androidx.sqlite.db.** { *; }

# Proteção para FFmpegKit (não pode ofuscar chamadas nativas JNI)
-keep class com.arthenica.ffmpegkit.** { *; }
-keep class com.moizhassan.ffmpeg.** { *; }

# Proteção para Media3/ExoPlayer
-keep class androidx.media3.** { *; }

# Remove logs de depuração automaticamente da versão final (segurança extra)
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}

# Impede a engenharia reversa de nomes de métodos sensíveis
-repackageclasses ''
-allowaccessmodification
