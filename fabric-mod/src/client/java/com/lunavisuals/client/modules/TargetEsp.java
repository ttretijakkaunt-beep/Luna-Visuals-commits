package com.lunavisuals.client.modules;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.settings.BooleanSetting;
import com.lunavisuals.client.settings.ModeSetting;
import com.lunavisuals.client.util.Anim;
import com.lunavisuals.client.util.Render2D;
import com.lunavisuals.client.util.Theme;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Crosshair-only target card; never searches through walls or changes gameplay. */
public final class TargetEsp extends Module {
    private final ModeSetting style = add(new ModeSetting("Style", "Focus", "Focus", "Vortex", "Glass"));
    private final BooleanSetting healthBar = add(new BooleanSetting("Health bar", true));
    private float healthProgress;

    public TargetEsp() {
        super("Target ESP", "Shows a compact target card for the entity under your crosshair; drag it in chat", Category.HUD);
    }

    private Entity target(Minecraft mc) {
        Entity entity = mc.crosshairPickEntity;
        return entity != null && entity.isAlive() && !entity.isRemoved() ? entity : null;
    }

    @Override public boolean isHudDraggable() { return true; }
    @Override public int getHudWidth(Minecraft mc) {
        Entity entity = target(mc);
        String name = entity == null ? "Unknown" : entity.getDisplayName().getString();
        return Math.max(126, Render2D.textWidth(name) + 48);
    }
    @Override public int getHudHeight(Minecraft mc) { return healthBar.isOn() ? 36 : 27; }
    @Override public int getDefaultHudX(int screenWidth, Minecraft mc) { return (screenWidth - getHudWidth(mc)) / 2; }
    @Override public int getDefaultHudY(int screenHeight, Minecraft mc) { return screenHeight / 2 + 29; }

    @Override
    public void onFrame(Minecraft mc, float deltaSeconds) {
        Entity entity = target(mc);
        float health = entity instanceof LivingEntity living && living.getMaxHealth() > 0
                ? Math.max(0f, Math.min(1f, living.getHealth() / living.getMaxHealth())) : 0f;
        healthProgress = Anim.approach(healthProgress, health, 12f, deltaSeconds);
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        Entity entity = target(mc);
        if (mc.player == null || entity == null) return;

        String name = entity.getDisplayName().getString();
        String distance = String.format(java.util.Locale.ROOT, "%.1f m", mc.player.distanceTo(entity));
        int width = getHudWidth(mc);
        int height = getHudHeight(mc);
        int x = hudX(getDefaultHudX(g.guiWidth(), mc), g.guiWidth(), mc);
        int y = hudY(getDefaultHudY(g.guiHeight(), mc), g.guiHeight(), mc);
        int accent = style.is("Vortex")
                ? Theme.lerp(Theme.accent(), 0xFF55D9D0,
                    (float) ((Math.sin(System.nanoTime() / 350_000_000.0) + 1) * 0.5))
                : Theme.accent();
        int background = style.is("Glass") ? 0xA80B1020 : 0xE90B0714;

        Render2D.roundRect(g, x, y, width, height, 5, background);
        Render2D.outline(g, x, y, width, height, Theme.withAlpha(accent, 0xD0));
        Render2D.roundRect(g, x + 7, y + 7, 15, 15, 4, Theme.withAlpha(accent, 0x45));
        String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
        Render2D.text(g, initial, x + 7 + (15 - Render2D.textWidth(initial)) / 2,
                y + 7 + (15 - Render2D.textHeight()) / 2, Theme.TEXT, false);

        int textX = x + 28;
        int distanceX = x + width - Render2D.textWidth(distance) - 7;
        int maxNameWidth = Math.max(16, distanceX - textX - 6);
        String shownName = trimToWidth(name, maxNameWidth);
        Render2D.text(g, shownName, textX, y + 7, Theme.TEXT);
        Render2D.text(g, distance, distanceX, y + 7, Theme.TEXT_DIM, false);

        if (healthBar.isOn()) {
            int barX = x + 7;
            int barY = y + height - 8;
            int barW = width - 14;
            if (entity instanceof LivingEntity living && living.getMaxHealth() > 0) {
                String hp = String.format(java.util.Locale.ROOT, "%.1f / %.1f HP", living.getHealth(), living.getMaxHealth());
                Render2D.text(g, hp, barX, y + 19, Theme.TEXT_DIM, false);
                int healthColor = Theme.lerp(0xFFFF586D, 0xFF6AE6A0, healthProgress);
                int fillWidth = Math.max(0, Math.min(barW, Math.round(barW * healthProgress)));
                Render2D.roundRect(g, barX, barY, barW, 3, 1, 0x803D344A);
                Render2D.roundRect(g, barX, barY, fillWidth, 3, 1, healthColor);
            } else {
                Render2D.text(g, "ENTITY", barX, y + 19, Theme.TEXT_DIM, false);
                Render2D.roundRect(g, barX, barY, barW, 3, 1, Theme.withAlpha(accent, 0xD0));
            }
        }
    }

    private static String trimToWidth(String text, int maxWidth) {
        if (Render2D.textWidth(text) <= maxWidth) return text;
        String ellipsis = "…";
        int end = text.length();
        while (end > 0 && Render2D.textWidth(text.substring(0, end) + ellipsis) > maxWidth) end--;
        return end == 0 ? ellipsis : text.substring(0, end) + ellipsis;
    }
}
