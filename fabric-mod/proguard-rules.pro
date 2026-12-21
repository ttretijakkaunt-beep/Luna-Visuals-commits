# Preserve JVM attributes needed for Fabric, mixins, Kotlin, and reflection.
-keepattributes *
-dontshrink
-dontoptimize
-dontpreverify
-dontwarn
-ignorewarnings
-allowaccessmodification

# Leave bundled third-party bytecode untouched; obfuscate all Luna-owned classes.
-keep class !com.lunavisuals.** { *; }
-repackageclasses x

# Fabric metadata names the initializer and the Mixin config lists Mixin classes.
# Those identifiers are loader contracts; all other implementation classes are eligible.
-keep class com.lunavisuals.client.LunaVisuals { *; }
-keep class com.lunavisuals.client.api.injection.** { *; }

# Preserve only JSON-reflected data fields; their data names are part of saved model files.
-keepclassmembers class com.lunavisuals.client.modules.core.combat.killaura.rotation.neuro.** {
    <fields>;
}
