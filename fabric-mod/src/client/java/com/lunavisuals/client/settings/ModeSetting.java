package com.lunavisuals.client.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.List;

public class ModeSetting extends Setting<String> {
	private final List<String> modes;

	public ModeSetting(String name, String defaultValue, String... modes) {
		super(name, defaultValue);
		this.modes = List.of(modes);
	}

	public List<String> getModes() {
		return modes;
	}

	public boolean is(String mode) {
		return value.equalsIgnoreCase(mode);
	}

	public int index() {
		int i = modes.indexOf(value);
		return Math.max(i, 0);
	}

	public void next() {
		value = modes.get((index() + 1) % modes.size());
	}

	public void prev() {
		value = modes.get((index() - 1 + modes.size()) % modes.size());
	}

	@Override
	public void set(String v) {
		if (modes.contains(v)) {
			this.value = v;
		}
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(value);
	}

	@Override
	public void fromJson(JsonElement element) {
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
			set(element.getAsString());
		}
	}
}
