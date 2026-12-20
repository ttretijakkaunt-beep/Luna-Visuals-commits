package com.lunavisuals.client.modules;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.settings.BooleanSetting;
import com.lunavisuals.client.settings.ModeSetting;
import com.lunavisuals.client.util.Render2D;
import com.lunavisuals.client.util.Theme;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Player health, armor and food bars in an independently movable HUD widget. */
public final class VitalsHud extends Module {
    private final BooleanSetting health = add(new BooleanSetting("Health", true));
    private final BooleanSetting armor = add(new BooleanSetting("Armor", true));
    private final BooleanSetting food = add(new BooleanSetting("Food", true));
    private final ModeSetting layout = add(new ModeSetting("Layout", "Stacked", "Stacked", "Horizontal"));

    private record Bar(String label, String value, float fraction, int color) {}

    public VitalsHud() {
        super("Vitals", "Player health, armor and hunger bars; drag it in chat", Category.HUD);
    }

    private List<Bar> bars(Minecraft mc) {
        List<Bar> result = new ArrayList<>(3);
        Player player = mc.player;
        if (player == null) return result;
        if (health.isOn()) {
            float max = Math.max(1f, player.getMaxHealth());
            float current = Math.max(0f, player.getHealth());
            result.add(new Bar("HP", String.format(Locale.ROOT, "%.0f / %.0f", current, max), current / max, 0xFFFF617E));
        }
        if (armor.isOn()) {
            int current = player.getArmorValue();
            result.add(new Bar("ARMOR", current + " / 20", current / 20f, 0xFF75BFFF));
        }
        if (food.isOn()) {
            int current = player.getFoodData().getFoodLevel();
            result.add(new Bar("FOOD", current + " / 20", current / 20f, 0xFFFFC36B));
        }
        return result;
    }

    @Override public boolean isHudDraggable() { return true; }

    @Override
    public int getHudWidth(Minecraft mc) {
        int count = bars(mc).size();
        if (count == 0) return 0;
        return layout.is("Horizontal") ? count * 88 + (count - 1) * 5 : 142;
    }

    @Override public int getHudHeight(Minecraft mc) {
        int count = bars(mc).size();
        if (count == 0) return 0;
        return layout.is("Horizontal") ? 34 : count * 17 + 8;
    }

    @Override public int getDefaultHudX(int screenWidth, Minecraft mc) { return (screenWidth - getHudWidth(mc)) / 2; }
    @Override public int getDefaultHudY(int screenHeight, Minecraft mc) { return screenHeight - getHudHeight(mc) - 46; }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        List<Bar> bars = bars(mc);
        if (bars.isEmpty()) return;
        boolean horizontal = layout.is("Horizontal");
        int width = getHudWidth(mc);
        int height = getHudHeight(mc);
        int x = hudX(getDefaultHudX(g.guiWidth(), mc), g.guiWidth(), mc);
        int y = hudY(getDefaultHudY(g.guiHeight(), mc), g.guiHeight(), mc);
        Render2D.roundRect(g, x, y, width, height, 4, 0xC90B1020);
        Render2D.outline(g, x, y, width, height, Theme.withAlpha(Theme.accent(), 0x90));

        for (int i = 0; i < bars.size(); i++) {
            Bar bar = bars.get(i);
            int bx = horizontal ? x + i * 93 : x + 7;
            int by = horizontal ? y + 4 : y + 4 + i * 17;
            int bw = horizontal ? 79 : width - 14;
            int labelY = by;
            String value = bar.value();
            Render2D.text(g, bar.label(), bx, labelY, bar.color(), false);
            Render2D.text(g, value, bx + bw - Render2D.textWidth(value), labelY, Theme.TEXT_DIM, false);
            int barY = by + 10;
            Render2D.roundRect(g, bx, barY, bw, 3, 1, 0x803D344A);
            int fill = Math.max(0, Math.min(bw, Math.round(bw * bar.fraction())));
            Render2D.roundRect(g, bx, barY, fill, 3, 1, bar.color());
        }
    }
}
