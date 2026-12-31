# R8 / ProGuard keep rules for Creditbuddy Android (H-09)
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

# Keep Firebase & Google Play Services models/annotations
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.android.gms.**

# Keep Room / SQLite entities & data models (Firestore deserialization + reflection)
-keep class in.org.creditbuddy.app.data.** { *; }

# Keep OkHttp / Okio clean
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Keep Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class in.org.creditbuddy.app.**$$serializer { *; }

# Keep Crashlytics stack traces readable
-renamesourcefileattribute SourceFile
