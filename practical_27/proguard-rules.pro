# Правила R8 для release-збірки «АЕС-Монітор».
# Compose, AndroidX і Kotlin постачають власні consumer-правила, тому додаткових keep майже не потрібно.

# Зберегти номери рядків у стеку помилок (для аналізу збоїв), але приховати імена файлів
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Enum-класи моделей використовуються через valueOf()/entries — залишаємо їх методи
-keepclassmembers enum ua.kpi.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Видалити виклики Log.d/Log.v з release-коду
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}
