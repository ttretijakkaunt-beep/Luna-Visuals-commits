package com.lunavisuals.client.modules;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.settings.ModeSetting;
import com.lunavisuals.client.util.Render2D;
import com.lunavisuals.client.util.Theme;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Styled information card for the block currently under the crosshair. */
public final class BlockOverlay extends Module {
    private final ModeSetting style = add(new ModeSetting("Style", "Energy", "Energy", "Fireflies"));

    public BlockOverlay() {
        super("Block Overlay", "Displays the targeted block and selected overlay style", Category.HUD);
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        if (mc.level == null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        String blockName = mc.level.getBlockState(hit.getBlockPos()).getBlock().getName().getString();
        String mode = style.get().toUpperCase(java.util.Locale.ROOT);
        int width = Math.max(120, Render2D.textWidth(blockName) + 38);
        int x = g.guiWidth() - width - 8;
        int y = g.guiHeight() - 38;
        int accent = style.is("Fireflies") ? 0xFFFFC36B : Theme.accent();
        Render2D.roundRect(g, x, y, width, 25, 4, 0xE90B0714);
        Render2D.outline(g, x, y, width, 25, Theme.withAlpha(accent, 0xD0));
        Render2D.text(g, blockName, x + 8, y + 4, Theme.TEXT);
        Render2D.text(g, mode, x + 8, y + 14, Theme.withAlpha(accent, 0xFF), false);
    }
}
