package com.lunavisuals.client.modules;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.settings.BooleanSetting;
import com.lunavisuals.client.settings.ModeSetting;
import com.lunavisuals.client.settings.NumberSetting;
import com.lunavisuals.client.util.Anim;
import com.lunavisuals.client.util.Render2D;
import com.lunavisuals.client.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Свой прицел вместо ванильного (подменяется через HudElementRegistry.replaceElement). */
public class CrosshairModule extends Module {
	private final ModeSetting style = add(new ModeSetting("Style", "Cross", "Cross", "Dot", "Square"));
	private final ModeSetting color = add(new ModeSetting("Color", "Accent", "Accent", "White"));
	private final NumberSetting size = add(new NumberSetting("Size", 4, 1, 12, 1));
	private final NumberSetting gap = add(new NumberSetting("Gap", 2, 0, 10, 1));
	private final NumberSetting thickness = add(new NumberSetting("Thickness", 1, 1, 4, 1));
	private final BooleanSetting outline = add(new BooleanSetting("Outline", true));
	private final BooleanSetting dynamic = add(new BooleanSetting("Dynamic", true));

	private float extraGap;

	public CrosshairModule() {
		super("Crosshair", "Custom crosshair replacing the vanilla one", Category.RENDER);
	}

	@Override
	public void onFrame(Minecraft mc, float dt) {
		float target = 0f;
		if (dynamic.isOn() && mc.player != null) {
			double speed = mc.player.getDeltaMovement().horizontalDistance();
			target = (float) Math.min(6.0, speed * 24.0);
		}
		extraGap = Anim.approach(extraGap, target, 12f, dt);
	}

	public void renderCrosshair(GuiGraphics g, Minecraft mc) {
		if (!mc.options.getCameraType().isFirstPerson()) return;

		int cx = g.guiWidth() / 2;
		int cy = g.guiHeight() / 2;
		int col = color.is("White") ? 0xFFFFFFFF : Theme.accent();
		int t = thickness.intValue();
		int s = size.intValue();
		int gp = gap.intValue() + Math.round(extraGap);
		int half = t / 2;

		switch (style.get()) {
			case "Dot" -> {
				int d = Math.max(2, t + 1);
				box(g, cx - d / 2, cy - d / 2, d, d, col);
			}
			case "Square" -> {
				int r = gp + s;
				if (outline.isOn()) {
					Render2D.outline(g, cx - r - 1, cy - r - 1, (r + 1) * 2, (r + 1) * 2, 0xFF000000);
					Render2D.outline(g, cx - r + 1, cy - r + 1, (r - 1) * 2, (r - 1) * 2, 0xFF000000);
				}
				Render2D.outline(g, cx - r, cy - r, r * 2, r * 2, col);
			}
			default -> {
				box(g, cx - half, cy - gp - s, t, s, col);          // верх
				box(g, cx - half, cy + gp, t, s, col);              // низ
				box(g, cx - gp - s, cy - half, s, t, col);          // лево
				box(g, cx + gp, cy - half, s, t, col);              // право
			}
		}
	}

	private void box(GuiGraphics g, int x, int y, int w, int h, int color) {
		if (outline.isOn()) {
			g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF000000);
		}
		g.fill(x, y, x + w, y + h, color);
	}
}
