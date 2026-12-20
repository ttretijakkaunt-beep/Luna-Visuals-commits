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
import net.minecraft.world.item.ItemStack;

/** Cosmetic, movable preview of the player's hotbar inventory. */
public final class InventoryHud extends Module {
    private static final int SLOT_W = 22;
    private static final int SLOT_STEP = 24;
    private final BooleanSetting selectedHighlight = add(new BooleanSetting("Highlight selected", true));
    private final ModeSetting style = add(new ModeSetting("Style", "Glass", "Glass", "Minimal"));

    public InventoryHud() {
        super("Inventory", "Movable preview of the nine hotbar slots; drag it in chat", Category.HUD);
    }

    @Override public boolean isHudDraggable() { return true; }
    @Override public int getHudWidth(Minecraft mc) { return SLOT_STEP * 8 + SLOT_W; }
    @Override public int getHudHeight(Minecraft mc) { return 27; }
    @Override public int getDefaultHudX(int screenWidth, Minecraft mc) { return (screenWidth - getHudWidth(mc)) / 2; }
    @Override public int getDefaultHudY(int screenHeight, Minecraft mc) { return screenHeight - 74; }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        if (mc.player == null) return;
        int x = hudX(getDefaultHudX(g.guiWidth(), mc), g.guiWidth(), mc);
        int y = hudY(getDefaultHudY(g.guiHeight(), mc), g.guiHeight(), mc);
        boolean minimal = style.is("Minimal");
        if (!minimal) {
            Render2D.roundRect(g, x, y, getHudWidth(mc), getHudHeight(mc), 4, 0xB90B1020);
            Render2D.outline(g, x, y, getHudWidth(mc), getHudHeight(mc), Theme.withAlpha(Theme.accent(), 0x90));
        }

        int selected = mc.player.getInventory().getSelectedSlot();
        for (int i = 0; i < 9; i++) {
            int sx = x + i * SLOT_STEP;
            int sy = y + 3;
            boolean active = i == selected && selectedHighlight.isOn();
            int bg = active ? Theme.withAlpha(Theme.accent(), 0x70) : (minimal ? 0x400B0714 : 0x800B0714);
            Render2D.roundRect(g, sx, sy, SLOT_W, 21, 3, bg);
            if (active) Render2D.outline(g, sx, sy, SLOT_W, 21, Theme.withAlpha(Theme.accent(), 0xE0));
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (!stack.isEmpty()) {
                g.renderItem(stack, sx + 3, sy + 2);
                g.renderItemDecorations(Render2D.font(), stack, sx + 3, sy + 2);
            }
        }
    }
}
