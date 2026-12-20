package com.lunavisuals.client.gui;

import com.lunavisuals.client.modules.InterfaceModule;
import com.lunavisuals.client.util.Anim;
import com.lunavisuals.client.util.Render2D;
import com.lunavisuals.client.util.Theme;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Всплывающие плашки «Module enabled/disabled» в правом нижнем углу. */
public final class Notifications {
	private static final long IN_MS = 220;
	private static final long HOLD_MS = 1700;
	private static final long OUT_MS = 260;
	private static final int MAX = 4;

	private record Toast(String module, boolean enabled, long start) {
	}

	private static final List<Toast> TOASTS = new ArrayList<>();

	private Notifications() {
	}

	public static void push(String module, boolean enabled) {
		if (!InterfaceModule.notificationsEnabled()) return;
		TOASTS.removeIf(t -> t.module.equals(module));
		TOASTS.add(new Toast(module, enabled, System.currentTimeMillis()));
		while (TOASTS.size() > MAX) TOASTS.remove(0);
	}

	public static void render(GuiGraphics g) {
		if (TOASTS.isEmpty()) return;
		long now = System.currentTimeMillis();
		int sw = g.guiWidth();
		int sh = g.guiHeight();
		int index = 0;

		Iterator<Toast> it = TOASTS.iterator();
		while (it.hasNext()) {
			Toast t = it.next();
			long age = now - t.start;
			if (age > IN_MS + HOLD_MS + OUT_MS) {
				it.remove();
				continue;
			}
			float slide;
			if (age < IN_MS) slide = Anim.easeOutCubic(age / (float) IN_MS);
			else if (age < IN_MS + HOLD_MS) slide = 1f;
			else slide = 1f - Anim.easeInOutQuad((age - IN_MS - HOLD_MS) / (float) OUT_MS);

			String status = t.enabled ? "enabled" : "disabled";
			int w = Math.max(Render2D.textWidth(t.module), Render2D.textWidth(status)) + 22;
			int h = 24;
			int targetX = sw - w - 8;
			int x = (int) (sw + (targetX - sw) * slide);
			int y = sh - 34 - index * (h + 5);

			int accent = t.enabled ? Theme.accent() : Theme.BAD;
			Render2D.roundRect(g, x, y, w, h, 3, 0xEB0B0714);
			Render2D.roundRect(g, x, y + 3, 2, h - 6, 1, accent);
			Render2D.text(g, t.module, x + 9, y + 4, Theme.TEXT);
			Render2D.text(g, status, x + 9, y + 13, t.enabled ? Theme.accent() : Theme.TEXT_DIM, false);
			index++;
		}
	}
}
