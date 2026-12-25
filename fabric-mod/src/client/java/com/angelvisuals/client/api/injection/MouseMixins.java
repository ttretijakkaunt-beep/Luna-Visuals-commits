package com.angelvisuals.client.api.injection;

import com.angelvisuals.client.AngelVisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import net.minecraft.client.input.MouseInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class MouseMixins {

    @Inject(method = "onMouseButton", at = @At("HEAD"))
    private void onMouseButton(long window, MouseInput input, int action, CallbackInfo ci) {
        if (MinecraftClient.getInstance().currentScreen != null) return;
        if (action == org.lwjgl.glfw.GLFW.GLFW_PRESS) {
            AngelVisuals.getInstance().keyPressed(-100 + input.button());
        }
    }
}
