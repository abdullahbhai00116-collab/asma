# Keep Vosk & JNA native JNI bindings
-keep class org.vosk.** { *; }
-keep class com.sun.jna.** { *; }
-keep class * implements com.sun.jna.** { *; }
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-dontwarn java.awt.**
-dontwarn com.sun.jna.**

# Keep Room entities & DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }

# Keep data models
-keep class com.example.data.model.** { *; }

# Keep OkHttp / Retrofit / Moshi
-dontwarn okhttp3.**
-dontwarn okio.**
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keep class com.squareup.moshi.** { *; }

# Keep ML Kit
-dontwarn com.google.mlkit.**
-keep class com.google.mlkit.** { *; }
