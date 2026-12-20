package com.lunavisuals.client.settings;

import com.google.gson.JsonElement;

import java.util.function.BooleanSupplier;

/** Базовая настройка модуля. */
public abstract class Setting<T> {
	protected final String name;
	protected T value;
	protected final T defaultValue;
	private BooleanSupplier visible = () -> true;

	protected Setting(String name, T defaultValue) {
		this.name = name;
		this.value = defaultValue;
		this.defaultValue = defaultValue;
	}

	public String getName() {
		return name;
	}

	public T get() {
		return value;
	}

	public void set(T value) {
		this.value = value;
	}

	public void reset() {
		this.value = defaultValue;
	}

	/** Настройка показывается в GUI только когда условие выполняется. */
	public Setting<T> visibleWhen(BooleanSupplier condition) {
		this.visible = condition;
		return this;
	}

	public boolean isVisible() {
		return visible.getAsBoolean();
	}

	public abstract JsonElement toJson();

	public abstract void fromJson(JsonElement element);
}
