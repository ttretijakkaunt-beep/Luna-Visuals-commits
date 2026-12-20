package com.lunavisuals.client.modules;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.settings.BooleanSetting;
import com.lunavisuals.client.settings.ModeSetting;
import com.lunavisuals.client.util.Anim;
import com.lunavisuals.client.util.Render2D;
import com.lunavisuals.client.util.Theme;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public class Keystrokes extends Module {
	private static final int KEY = 20;
	private static final int GAP = 2;

	private final BooleanSetting mouse = add(new BooleanSetting("Mouse buttons", true));
	private final BooleanSetting space = add(new BooleanSetting("Space bar", true));
	private final ModeSetting animation = add(new ModeSetting("Animation", "Smooth", "Smooth", "Pulse", "Glow", "Slide"));

	// W A S D LMB RMB SPACE
	private final float[] anim = new float[7];

	public Keystrokes() {
		super("Keystrokes", "WASD, mouse buttons and space; drag it in chat", Category.HUD);
	}

	@Override public boolean isHudDraggable() { return true; }
	@Override public int getDefaultHudX(int screenWidth, Minecraft mc) { return 8; }
	@Override public int getDefaultHudY(int screenHeight, Minecraft mc) {
		int rows = 2 + (mouse.isOn() ? 1 : 0) + (space.isOn() ? 1 : 0);
		return screenHeight / 2 - (rows * (KEY + GAP)) / 2;
	}
	@Override public int getHudWidth(Minecraft mc) { return KEY * 3 + GAP * 2; }
	@Override public int getHudHeight(Minecraft mc) {
		return 2 * (KEY + GAP) - GAP + (mouse.isOn() ? KEY + GAP : 0) + (space.isOn() ? 14 + GAP : 0);
	}

	@Override
	public void onFrame(Minecraft mc, float dt) {
		KeyMapping[] keys = {
				mc.options.keyUp, mc.options.keyLeft, mc.options.keyDown, mc.options.keyRight,
				mc.options.keyAttack, mc.options.keyUse, mc.options.keyJump
		};
		for (int i = 0; i < keys.length; i++) {
			anim[i] = Anim.approach(anim[i], keys[i].isDown() ? 1f : 0f, 22f, dt);
		}
	}

	@Override
	public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
		int total = getHudWidth(mc);
		int x = hudX(getDefaultHudX(g.guiWidth(), mc), g.guiWidth(), mc);
		int y = hudY(getDefaultHudY(g.guiHeight(), mc), g.guiHeight(), mc);

		key(g, "W", x + KEY + GAP, y, KEY, KEY, anim[0]);
		y += KEY + GAP;
		key(g, "A", x, y, KEY, KEY, anim[1]);
		key(g, "S", x + KEY + GAP, y, KEY, KEY, anim[2]);
		key(g, "D", x + (KEY + GAP) * 2, y, KEY, KEY, anim[3]);
		y += KEY + GAP;

		if (mouse.isOn()) {
			int half = (total - GAP) / 2;
			key(g, "LMB", x, y, half, KEY, anim[4]);
			key(g, "RMB", x + half + GAP, y, total - half - GAP, KEY, anim[5]);
			y += KEY + GAP;
		}
		if (space.isOn()) {
			key(g, null, x, y, total, 14, anim[6]);
		}
	}

	private void key(GuiGraphics g, String label, int x, int y, int w, int h, float a) {
		boolean pressed = a > 0.03f;
		if (animation.is("Glow") && pressed) {
			Render2D.roundRect(g, x - 2, y - 2, w + 4, h + 4, 5,
					Theme.withAlpha(Theme.accent(), Math.round(45 + 65 * a)));
		}
		int bg = Theme.lerp(0xC00B0714, Theme.withAlpha(Theme.accent(), 0xE0), a);
		Render2D.roundRect(g, x, y, w, h, 3, bg);
		int fg = Theme.lerp(Theme.TEXT_DIM, 0xFFFFFFFF, a);
		if (animation.is("Pulse") && pressed) {
			float pulse = (float) (0.65 + 0.35 * Math.sin(System.nanoTime() / 95_000_000.0));
			fg = Theme.withAlpha(0xFFFFFFFF, Math.round(150 + 105 * pulse));
		}
		if (label == null) {
			Render2D.rect(g, x + w / 2 - 10, y + h / 2, 20, 1, fg);
		} else {
			int slide = animation.is("Slide") ? Math.round((1f - a) * 3f) : 0;
			Render2D.text(g, label, x + (w - Render2D.textWidth(label)) / 2 + slide,
					y + (h - Render2D.textHeight()) / 2 + 1, fg, false);
		}
	}
}
