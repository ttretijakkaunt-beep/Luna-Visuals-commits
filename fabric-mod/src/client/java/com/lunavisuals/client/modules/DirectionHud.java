package com.lunavisuals.client.modules;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.settings.ModeSetting;
import com.lunavisuals.client.util.Render2D;
import com.lunavisuals.client.util.Theme;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Small compass strip showing the player's real view direction. */
public final class DirectionHud extends Module {
    private static final String[] DIRECTIONS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
    private final ModeSetting style = add(new ModeSetting("Style", "Compass", "Compass", "Compact"));

    public DirectionHud() {
        super("Direction", "Shows cardinal direction and yaw; drag it in chat", Category.HUD);
    }

    @Override public boolean isHudDraggable() { return true; }
    @Override public int getHudWidth(Minecraft mc) { return style.is("Compact") ? 76 : 150; }
    @Override public int getHudHeight(Minecraft mc) { return style.is("Compact") ? 20 : 28; }
    @Override public int getDefaultHudX(int screenWidth, Minecraft mc) { return (screenWidth - getHudWidth(mc)) / 2; }
    @Override public int getDefaultHudY(int screenHeight, Minecraft mc) { return 8; }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        if (mc.player == null) return;
        int width = getHudWidth(mc);
        int height = getHudHeight(mc);
        int x = hudX(getDefaultHudX(g.guiWidth(), mc), g.guiWidth(), mc);
        int y = hudY(getDefaultHudY(g.guiHeight(), mc), g.guiHeight(), mc);
        float yaw = wrap(mc.player.getYRot());
        String direction = DIRECTIONS[Math.floorMod(Math.round(yaw / 45f), DIRECTIONS.length)];
        Render2D.roundRect(g, x, y, width, height, 4, 0xC90B1020);
        Render2D.outline(g, x, y, width, height, Theme.withAlpha(Theme.accent(), 0x90));

        if (style.is("Compact")) {
            Render2D.text(g, direction, x + 8, y + 5, Theme.accent());
            String degree = String.format(java.util.Locale.ROOT, "%03d°", Math.round(yaw));
            Render2D.text(g, degree, x + width - Render2D.textWidth(degree) - 8, y + 5, Theme.TEXT, false);
            return;
        }

        int center = x + width / 2;
        Render2D.rect(g, center, y + 4, 1, height - 8, Theme.accent());
        for (int step = -3; step <= 3; step++) {
            float markYaw = wrap(yaw + step * 15f);
            int markX = center + step * 18;
            float nearest = Math.round(markYaw / 45f) * 45f;
            float error = Math.abs(markYaw - nearest);
            boolean cardinal = Math.min(error, 360f - error) < 1f;
            int lineH = step == 0 ? 7 : (cardinal ? 5 : 3);
            Render2D.rect(g, markX, y + 4, 1, lineH, Theme.withAlpha(cardinal ? Theme.TEXT : Theme.TEXT_DIM, 0xD0));
            if (cardinal) {
                String label = DIRECTIONS[Math.floorMod(Math.round(markYaw / 45f), DIRECTIONS.length)];
                Render2D.text(g, label, markX - Render2D.textWidth(label) / 2, y + 14,
                        step == 0 ? Theme.accent() : Theme.TEXT_DIM, false);
            }
        }
    }

    private static float wrap(float degrees) {
        float wrapped = degrees % 360f;
        return wrapped < 0 ? wrapped + 360f : wrapped;
    }
}
