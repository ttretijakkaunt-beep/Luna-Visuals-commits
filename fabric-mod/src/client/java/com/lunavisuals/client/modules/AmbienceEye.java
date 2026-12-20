package com.lunavisuals.client.modules;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.settings.NumberSetting;
import com.lunavisuals.client.util.Render2D;
import com.lunavisuals.client.util.Theme;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Optional animated cosmic-eye HUD ambience; purely decorative and client-side. */
public final class AmbienceEye extends Module {
    private final NumberSetting scale = add(new NumberSetting("Scale", 46, 28, 80, 2));
    private float phase;

    public AmbienceEye() {
        super("Ambience: Eye", "Draws a subtle animated cosmic eye in the HUD", Category.CLIENT);
    }

    @Override
    public void onFrame(Minecraft mc, float deltaSeconds) {
        phase += deltaSeconds;
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        int size = scale.intValue();
        int x = g.guiWidth() - size - 14;
        int y = 40;
        int blink = (int) (Math.max(0, Math.sin(phase * 0.7)) * 4);
        Render2D.roundRect(g, x + size / 4, y + size / 3 + blink, size / 2, Math.max(2, size / 3 - blink * 2), 5,
                Theme.withAlpha(Theme.accent(), 0xB0));
        Render2D.roundRect(g, x + size / 3, y + size / 3 + blink + 2, size / 3, Math.max(2, size / 3 - blink * 2 - 4), 5, 0xE90B0714);
        int pupilX = x + size / 2 - 3 + (int) (Math.sin(phase * 0.5) * 4);
        Render2D.roundRect(g, pupilX, y + size / 2 - 3, 7, 7, 3, 0xFFE9D9FF);
        Render2D.roundRect(g, pupilX + 2, y + size / 2 - 1, 3, 3, 1, 0xFF0B0714);
        Render2D.text(g, "AMBIENCE", x + 1, y + size / 3 + 8, Theme.withAlpha(Theme.TEXT, 0xC0), false);
    }
}
