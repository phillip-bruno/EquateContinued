# Project specific rules, appended to proguard-android-optimize.txt.

# Keep file names and line numbers so Play Console can de-obfuscate crash
# stack traces using the mapping.txt bundled into the AAB.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Workaround for a release-only crash inside the fragment library.
-keep class androidx.fragment.app.** { *; }
