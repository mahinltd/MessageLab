# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in C:\Users\MAHIN\AppData\Local\Android\Sdk/tools/proguard/proguard-android.txt
# You can edit the include path and order by changing the proguardFiles
# directive in build.gradle.

# Essential for Retrofit and Gson to handle generic types correctly in Release builds
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*

# Retain generic type information for ApiResponse and other network models
-keep class tech.messagelab.agent.core.network.** { *; }

# Retrofit 2 rules
-keep class retrofit2.** { *; }
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-dontwarn retrofit2.**

# Gson rules
-keep class com.google.gson.** { *; }
-keep class sun.misc.Unsafe { *; }
-dontwarn com.google.gson.**

# Keep OkHttp
-keep class okhttp3.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**

# Hilt rules
-keep class tech.messagelab.agent.**_HiltComponents* { *; }
-keep class tech.messagelab.agent.**_HiltModules* { *; }

# Preserve DTO field names even if @SerializedName is used (safety margin)
-keepclassmembers class tech.messagelab.agent.core.network.** {
    <fields>;
}

# Fix for "java.lang.Class cannot be cast to java.lang.reflect.ParameterizedType"
# This often happens when R8 tries to merge or flatten classes used as generic arguments.
# Removing aggressive optimizations that cause these reflection failures.
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*, RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, RuntimeVisibleTypeAnnotations
-keep class tech.messagelab.agent.core.network.** { *; }
-keep interface tech.messagelab.agent.core.network.** { *; }
-keepnames interface * {
    @retrofit2.http.* <methods>;
}
