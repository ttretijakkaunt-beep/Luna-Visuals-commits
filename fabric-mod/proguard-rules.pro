# Preserve JVM attributes needed for Fabric, mixins, Kotlin, and reflection.
-keepattributes *
-dontshrink
-dontoptimize
-dontpreverify
-dontwarn
-ignorewarnings
-allowaccessmodification
# Deeper member renaming: eligible members get short, overloaded names, and
# string constants that reference renamed classes are rewritten. Shrink and
# optimization stay disabled because Mixin targets and Gson-reflected data
# classes cannot be runtime-verified outside a running game.
-overloadaggressively
-adaptclassstrings

# Leave bundled third-party bytecode untouched; obfuscate all Angel-owned classes.
-keep class !com.angelvisuals.** { *; }
-repackageclasses x

# Loader contracts need stable class names, not frozen implementations.
-keepnames class com.angelvisuals.client.AngelVisuals
-keepclassmembers class com.angelvisuals.client.AngelVisuals {
    public <init>();
    public void onInitialize();
}
-keepnames class com.angelvisuals.client.api.injection.**

# Mixin callback/target member names are runtime selectors; helper members remain obfuscatable.
-keepclassmembers class com.angelvisuals.client.api.injection.** {
    @org.spongepowered.asm.mixin.Shadow <fields>;
    @org.spongepowered.asm.mixin.Shadow <methods>;
    @org.spongepowered.asm.mixin.Overwrite <methods>;
    @org.spongepowered.asm.mixin.injection.Inject <methods>;
    @org.spongepowered.asm.mixin.injection.Redirect <methods>;
    @org.spongepowered.asm.mixin.injection.ModifyArg <methods>;
    @org.spongepowered.asm.mixin.injection.ModifyArgs <methods>;
    @org.spongepowered.asm.mixin.injection.ModifyVariable <methods>;
    @org.spongepowered.asm.mixin.injection.ModifyConstant <methods>;
    @com.llamalad7.mixinextras.injector.ModifyExpressionValue <methods>;
    @com.llamalad7.mixinextras.injector.ModifyReturnValue <methods>;
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation <methods>;
    @org.spongepowered.asm.mixin.gen.Accessor <methods>;
    @org.spongepowered.asm.mixin.gen.Invoker <methods>;
}

# Preserve JSON-reflected data fields; helper methods and class names stay eligible for obfuscation.
-keepclassmembers class com.angelvisuals.client.modules.core.combat.killaura.rotation.neuro.** {
    <fields>;
}
