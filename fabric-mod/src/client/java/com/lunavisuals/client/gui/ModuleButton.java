package com.lunavisuals.client.gui;

import com.lunavisuals.client.core.ConfigManager;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.settings.Setting;
import com.lunavisuals.client.util.Anim;
import com.lunavisuals.client.util.KeyNames;
import com.lunavisuals.client.util.Render2D;
import com.lunavisuals.client.util.Theme;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** Строка модуля в панели: ЛКМ — вкл/выкл, ПКМ — настройки, СКМ — бинд. */
final class ModuleButton {
	static final int H = 18;

	final Module module;
	private final List<SettingWidget> widgets = new ArrayList<>();
	private boolean expanded;
	private float expandAnim;
	private float hoverAnim;
	private float enabledAnim;
	private int lastX;
	private int lastY;
	private int lastW;

	ModuleButton(Module module) {
		this.module = module;
		for (Setting<?> s : module.getSettings()) {
			widgets.add(SettingWidget.create(s));
		}
		this.enabledAnim = module.isEnabled() ? 1f : 0f;
	}

	private int settingsHeight() {
		int h = 0;
		for (SettingWidget w : widgets) {
			if (w.setting.isVisible()) h += w.height();
		}
		return h;
	}

	int height() {
		return H + Math.round(settingsHeight() * expandAnim);
	}

	void render(GuiGraphics g, int x, int y, int w, int mx, int my, float dt, float a) {
		lastX = x;
		lastY = y;
		lastW = w;

		boolean hovered = mx >= x && mx < x + w && my >= y && my < y + H;
		if (hovered) ClickGuiScreen.hoveredModule = module;

		hoverAnim = Anim.approach(hoverAnim, hovered ? 1f : 0f, 18f, dt);
		enabledAnim = Anim.approach(enabledAnim, module.isEnabled() ? 1f : 0f, 14f, dt);
		expandAnim = Anim.approach(expandAnim, expanded ? 1f : 0f, 14f, dt);

		// фон
		g.fill(x, y, x + w, y + H, Theme.mulAlpha(Theme.lerp(Theme.MODULE_BG, Theme.MODULE_HOVER, hoverAnim), a));
		if (enabledAnim > 0.01f) {
			Render2D.vGradient(g, x, y, w, H,
					Theme.mulAlpha(Theme.withAlpha(Theme.accent(), 0xE6), enabledAnim * a),
					Theme.mulAlpha(Theme.withAlpha(Theme.accentDark(), 0xE6), enabledAnim * a));
		}
		if (!module.isTogglable()) {
			Render2D.rect(g, x, y, 2, H, Theme.mulAlpha(Theme.accent(), a));
		}

		// текст
		int ty = y + (H - Render2D.textHeight()) / 2 + 1;
		int nameColor = Theme.lerp(0xFFBDB0DA, 0xFFFFFFFF, Math.max(enabledAnim, hoverAnim * 0.6f));
		Render2D.text(g, module.getName(), x + 7, ty, Theme.mulAlpha(nameColor, a));

		int rx = x + w - 8;
		if (module.hasVisibleSettings()) {
			String sign = expanded ? "-" : "+";
			rx -= Render2D.textWidth(sign);
			Render2D.text(g, sign, rx, ty, Theme.mulAlpha(Theme.lerp(Theme.TEXT_DIM, 0xFFFFFFFF, enabledAnim), a), false);
			rx -= 5;
		}
		if (ClickGuiScreen.bindingModule == module) {
			String s = "[...]";
			Render2D.text(g, s, rx - Render2D.textWidth(s), ty, Theme.mulAlpha(0xFFFFFFFF, a), false);
		} else if (module.getBind() != Module.NO_BIND) {
			String s = "[" + KeyNames.of(module.getBind()) + "]";
			Render2D.text(g, s, rx - Render2D.textWidth(s), ty,
					Theme.mulAlpha(Theme.lerp(Theme.TEXT_DIM, 0xFFE9DDFF, enabledAnim), a), false);
		}

		// настройки
		int full = settingsHeight();
		int visible = Math.round(full * expandAnim);
		if (visible > 0) {
			int sy = y + H;
			g.enableScissor(x, sy, x + w, sy + visible);
			g.fill(x, sy, x + w, sy + visible, Theme.mulAlpha(Theme.SETTING_BG, a));
			int wy = sy;
			for (SettingWidget sw : widgets) {
				if (!sw.setting.isVisible()) continue;
				sw.render(g, x, wy, w, mx, my, dt, a);
				wy += sw.height();
			}
			g.disableScissor();
			Render2D.rect(g, x, sy, 1, visible, Theme.mulAlpha(Theme.withAlpha(Theme.accent(), 0xA0), a));
		}
	}

	boolean mouseClicked(double mx, double my, int button) {
		if (mx >= lastX && mx < lastX + lastW && my >= lastY && my < lastY + H) {
			switch (button) {
				case 0 -> {
					if (module.isTogglable()) {
						module.toggle();
						ConfigManager.save();
					} else if (module.hasVisibleSettings()) {
						expanded = !expanded;
					}
				}
				case 1 -> {
					if (module.hasVisibleSettings()) expanded = !expanded;
				}
				case 2 -> {
					if (module.isTogglable()) ClickGuiScreen.bindingModule = module;
				}
				default -> {
				}
			}
			return true;
		}
		if (expandAnim > 0.5f) {
			int wy = lastY + H;
			for (SettingWidget sw : widgets) {
				if (!sw.setting.isVisible()) continue;
				if (sw.mouseClicked(mx, my, button, lastX, wy, lastW)) return true;
				wy += sw.height();
			}
		}
		return false;
	}

	void mouseDragged(double mx, double my) {
		for (SettingWidget sw : widgets) sw.mouseDragged(mx, my);
	}

	void mouseReleased() {
		for (SettingWidget sw : widgets) sw.mouseReleased();
	}
}
