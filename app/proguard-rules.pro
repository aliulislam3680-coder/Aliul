# Preserve line numbers and annotations for crash diagnostics and reflection.
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,*Annotation*,InnerClasses,EnclosingMethod

# Keep domain models & Room entities/DAOs inside com.example.data.
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keep class com.example.data.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# Keep Firebase AI Logic / App Check APIs.
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
