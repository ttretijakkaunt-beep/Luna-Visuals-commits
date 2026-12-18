package com.lunavisuals.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

public final class LunaVisualsClient implements ClientModInitializer {
    private static final ResourceLocation HUD_ID = ResourceLocation.fromNamespaceAndPath("luna_visuals", "hud");
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            ResourceLocation.fromNamespaceAndPath("luna_visuals", "visuals")
    );
    private static boolean hudEnabled = true;

    private static final KeyMapping TOGGLE_HUD = KeyBindingHelper.registerKeyMapping(new KeyMapping(
            "key.luna_visuals.toggle_hud",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT,
            CATEGORY
    ));

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (TOGGLE_HUD.consumeClick()) {
                hudEnabled = !hudEnabled;
            }
        });

        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                HUD_ID,
                LunaVisualsClient::renderHud
        );
    }

    private static void renderHud(GuiGraphicsExtractor graphics, DeltaTracker tickCounter) {
        Minecraft client = Minecraft.getInstance();
        if (!hudEnabled || client.player == null) {
            return;
        }

        int width = 144;
        int height = 48;
        int x = graphics.guiWidth() - width - 10;
        int y = 10;

        // ARGB colors are required by the modern HUD renderer.
        graphics.fill(x, y, x + width, y + height, 0xD9161B2A);
        graphics.fill(x, y, x + 2, y + height, 0xFF9C7BFF);
        graphics.fill(x + 2, y, x + width, y + 1, 0x668F78FF);

        graphics.text(client.font, "LUNA VISUALS", x + 9, y + 6, 0xFFFFFFFF, false);
        graphics.text(client.font, "XYZ  " + client.player.getBlockX() + "  "
                + client.player.getBlockY() + "  " + client.player.getBlockZ(),
                x + 9, y + 20, 0xFFE1E6F3, false);
        graphics.text(client.font, "HP  " + Math.round(client.player.getHealth()),
                x + 9, y + 34, 0xFFBCA8FF, false);
    }
}
