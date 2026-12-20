package com.lunavisuals.client.gui;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.ConfigManager;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.modules.InterfaceModule;
import com.lunavisuals.client.util.Anim;
import com.lunavisuals.client.util.Render2D;
import com.lunavisuals.client.util.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class ClickGuiScreen extends Screen {
	private static final int GAP = 10;

	/** Модуль, который сейчас ждёт нажатия клавиши для бинда. */
	static Module bindingModule;
	/** Модуль под курсором в текущем кадре (для подсказки). */
	static Module hoveredModule;

	private final List<Panel> panels = new ArrayList<>();
	static String searchQuery = "";
	private float openAnim;
	private long lastNanos = System.nanoTime();

	public ClickGuiScreen() {
		super(Component.literal("Luna ClickGUI"));
	}

	@Override
	protected void init() {
		panels.clear();
		bindingModule = null;
		searchQuery = "";

		Category[] categories = Category.values();
		int total = categories.length * Panel.W + (categories.length - 1) * GAP;
		int startX = (this.width - total) / 2;

		for (int i = 0; i < categories.length; i++) {
			Panel panel = new Panel(categories[i]);
			if (!panel.state.placed) {
				panel.state.x = startX + i * (Panel.W + GAP);
				panel.state.y = 58;
				panel.state.placed = true;
			}
			panel.clamp(this.width, this.height);
			panels.add(panel);
		}
	}

	static boolean matchesSearch(Module module) {
		if (searchQuery.isBlank()) return true;
		String query = searchQuery.toLowerCase(java.util.Locale.ROOT);
		return module.getName().toLowerCase(java.util.Locale.ROOT).contains(query)
				|| module.getDescription().toLowerCase(java.util.Locale.ROOT).contains(query);
	}

	private int matchingModuleCount() {
		int count = 0;
		for (Module module : com.lunavisuals.client.core.ModuleManager.all()) {
			if (matchesSearch(module)) count++;
		}
		return count;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Ванильный фон (с блюром) не нужен — рисуем свой градиент в render(). */
	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - lastNanos) / 1_000_000_000f);
		lastNanos = now;
		openAnim = Math.min(1f, openAnim + dt * 6f);
		float a = Anim.easeOutCubic(openAnim);

		hoveredModule = null;

		// фон: чёрный → глубокий фиолетовый
		float dim = InterfaceModule.dimAmount();
		int top = Theme.withAlpha(0x05020A, (int) (255 * Math.min(1f, dim * 1.15f) * a));
		int bottom = Theme.withAlpha(0x22093F, (int) (255 * dim * a));
		Render2D.vGradient(g, 0, 0, this.width, this.height, top, bottom);

		// заголовок клиента
		String brand = "LUNA VISUALS";
		int bw = Render2D.textWidth(brand);
		Render2D.gradientText(g, brand, (this.width - bw) / 2, 12, Theme.mulAlpha(Theme.accent(), a), Theme.mulAlpha(0xFFE6D8FF, a), true);
		Render2D.rect(g, this.width / 2 - 28, 24, 56, 1, Theme.mulAlpha(Theme.accent(), a));

		// Быстрый поиск по названию и описанию — вдохновлён Spotlight-поиском LynxWave.
		int searchW = Math.min(260, Math.max(180, this.width - 24));
		int searchX = (this.width - searchW) / 2;
		int searchY = 31;
		Render2D.roundRect(g, searchX, searchY, searchW, 18, 4, Theme.mulAlpha(0xE70B0714, a));
		Render2D.outline(g, searchX, searchY, searchW, 18,
				Theme.mulAlpha(Theme.withAlpha(searchQuery.isEmpty() ? Theme.TEXT_DIM : Theme.accent(), 0xA0), a));
		String searchLabel = searchQuery.isEmpty() ? "Поиск модулей…" : searchQuery;
		Render2D.text(g, "⌕", searchX + 7, searchY + 5, Theme.mulAlpha(Theme.accent(), a));
		Render2D.text(g, searchLabel, searchX + 19, searchY + 5,
				Theme.mulAlpha(searchQuery.isEmpty() ? Theme.TEXT_DIM : Theme.TEXT, a));
		if (!searchQuery.isEmpty()) {
			String resultCount = Integer.toString(matchingModuleCount());
			Render2D.text(g, resultCount, searchX + searchW - Render2D.textWidth(resultCount) - 7,
					searchY + 5, Theme.mulAlpha(Theme.TEXT_DIM, a), false);
		}

		for (Panel p : panels) {
			p.render(g, mouseX, mouseY, dt, a, this.width, this.height);
		}

		// подсказка с описанием модуля
		if (hoveredModule != null && bindingModule == null) {
			String desc = hoveredModule.getDescription();
			int tw = Render2D.textWidth(desc) + 10;
			int tx = Math.min(mouseX + 10, this.width - tw - 2);
			int ty = Math.min(mouseY + 12, this.height - 18);
			Render2D.roundRect(g, tx, ty, tw, 15, 3, Theme.mulAlpha(0xF00B0714, a));
			Render2D.outline(g, tx, ty, tw, 15, Theme.mulAlpha(Theme.withAlpha(Theme.accent(), 0x90), a));
			Render2D.text(g, desc, tx + 5, ty + 4, Theme.mulAlpha(Theme.TEXT, a), false);
		}

		// подсказки внизу
		String hint = "Type to search  |  LMB toggle  |  RMB settings  |  MMB bind  |  ESC clear / close";
		Render2D.centeredText(g, hint, this.width / 2, this.height - 14, Theme.mulAlpha(Theme.TEXT_DIM, a));

		// ожидание клавиши для бинда
		if (bindingModule != null) {
			String msg = "Press a key to bind " + bindingModule.getName() + "   (BACKSPACE = clear, ESC = cancel)";
			int mw = Render2D.textWidth(msg) + 24;
			int mx = (this.width - mw) / 2;
			int my = this.height / 2 - 12;
			Render2D.roundRect(g, mx - 1, my - 1, mw + 2, 26, 4, Theme.withAlpha(Theme.accentDark(), 0xC0));
			Render2D.roundRect(g, mx, my, mw, 24, 3, 0xF20B0714);
			Render2D.centeredText(g, msg, this.width / 2, my + 8, Theme.TEXT);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (bindingModule != null) {
			bindingModule = null;
			return true;
		}
		double mx = event.x();
		double my = event.y();
		int button = event.button();

		for (int i = panels.size() - 1; i >= 0; i--) {
			Panel p = panels.get(i);
			if (p.mouseClicked(mx, my, button)) {
				// поднимаем кликнутую панель наверх
				panels.remove(i);
				panels.add(p);
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		for (Panel p : panels) p.mouseDragged(event.x(), event.y());
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		for (Panel p : panels) p.mouseReleased();
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();

		if (bindingModule != null) {
			if (key == GLFW.GLFW_KEY_ESCAPE) {
				// отмена
			} else if (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) {
				bindingModule.setBind(Module.NO_BIND);
			} else {
				bindingModule.setBind(key);
			}
			bindingModule = null;
			ConfigManager.save();
			return true;
		}

		if (key == GLFW.GLFW_KEY_BACKSPACE && !searchQuery.isEmpty()) {
			int end = searchQuery.offsetByCodePoints(searchQuery.length(), -1);
			searchQuery = searchQuery.substring(0, end);
			return true;
		}
		if (key == GLFW.GLFW_KEY_ESCAPE && !searchQuery.isEmpty()) {
			searchQuery = "";
			return true;
		}
		if (key == GLFW.GLFW_KEY_SPACE) {
			searchQuery += " ";
			return true;
		}
		String typed = GLFW.glfwGetKeyName(key, 0);
		if (typed != null && typed.length() == 1 && Character.isLetterOrDigit(typed.charAt(0)) && searchQuery.length() < 32) {
			searchQuery += typed.toLowerCase(java.util.Locale.ROOT);
			return true;
		}

		if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		bindingModule = null;
		hoveredModule = null;
		ConfigManager.save();
		super.onClose();
	}
}
