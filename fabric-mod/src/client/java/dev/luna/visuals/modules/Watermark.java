package dev.luna.visuals.modules;

import dev.luna.visuals.core.Category;
import dev.luna.visuals.core.Module;
import dev.luna.visuals.settings.BooleanSetting;
import dev.luna.visuals.util.Fps;
import dev.luna.visuals.util.Render2D;
import dev.luna.visuals.util.Theme;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

public class Watermark extends Module {
	private final BooleanSetting showName = add(new BooleanSetting("Show name", true));
	private final BooleanSetting showFps = add(new BooleanSetting("Show FPS", true));

	public Watermark() {
		super("Watermark", "Client name plate in the top-left corner", Category.HUD);
	}

	@Override
	public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
		List<String> parts = new ArrayList<>();
		if (showName.isOn() && mc.player != null) parts.add(mc.player.getName().getString());
		if (showFps.isOn()) parts.add(Fps.get() + " fps");

		String brand = "Luna";
		String brand2 = "Visuals";
		int x = 6;
		int y = 6;
		int h = 16;
		int pad = 6;

		int w = pad * 2 + Render2D.textWidth(brand) + 3 + Render2D.textWidth(brand2);
		for (String p : parts) w += Render2D.textWidth(p) + 11;

		Render2D.roundRect(g, x, y, w, h, 3, 0xEB0B0714);
		Render2D.rect(g, x + 3, y + h - 1, w - 6, 1, Theme.withAlpha(Theme.accent(), 200));

		int cx = x + pad;
		int ty = y + (h - Render2D.textHeight()) / 2;
		cx += Render2D.gradientText(g, brand, cx, ty, Theme.accent(), 0xFFE6D8FF, true) + 3;
		Render2D.text(g, brand2, cx, ty, Theme.TEXT);
		cx += Render2D.textWidth(brand2);

		for (String p : parts) {
			cx += 4;
			Render2D.text(g, "|", cx, ty, Theme.TEXT_DIM, false);
			cx += 7;
			Render2D.text(g, p, cx, ty, Theme.TEXT);
			cx += Render2D.textWidth(p);
		}
	}
}
