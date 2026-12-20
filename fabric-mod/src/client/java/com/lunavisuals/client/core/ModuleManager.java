package com.lunavisuals.client.core;

import com.lunavisuals.client.modules.AmbienceEye;
import com.lunavisuals.client.modules.ArrowsHud;
import com.lunavisuals.client.modules.CinematicBars;
import com.lunavisuals.client.modules.BlockOutline;
import com.lunavisuals.client.modules.ArmorHud;
import com.lunavisuals.client.modules.BlockOverlay;
import com.lunavisuals.client.modules.CrosshairModule;
import com.lunavisuals.client.modules.DirectionHud;
import com.lunavisuals.client.modules.EntityHighlights;
import com.lunavisuals.client.modules.FullBright;
import com.lunavisuals.client.modules.HitFx;
import com.lunavisuals.client.modules.InfoHud;
import com.lunavisuals.client.modules.InventoryHud;
import com.lunavisuals.client.modules.InterfaceModule;
import com.lunavisuals.client.modules.Keystrokes;
import com.lunavisuals.client.modules.KeybindHud;
import com.lunavisuals.client.modules.MovementTrail;
import com.lunavisuals.client.modules.PlacementFx;
import com.lunavisuals.client.modules.PotionHud;
import com.lunavisuals.client.modules.SwordTrail;
import com.lunavisuals.client.modules.TargetEsp;
import com.lunavisuals.client.modules.Watermark;
import com.lunavisuals.client.modules.VitalsHud;
import com.lunavisuals.client.modules.Zoom;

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
		MODULES.add(new CinematicBars());
		MODULES.add(new BlockOutline());
		MODULES.add(new ArrowsHud());
		// HUD
		MODULES.add(new Watermark());
		MODULES.add(new InfoHud());
		MODULES.add(new Keystrokes());
		MODULES.add(new KeybindHud());
		MODULES.add(new ArmorHud());
		MODULES.add(new PotionHud());
		MODULES.add(new VitalsHud());
		MODULES.add(new DirectionHud());
		MODULES.add(new EntityHighlights());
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
