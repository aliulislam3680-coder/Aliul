# Preserve line numbers and annotations for crash diagnostics and reflection.
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,*Annotation*,InnerClasses,EnclosingMethod

# Keep Firestore / domain models annotated with @Keep or inside com.example.data.
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keep class com.example.data.** { *; }

# Keep Firebase Auth / Firestore / AI Logic public APIs and Google Play Services callbacks.
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keep class androidx.credentials.** { *; }
-dontwarn androidx.credentials.**
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn com.google.android.libraries.identity.googleid.**
