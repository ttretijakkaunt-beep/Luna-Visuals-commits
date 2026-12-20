package com.lunavisuals.client.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.lunavisuals.client.LunaVisuals;
import com.lunavisuals.client.gui.GuiState;
import com.lunavisuals.client.settings.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Сохраняет модули, настройки, бинды и положение панелей в config/lunavisuals.json. */
public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private ConfigManager() {
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("lunavisuals.json");
	}

	public static void save() {
		try {
			JsonObject root = new JsonObject();
			JsonObject modules = new JsonObject();
			for (Module m : ModuleManager.all()) {
				JsonObject o = new JsonObject();
				o.addProperty("enabled", m.isEnabled());
				o.addProperty("bind", m.getBind());
				JsonObject s = new JsonObject();
				for (Setting<?> setting : m.getSettings()) {
					s.add(setting.getName(), setting.toJson());
				}
				o.add("settings", s);
				if (m.hasHudPosition()) {
					JsonObject position = new JsonObject();
					position.addProperty("x", m.getHudPositionX());
					position.addProperty("y", m.getHudPositionY());
					o.add("hudPosition", position);
				}
				modules.add(m.getName(), o);
			}
			root.add("modules", modules);
			root.add("gui", GuiState.toJson());

			Path path = file();
			Files.createDirectories(path.getParent());
			try (Writer w = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				GSON.toJson(root, w);
			}
		} catch (Exception e) {
			LunaVisuals.LOGGER.error("Не удалось сохранить конфиг", e);
		}
	}

	public static void load() {
		Path path = file();
		if (!Files.exists(path)) {
			save();
			return;
		}
		try (Reader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			JsonElement parsed = JsonParser.parseReader(r);
			if (!parsed.isJsonObject()) return;
			JsonObject root = parsed.getAsJsonObject();

			JsonObject modules = root.has("modules") && root.get("modules").isJsonObject()
					? root.getAsJsonObject("modules") : new JsonObject();
			for (Module m : ModuleManager.all()) {
				if (!modules.has(m.getName()) || !modules.get(m.getName()).isJsonObject()) continue;
				JsonObject o = modules.getAsJsonObject(m.getName());

				if (o.has("bind") && o.get("bind").isJsonPrimitive()) {
					m.setBind(o.get("bind").getAsInt());
				}
				if (m.isHudDraggable() && o.has("hudPosition") && o.get("hudPosition").isJsonObject()) {
					JsonObject position = o.getAsJsonObject("hudPosition");
					if (position.has("x") && position.has("y")) {
						m.loadHudPosition(position.get("x").getAsInt(), position.get("y").getAsInt());
					}
				}
				if (o.has("settings") && o.get("settings").isJsonObject()) {
					JsonObject s = o.getAsJsonObject("settings");
					for (Setting<?> setting : m.getSettings()) {
						if (s.has(setting.getName())) {
							setting.fromJson(s.get(setting.getName()));
						}
					}
				}
				if (o.has("enabled") && o.get("enabled").isJsonPrimitive()) {
					m.setEnabledSilently(o.get("enabled").getAsBoolean());
				}
			}
			if (root.has("gui") && root.get("gui").isJsonObject()) {
				GuiState.fromJson(root.getAsJsonObject("gui"));
			}
		} catch (IOException | RuntimeException e) {
			LunaVisuals.LOGGER.error("Не удалось прочитать конфиг, использую значения по умолчанию", e);
		}
	}
}
