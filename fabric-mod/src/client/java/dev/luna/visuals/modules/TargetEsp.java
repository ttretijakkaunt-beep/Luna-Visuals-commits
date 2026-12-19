package dev.luna.visuals.modules;

import dev.luna.visuals.core.Category;
import dev.luna.visuals.core.Module;
import dev.luna.visuals.settings.ModeSetting;
import dev.luna.visuals.util.Render2D;
import dev.luna.visuals.util.Theme;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;

/** Safe crosshair-only target card; it does not search through walls. */
public final class TargetEsp extends Module {
    private final ModeSetting style = add(new ModeSetting("Style", "Focus", "Focus", "Vortex"));

    public TargetEsp() {
        super("Target ESP", "Shows details only for the entity under the crosshair", Category.HUD);
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        Entity target = mc.crosshairPickEntity;
        if (mc.player == null || target == null || !target.isAlive() || target.isRemoved()) return;
        String name = target.getDisplayName().getString();
        String distance = String.format(java.util.Locale.ROOT, "%.1f m", mc.player.distanceTo(target));
        int width = Math.max(112, Render2D.textWidth(name) + Render2D.textWidth(distance) + 34);
        int x = (g.guiWidth() - width) / 2;
        int y = g.guiHeight() / 2 + 28;
        int accent = style.is("Vortex") ? Theme.lerp(Theme.accent(), 0xFF55D9D0,
                (float) ((Math.sin(System.nanoTime() / 350_000_000.0) + 1) * 0.5)) : Theme.accent();
        Render2D.roundRect(g, x, y, width, 25, 4, 0xE90B0714);
        Render2D.outline(g, x, y, width, 25, Theme.withAlpha(accent, 0xD0));
        Render2D.rect(g, x + 5, y + 5, 2, 15, accent);
        Render2D.text(g, name, x + 12, y + 5, Theme.TEXT);
        Render2D.text(g, distance, x + width - Render2D.textWidth(distance) - 7, y + 5, Theme.TEXT_DIM, false);
    }
}
