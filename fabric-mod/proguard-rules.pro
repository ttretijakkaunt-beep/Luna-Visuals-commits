# Preserve JVM attributes needed for Fabric, mixins, Kotlin, and reflection.
-keepattributes *
-dontshrink
-dontoptimize
-dontwarn
-ignorewarnings
-allowaccessmodification

# Leave bundled third-party bytecode untouched; obfuscate all Angel-owned classes.
-keep class !com.angelvisuals.** { *; }
-repackageclasses x

# Loader contracts need stable class names, not frozen implementations.
# Keep the Fabric entrypoint bytecode intact: ProGuard can otherwise emit invalid
# exception-handler frames for its constructor/init bootstrap path.
-keep class com.angelvisuals.client.AngelVisuals { *; }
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
