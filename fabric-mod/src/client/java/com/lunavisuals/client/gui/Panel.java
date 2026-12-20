package com.lunavisuals.client.gui;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.core.ModuleManager;
import com.lunavisuals.client.util.Anim;
import com.lunavisuals.client.util.Render2D;
import com.lunavisuals.client.util.Theme;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** Панель категории: перетаскивается за заголовок (ЛКМ), сворачивается по ПКМ. */
final class Panel {
	static final int W = 128;
	static final int HEADER_H = 22;
	private static final int BOTTOM_PAD = 3;

	final Category category;
	final GuiState.PanelState state;
	private final List<ModuleButton> buttons = new ArrayList<>();
	private boolean dragging;
	private int dragDX;
	private int dragDY;
	private float openAnim;

	Panel(Category category) {
		this.category = category;
		this.state = GuiState.of(category);
		for (Module m : ModuleManager.byCategory(category)) {
			buttons.add(new ModuleButton(m));
		}
		this.openAnim = state.collapsed ? 0f : 1f;
	}

	private List<ModuleButton> visibleButtons() {
		if (ClickGuiScreen.searchQuery.isBlank()) return buttons;
		List<ModuleButton> filtered = new ArrayList<>();
		for (ModuleButton button : buttons) {
			if (ClickGuiScreen.matchesSearch(button.module)) filtered.add(button);
		}
		return filtered;
	}

	private int contentHeight() {
		int h = 0;
		for (ModuleButton b : visibleButtons()) h += b.height();
		return h;
	}

	private int totalHeight() {
		int visible = Math.round(contentHeight() * openAnim);
		return HEADER_H + (visible > 0 ? visible + BOTTOM_PAD : 0);
	}

	void clamp(int screenW, int screenH) {
		state.x = Math.max(2, Math.min(screenW - W - 2, state.x));
		// Оставляем свободную полосу под заголовок и поле поиска.
		state.y = Math.max(54, Math.min(screenH - HEADER_H - 2, state.y));
	}

	void render(GuiGraphics g, int mx, int my, float dt, float a, int screenW, int screenH) {
		openAnim = Anim.approach(openAnim, state.collapsed ? 0f : 1f, 16f, dt);
		clamp(screenW, screenH);

		int x = state.x;
		int y = state.y;
		int visible = Math.round(contentHeight() * openAnim);
		int total = HEADER_H + (visible > 0 ? visible + BOTTOM_PAD : 0);

		// рамка-свечение и фон
		Render2D.roundRect(g, x - 1, y - 1, W + 2, total + 2, 4, Theme.mulAlpha(Theme.withAlpha(Theme.accentDark(), 0x90), a));
		Render2D.roundRect(g, x, y, W, total, 3, Theme.mulAlpha(Theme.PANEL_BG, a));

		// заголовок
		Render2D.vGradient(g, x + 1, y + 1, W - 2, HEADER_H - 2,
				Theme.mulAlpha(Theme.PANEL_HEADER_TOP, a), Theme.mulAlpha(Theme.PANEL_HEADER_BOTTOM, a));
		Render2D.rect(g, x + 1, y + HEADER_H - 1, W - 2, 1, Theme.mulAlpha(Theme.accent(), a));
		Render2D.rect(g, x + 7, y + 8, 4, 4, Theme.mulAlpha(Theme.accent(), a));
		Render2D.text(g, category.getDisplayName(), x + 16, y + (HEADER_H - Render2D.textHeight()) / 2,
				Theme.mulAlpha(Theme.TEXT, a));
		String sign = state.collapsed ? "+" : "-";
		Render2D.text(g, sign, x + W - 10 - Render2D.textWidth(sign) / 2, y + (HEADER_H - Render2D.textHeight()) / 2,
				Theme.mulAlpha(Theme.TEXT_DIM, a), false);

		// модули
		if (visible > 0) {
			int top = y + HEADER_H;
			g.enableScissor(x, top, x + W, top + visible);
			int cy = top;
			for (ModuleButton b : visibleButtons()) {
				b.render(g, x, cy, W, mx, my, dt, a);
				cy += b.height();
			}
			g.disableScissor();
		}
	}

	boolean mouseClicked(double mx, double my, int button) {
		int x = state.x;
		int y = state.y;
		if (mx < x || mx >= x + W || my < y || my >= y + totalHeight()) return false;

		if (my < y + HEADER_H) {
			if (button == 0) {
				dragging = true;
				dragDX = (int) (mx - x);
				dragDY = (int) (my - y);
			} else if (button == 1) {
				state.collapsed = !state.collapsed;
			}
			return true;
		}
		if (!state.collapsed && openAnim > 0.5f) {
			for (ModuleButton b : visibleButtons()) {
				if (b.mouseClicked(mx, my, button)) return true;
			}
		}
		return true;
	}

	void mouseDragged(double mx, double my) {
		if (dragging) {
			state.x = (int) (mx - dragDX);
			state.y = (int) (my - dragDY);
		}
		for (ModuleButton b : buttons) b.mouseDragged(mx, my);
	}

	void mouseReleased() {
		dragging = false;
		for (ModuleButton b : buttons) b.mouseReleased();
	}
}
