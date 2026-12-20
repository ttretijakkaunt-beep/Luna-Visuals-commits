package com.lunavisuals.client.core;

import com.lunavisuals.client.settings.Setting;
import com.lunavisuals.client.gui.Notifications;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class Module {
	public static final int NO_BIND = -1;

	private final String name;
	private final String description;
	private final Category category;
	private final List<Setting<?>> settings = new ArrayList<>();
	private boolean enabled;
	private int bind = NO_BIND;
	private int hudX;
	private int hudY;
	private boolean hudPositionSet;

	protected Module(String name, String description, Category category) {
		this.name = name;
		this.description = description;
		this.category = category;
	}

	protected <S extends Setting<?>> S add(S setting) {
		settings.add(setting);
		return setting;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public Category getCategory() {
		return category;
	}

	public List<Setting<?>> getSettings() {
		return Collections.unmodifiableList(settings);
	}

	public boolean hasVisibleSettings() {
		for (Setting<?> s : settings) {
			if (s.isVisible()) return true;
		}
		return false;
	}

	public boolean isEnabled() {
		return enabled;
	}

	/** Модули-«настройки» (Interface) нельзя выключить. */
	public boolean isTogglable() {
		return true;
	}

	public int getBind() {
		return bind;
	}

	public void setBind(int bind) {
		this.bind = bind;
	}

	/** True for an on-screen widget that can be positioned while the chat cursor is visible. */
	public boolean isHudDraggable() { return false; }
	public int getHudWidth(Minecraft mc) { return 0; }
	public int getHudHeight(Minecraft mc) { return 0; }
	public int getDefaultHudX(int screenWidth, Minecraft mc) { return 0; }
	public int getDefaultHudY(int screenHeight, Minecraft mc) { return 0; }
	public boolean hasHudPosition() { return hudPositionSet; }
	public int hudX(int defaultX, int screenWidth, Minecraft mc) {
		return clamp(hudPositionSet ? hudX : defaultX, 0, Math.max(0, screenWidth - getHudWidth(mc)));
	}
	public int hudY(int defaultY, int screenHeight, Minecraft mc) {
		return clamp(hudPositionSet ? hudY : defaultY, 0, Math.max(0, screenHeight - getHudHeight(mc)));
	}
	public int getHudPositionX() { return hudX; }
	public int getHudPositionY() { return hudY; }
	public void setHudPosition(int x, int y, int screenWidth, int screenHeight, Minecraft mc) {
		hudX = clamp(x, 0, Math.max(0, screenWidth - getHudWidth(mc)));
		hudY = clamp(y, 0, Math.max(0, screenHeight - getHudHeight(mc)));
		hudPositionSet = true;
	}
	public void loadHudPosition(int x, int y) {
		hudX = Math.max(0, x);
		hudY = Math.max(0, y);
		hudPositionSet = true;
	}
	private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }

	public void setEnabled(boolean value) {
		setEnabled(value, false);
	}

	public void setEnabled(boolean value, boolean notify) {
		if (!isTogglable() || this.enabled == value) return;
		this.enabled = value;
		if (value) {
			onEnable();
		} else {
			onDisable();
		}
		if (notify) {
			Notifications.push(name, value);
		}
	}

	public void toggle() {
		setEnabled(!enabled, true);
	}

	/** Для загрузки конфига: выставляет состояние без уведомлений. */
	public void setEnabledSilently(boolean value) {
		if (!isTogglable()) return;
		if (this.enabled == value) return;
		this.enabled = value;
		if (value) onEnable();
		else onDisable();
	}

	protected void onEnable() {
	}

	protected void onDisable() {
	}

	/** Раз в клиентский тик, только когда модуль включён и мир загружен. */
	public void onTick(Minecraft mc) {
	}

	/** Каждый кадр, пока HUD виден. */
	public void onFrame(Minecraft mc, float deltaSeconds) {
	}

	/** Отрисовка на HUD, только когда модуль включён. */
	public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
	}

	/** Вызывается при выходе из мира / закрытии клиента. */
	public void onShutdown(Minecraft mc) {
	}

	/** Клиент ударил сущность (вызывается только у включённых модулей). */
	public void onAttack(Minecraft mc, Entity target) {
	}

	/** Клиент использует предмет на блоке, например ставит блок (только у включённых модулей). */
	public void onUseBlock(Minecraft mc, BlockHitResult hit, InteractionHand hand) {
	}
}
