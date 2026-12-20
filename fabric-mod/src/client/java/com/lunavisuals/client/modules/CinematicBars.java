package com.lunavisuals.client.modules;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.settings.NumberSetting;
import com.lunavisuals.client.util.Render2D;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Reversible cinematic letterbox overlay; does not alter the game window or launch profile. */
public final class CinematicBars extends Module {
    private final NumberSetting height = add(new NumberSetting("Bar height", 14, 4, 48, 2));

    public CinematicBars() {
        super("Cinematic Bars", "Adds adjustable letterbox bars to the game view", Category.RENDER);
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        int bar = Math.min(height.intValue(), g.guiHeight() / 3);
        if (bar <= 0) return;
        Render2D.rect(g, 0, 0, g.guiWidth(), bar, 0xF0000000);
        Render2D.rect(g, 0, g.guiHeight() - bar, g.guiWidth(), bar, 0xF0000000);
    }
}
