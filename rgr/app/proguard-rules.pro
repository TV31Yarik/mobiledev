# R8 для release-збірки застосунку радіаційного моніторингу АЕС.
-keepattributes SourceFile,LineNumberTable,Signature,*Annotation*
-renamesourcefileattribute SourceFile

# Gson створює DTO рефлексією: зберігаємо поля класів мережевого шару
-keep class ua.kpi.rgr.data.remote.dto.** { *; }
# Retrofit читає узагальнені типи suspend-методів
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation

-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}
