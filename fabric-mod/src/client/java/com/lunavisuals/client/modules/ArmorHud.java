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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class ArmorHud extends Module {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private final BooleanSetting percent = add(new BooleanSetting("Durability %", true));
    private final ModeSetting layout = add(new ModeSetting("Layout", "Vertical", "Vertical", "Horizontal"));

    public ArmorHud() {
        super("Armor", "Armor pieces and durability; drag it in chat", Category.HUD);
    }

    @Override public boolean isHudDraggable() { return true; }
    @Override public int getHudWidth(Minecraft mc) {
        return layout.is("Horizontal") ? SLOTS.length * 24 : (percent.isOn() ? 40 : 24);
    }
    @Override public int getHudHeight(Minecraft mc) {
        return layout.is("Horizontal") ? 31 : SLOTS.length * 22;
    }
    @Override public int getDefaultHudX(int screenWidth, Minecraft mc) { return screenWidth - getHudWidth(mc) - 6; }
    @Override public int getDefaultHudY(int screenHeight, Minecraft mc) {
        return layout.is("Horizontal") ? screenHeight - 52 : screenHeight / 2 - getHudHeight(mc) / 2;
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        if (mc.player == null) return;
        boolean horizontal = layout.is("Horizontal");
        int x = hudX(getDefaultHudX(g.guiWidth(), mc), g.guiWidth(), mc);
        int y = hudY(getDefaultHudY(g.guiHeight(), mc), g.guiHeight(), mc);

        for (int i = 0; i < SLOTS.length; i++) {
            ItemStack stack = mc.player.getItemBySlot(SLOTS[i]);
            int itemX = horizontal ? x + i * 24 + 2 : x + (percent.isOn() ? 17 : 2);
            int itemY = horizontal ? y + 2 : y + i * 22 + 1;
            int cardX = horizontal ? x + i * 24 : x;
            int cardY = horizontal ? y : y + i * 22;
            int cardW = horizontal ? 22 : getHudWidth(mc);
            int cardH = horizontal ? 29 : 20;
            Render2D.roundRect(g, cardX, cardY, cardW, cardH, 3, 0xB00B0714);

            if (!stack.isEmpty()) {
                g.renderItem(stack, itemX, itemY);
                g.renderItemDecorations(Render2D.font(), stack, itemX, itemY);

                if (percent.isOn() && stack.isDamageableItem()) {
                    int max = stack.getMaxDamage();
                    int pct = max <= 0 ? 100 : Math.max(0, 100 - stack.getDamageValue() * 100 / max);
                    int color = Theme.lerp(0xFFFF5577, Theme.accent(), pct / 100f);
                    String text = pct + "%";
                    if (horizontal) {
                        Render2D.text(g, text, cardX + (cardW - Render2D.textWidth(text)) / 2, cardY + 19, color, false);
                    } else {
                        Render2D.text(g, text, cardX + 1, cardY + 6, color, false);
                    }
                }
            } else if (percent.isOn() && !horizontal) {
                Render2D.roundRect(g, cardX + 7, cardY + 9, 3, 3, 1, Theme.withAlpha(Theme.TEXT_DIM, 0x70));
            }
        }
    }
}
