package dev.luna.visuals.modules;

import dev.luna.visuals.core.Category;
import dev.luna.visuals.core.Module;
import dev.luna.visuals.settings.BooleanSetting;
import dev.luna.visuals.util.Anim;
import dev.luna.visuals.util.Render2D;
import dev.luna.visuals.util.Theme;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public class Keystrokes extends Module {
	private static final int KEY = 20;
	private static final int GAP = 2;

	private final BooleanSetting mouse = add(new BooleanSetting("Mouse buttons", true));
	private final BooleanSetting space = add(new BooleanSetting("Space bar", true));

	// W A S D LMB RMB SPACE
	private final float[] anim = new float[7];

	public Keystrokes() {
		super("Keystrokes", "WASD, mouse buttons and space on screen", Category.HUD);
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
		int total = KEY * 3 + GAP * 2;
		int x = 8;
		int rows = 2 + (mouse.isOn() ? 1 : 0) + (space.isOn() ? 1 : 0);
		int y = g.guiHeight() / 2 - (rows * (KEY + GAP)) / 2;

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
		int bg = Theme.lerp(0xC00B0714, Theme.withAlpha(Theme.accent(), 0xE0), a);
		Render2D.roundRect(g, x, y, w, h, 3, bg);
		int fg = Theme.lerp(Theme.TEXT_DIM, 0xFFFFFFFF, a);
		if (label == null) {
			Render2D.rect(g, x + w / 2 - 10, y + h / 2, 20, 1, fg);
		} else {
			Render2D.text(g, label, x + (w - Render2D.textWidth(label)) / 2,
					y + (h - Render2D.textHeight()) / 2 + 1, fg, false);
		}
	}
}
