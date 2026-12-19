package dev.luna.visuals.modules;

import dev.luna.visuals.core.Category;
import dev.luna.visuals.core.Module;
import dev.luna.visuals.settings.BooleanSetting;
import dev.luna.visuals.util.Render2D;
import dev.luna.visuals.util.Theme;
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

	public ArmorHud() {
		super("Armor", "Armor pieces and durability on the right side", Category.HUD);
	}

	@Override
	public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
		if (mc.player == null) return;

		int x = g.guiWidth() - 26;
		int y = g.guiHeight() / 2 - SLOTS.length * 10;

		for (EquipmentSlot slot : SLOTS) {
			ItemStack stack = mc.player.getItemBySlot(slot);
			if (!stack.isEmpty()) {
				Render2D.roundRect(g, x - 2, y - 2, 20, 20, 3, 0xB00B0714);
				g.renderItem(stack, x, y);
				g.renderItemDecorations(Render2D.font(), stack, x, y);

				if (percent.isOn() && stack.isDamageableItem()) {
					int max = stack.getMaxDamage();
					int pct = max <= 0 ? 100 : Math.max(0, 100 - stack.getDamageValue() * 100 / max);
					int color = Theme.lerp(0xFFFF5577, Theme.accent(), pct / 100f);
					String s = pct + "%";
					Render2D.text(g, s, x - 6 - Render2D.textWidth(s), y + 4, color);
				}
			}
			y += 22;
		}
	}
}
