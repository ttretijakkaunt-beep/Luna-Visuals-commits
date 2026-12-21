# Preserve JVM metadata used by Fabric, mixins, Kotlin, and reflection.
-keepattributes *
-dontshrink
-dontoptimize
-dontpreverify
-dontwarn
-ignorewarnings

# Keep third-party packages and metadata names intact; only Luna-owned bytecode is renamed.
-keep class !com.lunavisuals.** { *; }
-keeppackagenames com.lunavisuals.**

# Fabric's entrypoint and Mixin classes are named in JSON resources.
-keep class com.lunavisuals.client.LunaVisuals { *; }
-keep class com.lunavisuals.client.api.injection.** { *; }

# Classes resolve bundled resources relative to their runtime class names.
-keep class com.lunavisuals.client.modules.core.combat.killaura.rotation.neuro.NeuroRotationManager { *; }
-keep class com.lunavisuals.client.api.nullcry.helper.other.SoundUtil { *; }

# Preserve reflective JSON model fields for existing Neuro model/config data.
-keepclassmembers class com.lunavisuals.client.modules.core.combat.killaura.rotation.neuro.** {
    <fields>;
}
