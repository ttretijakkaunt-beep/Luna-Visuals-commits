package com.lunavisuals.client.gui;

import com.google.gson.JsonObject;
import com.lunavisuals.client.core.Category;

import java.util.EnumMap;
import java.util.Map;

/** Запоминает положение и свёрнутость панелей между открытиями GUI. */
public final class GuiState {
	public static final class PanelState {
		public int x;
		public int y;
		public boolean collapsed;
		public boolean placed;
	}

	private static final Map<Category, PanelState> PANELS = new EnumMap<>(Category.class);

	private GuiState() {
	}

	public static PanelState of(Category category) {
		return PANELS.computeIfAbsent(category, c -> new PanelState());
	}

	public static JsonObject toJson() {
		JsonObject root = new JsonObject();
		for (Category c : Category.values()) {
			PanelState s = of(c);
			if (!s.placed) continue;
			JsonObject o = new JsonObject();
			o.addProperty("x", s.x);
			o.addProperty("y", s.y);
			o.addProperty("collapsed", s.collapsed);
			root.add(c.name(), o);
		}
		return root;
	}

	public static void fromJson(JsonObject root) {
		for (Category c : Category.values()) {
			if (!root.has(c.name()) || !root.get(c.name()).isJsonObject()) continue;
			JsonObject o = root.getAsJsonObject(c.name());
			PanelState s = of(c);
			if (o.has("x")) s.x = o.get("x").getAsInt();
			if (o.has("y")) s.y = o.get("y").getAsInt();
			if (o.has("collapsed")) s.collapsed = o.get("collapsed").getAsBoolean();
			s.placed = true;
		}
	}
}
