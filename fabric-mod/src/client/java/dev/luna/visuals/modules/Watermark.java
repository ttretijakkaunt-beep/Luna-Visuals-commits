package dev.luna.visuals.modules;

import dev.luna.visuals.core.Category;
import dev.luna.visuals.core.Module;
import dev.luna.visuals.settings.BooleanSetting;
import dev.luna.visuals.settings.ModeSetting;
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
	private final ModeSetting effect = add(new ModeSetting("Effect", "Gradient", "Violet", "Mint", "Rose", "Amber", "Glass", "Outline", "Gradient", "Glow", "Mono"));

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

		int accent = effect.is("Mint") ? 0xFF5DD6C0 : effect.is("Rose") ? 0xFFFF718E
				: effect.is("Amber") ? 0xFFFFC36B : effect.is("Mono") ? 0xFFEDE7FF : Theme.accent();
		if (effect.is("Gradient")) accent = Theme.lerp(0xFFB68CFF, 0xFF5DD6C0,
				(float) ((Math.sin(System.nanoTime() / 900_000_000.0) + 1) * 0.5));
		int background = effect.is("Glass") ? 0x9A0B0714 : effect.is("Glow") ? 0xF0150A28 : 0xEB0B0714;
		Render2D.roundRect(g, x, y, w, h, 3, background);
		if (effect.is("Outline")) Render2D.outline(g, x, y, w, h, Theme.withAlpha(accent, 0xD0));
		Render2D.rect(g, x + 3, y + h - 1, w - 6, 1, Theme.withAlpha(accent, effect.is("Glow") ? 255 : 200));

		int cx = x + pad;
		int ty = y + (h - Render2D.textHeight()) / 2;
		cx += Render2D.gradientText(g, brand, cx, ty, accent, 0xFFE6D8FF, true) + 3;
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
