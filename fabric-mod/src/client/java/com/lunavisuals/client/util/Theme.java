package com.lunavisuals.client.util;

import com.lunavisuals.client.modules.InterfaceModule;

/** Чёрно-фиолетовая палитра Luna. Все цвета в формате ARGB (альфа обязательна!). */
public final class Theme {
	public static final int BLACK = 0xFF05030A;
	public static final int PANEL_BG = 0xF00B0714;
	public static final int PANEL_HEADER_TOP = 0xFF1B0D33;
	public static final int PANEL_HEADER_BOTTOM = 0xFF0F0820;
	public static final int MODULE_BG = 0xFF110A1D;
	public static final int MODULE_HOVER = 0xFF1B1030;
	public static final int SETTING_BG = 0xFF0D0817;
	public static final int TRACK = 0xFF2A1A47;
	public static final int TEXT = 0xFFEDE7FF;
	public static final int TEXT_DIM = 0xFF8E80AD;
	public static final int GOOD = 0xFFB68CFF;
	public static final int BAD = 0xFF6F5F8F;

	private Theme() {
	}

	public static int accent() {
		return InterfaceModule.accent();
	}

	public static int accentDark() {
		return InterfaceModule.accentDark();
	}

	public static int withAlpha(int color, int alpha) {
		return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0xFFFFFF);
	}

	public static int mulAlpha(int color, float factor) {
		int a = (int) ((color >>> 24) * Math.max(0f, Math.min(1f, factor)));
		return (a << 24) | (color & 0xFFFFFF);
	}

	public static int lerp(int from, int to, float t) {
		t = Math.max(0f, Math.min(1f, t));
		int a = (int) (((from >>> 24) & 0xFF) + ((((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * t));
		int r = (int) (((from >> 16) & 0xFF) + ((((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * t));
		int g = (int) (((from >> 8) & 0xFF) + ((((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * t));
		int b = (int) ((from & 0xFF) + (((to & 0xFF) - (from & 0xFF)) * t));
		return (a << 24) | (r << 16) | (g << 8) | b;
	}
}
