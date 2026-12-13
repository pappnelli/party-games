# Ktor's server looks for a debugger through classes that Android does not have.
-dontwarn java.lang.management.**

# MediaPipe is called from its own native code and reads protocol buffers by reflection.
-keep class com.google.mediapipe.** { *; }
-keep class com.google.protobuf.** { *; }
-dontwarn com.google.mediapipe.**
-dontwarn com.google.protobuf.**
