# Preserve Firestore @Keep models, Kotlin Serialization, and line numbers
-keepattributes Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable
-keepclassmembers class * {
    @androidx.annotation.Keep <init>(...);
}
-keep @androidx.annotation.Keep class * { *; }
