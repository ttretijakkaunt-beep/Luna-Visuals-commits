package com.lunavisuals.client.modules;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.settings.ModeSetting;
import com.lunavisuals.client.util.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;

/** Client-side outline for the single block the vanilla raycast is already targeting. */
public final class BlockOutline extends Module {
    private final ModeSetting style = add(new ModeSetting("Style", "Edge", "Edge", "Pulse", "Amber"));

    public BlockOutline() {
        super("Block Highlight", "Outlines only the block selected by the vanilla crosshair raycast", Category.RENDER);
    }

    public static void renderTargetBlock(WorldRenderContext context) {
        // Minecraft 1.21.11 moved world rendering to render-state submission. The
        // custom outline renderer must be migrated to that API before activation.
    }
}
