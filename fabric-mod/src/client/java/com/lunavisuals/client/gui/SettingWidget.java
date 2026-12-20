package com.lunavisuals.client.gui;

import com.lunavisuals.client.core.ConfigManager;
import com.lunavisuals.client.settings.BooleanSetting;
import com.lunavisuals.client.settings.ModeSetting;
import com.lunavisuals.client.settings.NumberSetting;
import com.lunavisuals.client.settings.Setting;
import com.lunavisuals.client.util.Anim;
import com.lunavisuals.client.util.Render2D;
import com.lunavisuals.client.util.Theme;
import net.minecraft.client.gui.GuiGraphics;

/** Виджет одной настройки внутри раскрытого модуля. */
abstract class SettingWidget {
	final Setting<?> setting;

	protected SettingWidget(Setting<?> setting) {
		this.setting = setting;
	}

	static SettingWidget create(Setting<?> setting) {
		if (setting instanceof BooleanSetting b) return new Bool(b);
		if (setting instanceof NumberSetting n) return new Num(n);
		if (setting instanceof ModeSetting m) return new Mode(m);
		throw new IllegalArgumentException("Unsupported setting: " + setting.getName());
	}

	abstract int height();

	abstract void render(GuiGraphics g, int x, int y, int w, int mx, int my, float dt, float a);

	boolean mouseClicked(double mx, double my, int button, int x, int y, int w) {
		return false;
	}

	void mouseDragged(double mx, double my) {
	}

	void mouseReleased() {
	}

	protected boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	// ------------------------------------------------------------------

	static final class Bool extends SettingWidget {
		private final BooleanSetting s;
		private float anim;

		Bool(BooleanSetting s) {
			super(s);
			this.s = s;
			this.anim = s.isOn() ? 1f : 0f;
		}

		@Override
		int height() {
			return 16;
		}

		@Override
		void render(GuiGraphics g, int x, int y, int w, int mx, int my, float dt, float a) {
			boolean hover = inside(mx, my, x, y, w, height());
			anim = Anim.approach(anim, s.isOn() ? 1f : 0f, 18f, dt);
			if (hover) Render2D.rect(g, x + 1, y, w - 1, height(), Theme.mulAlpha(0x30FFFFFF, a));

			Render2D.text(g, s.getName(), x + 8, y + 4, Theme.mulAlpha(hover ? Theme.TEXT : 0xFFC4B8E0, a), false);

			int tw = 16;
			int th = 8;
			int tx = x + w - 8 - tw;
			int ty = y + (height() - th) / 2;
			Render2D.roundRect(g, tx, ty, tw, th, 3, Theme.mulAlpha(Theme.lerp(Theme.TRACK, Theme.accent(), anim), a));
			int kx = tx + 1 + Math.round(anim * (tw - th));
			Render2D.roundRect(g, kx, ty + 1, th - 2, th - 2, 2, Theme.mulAlpha(Theme.lerp(0xFF8E80AD, 0xFFFFFFFF, anim), a));
		}

		@Override
		boolean mouseClicked(double mx, double my, int button, int x, int y, int w) {
			if (!inside(mx, my, x, y, w, height())) return false;
			if (button == 0 || button == 1) {
				s.toggle();
				ConfigManager.save();
			}
			return true;
		}
	}

	static final class Num extends SettingWidget {
		private final NumberSetting s;
		private boolean dragging;
		private float shown;
		private int lastX;
		private int lastW;

		Num(NumberSetting s) {
			super(s);
			this.s = s;
			this.shown = (float) s.progress();
		}

		@Override
		int height() {
			return 23;
		}

		@Override
		void render(GuiGraphics g, int x, int y, int w, int mx, int my, float dt, float a) {
			lastX = x;
			lastW = w;
			boolean hover = inside(mx, my, x, y, w, height());
			shown = Anim.approach(shown, (float) s.progress(), dragging ? 40f : 18f, dt);

			Render2D.text(g, s.getName(), x + 8, y + 3, Theme.mulAlpha(hover ? Theme.TEXT : 0xFFC4B8E0, a), false);
			String value = s.display();
			Render2D.text(g, value, x + w - 8 - Render2D.textWidth(value), y + 3, Theme.mulAlpha(Theme.accent(), a), false);

			int bx = x + 8;
			int bw = w - 16;
			int by = y + 15;
			Render2D.roundRect(g, bx, by, bw, 4, 2, Theme.mulAlpha(Theme.TRACK, a));
			int fill = Math.max(3, Math.round(bw * shown));
			Render2D.roundRect(g, bx, by, fill, 4, 2, Theme.mulAlpha(Theme.accent(), a));
			Render2D.roundRect(g, bx + fill - 3, by - 2, 6, 8, 2, Theme.mulAlpha(0xFFFFFFFF, a));
		}

		private void apply(double mx) {
			double bx = lastX + 8;
			double bw = lastW - 16;
			double t = Math.max(0.0, Math.min(1.0, (mx - bx) / bw));
			s.set(s.getMin() + t * (s.getMax() - s.getMin()));
		}

		@Override
		boolean mouseClicked(double mx, double my, int button, int x, int y, int w) {
			if (!inside(mx, my, x, y, w, height())) return false;
			if (button == 0) {
				dragging = true;
				apply(mx);
			}
			return true;
		}

		@Override
		void mouseDragged(double mx, double my) {
			if (dragging) apply(mx);
		}

		@Override
		void mouseReleased() {
			if (dragging) {
				dragging = false;
				ConfigManager.save();
			}
		}
	}

	static final class Mode extends SettingWidget {
		private final ModeSetting s;

		Mode(ModeSetting s) {
			super(s);
			this.s = s;
		}

		@Override
		int height() {
			return 16;
		}

		@Override
		void render(GuiGraphics g, int x, int y, int w, int mx, int my, float dt, float a) {
			boolean hover = inside(mx, my, x, y, w, height());
			if (hover) Render2D.rect(g, x + 1, y, w - 1, height(), Theme.mulAlpha(0x30FFFFFF, a));
			Render2D.text(g, s.getName(), x + 8, y + 4, Theme.mulAlpha(hover ? Theme.TEXT : 0xFFC4B8E0, a), false);
			String v = s.get();
			Render2D.text(g, v, x + w - 8 - Render2D.textWidth(v), y + 4, Theme.mulAlpha(Theme.accent(), a), false);
		}

		@Override
		boolean mouseClicked(double mx, double my, int button, int x, int y, int w) {
			if (!inside(mx, my, x, y, w, height())) return false;
			if (button == 0) {
				s.next();
				ConfigManager.save();
			} else if (button == 1) {
				s.prev();
				ConfigManager.save();
			}
			return true;
		}
	}
}
