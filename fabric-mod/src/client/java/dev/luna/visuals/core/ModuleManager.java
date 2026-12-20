package dev.luna.visuals.core;

import dev.luna.visuals.modules.AmbienceEye;
import dev.luna.visuals.modules.ArmorHud;
import dev.luna.visuals.modules.BlockOverlay;
import dev.luna.visuals.modules.CrosshairModule;
import dev.luna.visuals.modules.DirectionHud;
import dev.luna.visuals.modules.FullBright;
import dev.luna.visuals.modules.HitFx;
import dev.luna.visuals.modules.InfoHud;
import dev.luna.visuals.modules.InventoryHud;
import dev.luna.visuals.modules.InterfaceModule;
import dev.luna.visuals.modules.Keystrokes;
import dev.luna.visuals.modules.KeybindHud;
import dev.luna.visuals.modules.MovementTrail;
import dev.luna.visuals.modules.PlacementFx;
import dev.luna.visuals.modules.PotionHud;
import dev.luna.visuals.modules.SwordTrail;
import dev.luna.visuals.modules.TargetEsp;
import dev.luna.visuals.modules.Watermark;
import dev.luna.visuals.modules.VitalsHud;
import dev.luna.visuals.modules.Zoom;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModuleManager {
	private static final List<Module> MODULES = new ArrayList<>();

	private ModuleManager() {
	}

	public static void init() {
		MODULES.clear();
		// Render
		MODULES.add(new FullBright());
		MODULES.add(new Zoom());
		MODULES.add(new CrosshairModule());
		MODULES.add(new MovementTrail());
		MODULES.add(new PlacementFx());
		MODULES.add(new SwordTrail());
		MODULES.add(new HitFx());
		MODULES.add(new TargetEsp());
		MODULES.add(new BlockOverlay());
		MODULES.add(new AmbienceEye());
		// HUD
		MODULES.add(new Watermark());
		MODULES.add(new InfoHud());
		MODULES.add(new Keystrokes());
		MODULES.add(new KeybindHud());
		MODULES.add(new ArmorHud());
		MODULES.add(new PotionHud());
		MODULES.add(new VitalsHud());
		MODULES.add(new DirectionHud());
		MODULES.add(new InventoryHud());
		// Client
		MODULES.add(new InterfaceModule());

		// Значения по умолчанию — чтобы сразу было что смотреть.
		get(Watermark.class).setEnabledSilently(true);
		get(InfoHud.class).setEnabledSilently(true);
		get(Keystrokes.class).setEnabledSilently(true);
	}

	public static List<Module> all() {
		return Collections.unmodifiableList(MODULES);
	}

	public static List<Module> byCategory(Category category) {
		List<Module> result = new ArrayList<>();
		for (Module m : MODULES) {
			if (m.getCategory() == category) result.add(m);
		}
		return result;
	}

	@SuppressWarnings("unchecked")
	public static <T extends Module> T get(Class<T> type) {
		for (Module m : MODULES) {
			if (m.getClass() == type) return (T) m;
		}
		throw new IllegalStateException("Module not registered: " + type.getName());
	}
}
