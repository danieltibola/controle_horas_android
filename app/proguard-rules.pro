# Regras de Ofuscação e Segurança OWASP

# 1. Ofuscação básica e otimização
-optimizationpasses 5
-allowaccessmodification
-dontpreverify
-repackageclasses ''
-allowaccessmodification

# 2. Preservar atributos de depuração mínimos (opcional, remova se quiser segurança máxima)
#-keepattributes SourceFile,LineNumberTable

# 3. Segurança: Impedir que nomes de classes e métodos de negócio sejam facilmente lidos
-flattenpackagehierarchy

# 4. Room Database: Necessário para o correto funcionamento do Room com ofuscação
-keep class * extends androidx.room.RoomDatabase
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>(...);
}
-keep class androidx.room.RoomDatabase

# 5. Entidades e DAOs: Preservar nomes para que o Room mapeie corretamente as tabelas
-keepclassmembers class com.example.controlehoras.data.local.entity.** { *; }
-keepclassmembers class com.example.controlehoras.data.local.dao.** { *; }

# 6. SQLCipher: Regras para criptografia do banco
-keep class net.sqlcipher.** { *; }
-keep class net.sqlcipher.database.** { *; }

# 7. Kotlin Coroutines: Evitar quebras em chamadas assíncronas
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembernames class kotlinx.coroutines.android.HandlerContext$HandlerPost {
    volatile android.os.Handler handler;
}

# 8. Jetpack Compose e Material 3
-keep class androidx.compose.material3.** { *; }
-keep class androidx.compose.ui.platform.** { *; }

# 9. Remoção de Logs em builds de Release (Opcional, mas recomendado)
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
    public static *** w(...);
    public static *** e(...);
}