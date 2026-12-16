# Bucetagram ProGuard rules

# TDLib is accessed from native code (libtdjson) through JNI and reflection.
# Keep the generated API surface and client bindings intact.
-keep class org.drinkless.tdlib.** { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}
-dontwarn org.drinkless.tdlib.**

# Preserve enum metadata used by Kotlin/Compose reflection-free lookups where needed.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
