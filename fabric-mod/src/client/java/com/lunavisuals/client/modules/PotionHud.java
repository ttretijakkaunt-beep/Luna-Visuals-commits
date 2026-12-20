package com.lunavisuals.client.modules;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.settings.ModeSetting;
import com.lunavisuals.client.util.Render2D;
import com.lunavisuals.client.util.Theme;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Potion status HUD inspired by LynxWave's draggable effect widgets; all rendering is client-side. */
public final class PotionHud extends Module {
    private static final int ROW_HEIGHT = 18;
    private static final int MAX_ROWS = 8;
    private final ModeSetting style = add(new ModeSetting("Style", "Cards", "Cards", "Glass", "Compact"));

    public PotionHud() {
        super("Potions", "Lists active effects and remaining duration; drag it in chat", Category.HUD);
    }

    private List<MobEffectInstance> effects(Minecraft mc) {
        if (mc.player == null) return List.of();
        return mc.player.getActiveEffects().stream()
                .sorted(Comparator.comparing(effect -> effect.getEffect().value().getDisplayName().getString()))
                .limit(MAX_ROWS)
                .toList();
    }

    @Override public boolean isHudDraggable() { return true; }

    @Override
    public int getHudWidth(Minecraft mc) {
        int width = 0;
        for (MobEffectInstance effect : effects(mc)) {
            width = Math.max(width, Render2D.textWidth(effectName(effect)) + Render2D.textWidth(duration(effect)) + 28);
        }
        if (effects(mc).isEmpty()) return 0;
        int overflow = mc.player == null ? 0 : Math.max(0, mc.player.getActiveEffects().size() - effects(mc).size());
        if (overflow > 0) width = Math.max(width, Render2D.textWidth("+" + overflow + " more effects") + 16);
        return Math.max(118, width);
    }

    @Override public int getHudHeight(Minecraft mc) {
        int count = effects(mc).size();
        if (count == 0) return 0;
        int overflow = mc.player == null ? 0 : Math.max(0, mc.player.getActiveEffects().size() - count);
        return (count + (overflow > 0 ? 1 : 0)) * ROW_HEIGHT + (style.is("Compact") ? 0 : 6);
    }

    @Override public int getDefaultHudX(int screenWidth, Minecraft mc) { return screenWidth - getHudWidth(mc) - 8; }
    @Override public int getDefaultHudY(int screenHeight, Minecraft mc) { return 44; }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        List<MobEffectInstance> effects = effects(mc);
        if (effects.isEmpty()) return;

        int width = getHudWidth(mc);
        int height = getHudHeight(mc);
        int x = hudX(getDefaultHudX(g.guiWidth(), mc), g.guiWidth(), mc);
        int y = hudY(getDefaultHudY(g.guiHeight(), mc), g.guiHeight(), mc);
        boolean compact = style.is("Compact");
        int rowY = y + (compact ? 0 : 3);

        if (!compact) {
            int bg = style.is("Glass") ? 0xA80B1020 : 0xE90B0714;
            Render2D.roundRect(g, x, y, width, height, 4, bg);
            Render2D.outline(g, x, y, width, height, Theme.withAlpha(Theme.accent(), 0x90));
        }

        for (MobEffectInstance effect : effects) {
            int color = effect.getEffect().value().getColor() | 0xFF000000;
            if (compact) {
                Render2D.roundRect(g, x, rowY + 2, 2, 12, 1, color);
                Render2D.text(g, effectName(effect), x + 7, rowY + 4, Theme.TEXT);
                String time = duration(effect);
                Render2D.text(g, time, x + width - Render2D.textWidth(time) - 4, rowY + 4, Theme.TEXT_DIM, false);
            } else {
                Render2D.roundRect(g, x + 5, rowY + 4, 3, 10, 1, color);
                Render2D.text(g, effectName(effect), x + 13, rowY + 2, Theme.TEXT);
                String time = duration(effect);
                Render2D.text(g, time, x + width - Render2D.textWidth(time) - 7, rowY + 2, Theme.TEXT_DIM, false);
                int remaining = Math.max(1, Math.min(width - 18, effect.getDuration() / 20));
                Render2D.roundRect(g, x + 13, rowY + 12, width - 20, 2, 1, 0x703D344A);
                Render2D.roundRect(g, x + 13, rowY + 12, remaining, 2, 1, Theme.withAlpha(color, 0xD0));
            }
            rowY += ROW_HEIGHT;
        }

        int overflow = mc.player.getActiveEffects().size() - effects.size();
        if (overflow > 0) {
            Render2D.text(g, "+" + overflow + " more effects", x + 7, rowY + 4, Theme.TEXT_DIM, false);
        }
    }

    private static String effectName(MobEffectInstance effect) {
        String name = effect.getEffect().value().getDisplayName().getString();
        return effect.getAmplifier() > 0 ? name + " " + (effect.getAmplifier() + 1) : name;
    }

    private static String duration(MobEffectInstance effect) {
        int ticks = Math.max(0, effect.getDuration());
        int seconds = ticks / 20;
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }
}
