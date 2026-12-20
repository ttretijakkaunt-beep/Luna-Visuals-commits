package com.lunavisuals.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class Render2D {
	private Render2D() {
	}

	public static Font font() {
		return Minecraft.getInstance().font;
	}

	public static int textWidth(String s) {
		return font().width(s);
	}

	public static int textHeight() {
		return font().lineHeight;
	}

	/** Рисует текст; если цвет почти прозрачный — пропускает (ваниль превращает альфу <4 в непрозрачный). */
	public static void text(GuiGraphics g, String s, int x, int y, int color, boolean shadow) {
		if ((color >>> 24) < 8) return;
		g.drawString(font(), s, x, y, color, shadow);
	}

	public static void text(GuiGraphics g, String s, int x, int y, int color) {
		text(g, s, x, y, color, true);
	}

	public static void centeredText(GuiGraphics g, String s, int cx, int y, int color) {
		text(g, s, cx - textWidth(s) / 2, y, color, true);
	}

	public static void rect(GuiGraphics g, int x, int y, int w, int h, int color) {
		if ((color >>> 24) == 0 || w <= 0 || h <= 0) return;
		g.fill(x, y, x + w, y + h, color);
	}

	public static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
		if ((color >>> 24) == 0) return;
		g.fill(x, y, x + w, y + 1, color);
		g.fill(x, y + h - 1, x + w, y + h, color);
		g.fill(x, y + 1, x + 1, y + h - 1, color);
		g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
	}

	/** Прямоугольник со скруглёнными углами (радиус до ~5 px). */
	public static void roundRect(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
		if ((color >>> 24) == 0 || w <= 0 || h <= 0) return;
		r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		if (r == 0) {
			g.fill(x, y, x + w, y + h, color);
			return;
		}
		g.fill(x, y + r, x + w, y + h - r, color);
		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int inset = r - (int) Math.round(Math.sqrt(r * r - dy * dy));
			g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
			g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
		}
	}

	/** Вертикальный градиент построчно (без зависимости от внутренних API). */
	public static void vGradient(GuiGraphics g, int x, int y, int w, int h, int top, int bottom) {
		if (w <= 0 || h <= 0) return;
		int step = h > 120 ? 3 : 1;
		for (int i = 0; i < h; i += step) {
			float t = h <= 1 ? 0f : (float) i / (h - 1);
			g.fill(x, y + i, x + w, y + Math.min(i + step, h), Theme.lerp(top, bottom, t));
		}
	}

	/** Текст с горизонтальным градиентом по символам. */
	public static int gradientText(GuiGraphics g, String s, int x, int y, int from, int to, boolean shadow) {
		int cx = x;
		int n = Math.max(1, s.length() - 1);
		for (int i = 0; i < s.length(); i++) {
			String ch = String.valueOf(s.charAt(i));
			text(g, ch, cx, y, Theme.lerp(from, to, (float) i / n), shadow);
			cx += textWidth(ch);
		}
		return cx - x;
	}
}
