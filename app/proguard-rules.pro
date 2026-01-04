# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
-renamesourcefileattribute SourceFile

# ===== SecureNotepad Specific Rules =====

# Keep model classes (for potential JSON serialization)
-keep class pl.edu.pk.securenotepad.data.model.** { *; }

# Keep ViewModel classes (reflection by AndroidX)
-keep class * extends androidx.lifecycle.ViewModel { *; }

# Keep ViewModelFactory constructors
-keepclassmembers class * extends androidx.lifecycle.ViewModelProvider.Factory {
    <init>(...);
}

# Keep crypto-related classes (ensure security operations work correctly)
-keep class pl.edu.pk.securenotepad.data.crypto.** { *; }

# Keep repository classes (dependency injection)
-keep class pl.edu.pk.securenotepad.data.repository.** { *; }

# AndroidX lifecycle
-keep class androidx.lifecycle.** { *; }

# Suppress warnings for referenced libraries
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

