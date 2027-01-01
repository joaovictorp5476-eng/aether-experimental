# Project-specific ProGuard rules can be added here when needed.

# Flexmark's BitFieldSet reflects enum constant names at runtime.
# Keep its enum members stable in release builds.
-keepclassmembers enum com.vladsch.flexmark.** {
    *;
}

# Keep new experimental / overlay components (added for agent vScreen / Mika style features)
-keep class com.zhousl.aether.experimental.** { *; }
-keep class com.zhousl.aether.overlay.** { *; }
-keep class com.zhousl.aether.keepalive.** { *; }

# Keep existing Shizuku and Accessibility services (core of background screen + bubble)
-keep class com.zhousl.aether.phoneuse.PhoneUseAccessibilityService { *; }
-keep class com.zhousl.aether.agentmode.AetherAgentModeShizukuService { *; }
-keep class com.zhousl.aether.agentmode.AgentModeServiceLauncher { *; }
-keep class com.zhousl.aether.agentmode.AgentModeServiceStarter { *; }

# Keep Shizuku provider and related
-keep class rikka.shizuku.ShizukuProvider { *; }

# Keep native method entry points used via reflection/JNI
-keepclasseswithmembers class * {
    native <methods>;
}
