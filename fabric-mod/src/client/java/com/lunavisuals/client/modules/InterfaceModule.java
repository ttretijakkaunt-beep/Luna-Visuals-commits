package com.lunavisuals.client.modules;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.settings.BooleanSetting;
import com.lunavisuals.client.settings.ModeSetting;
import com.lunavisuals.client.settings.NumberSetting;

public class InterfaceModule extends Module {
	private static InterfaceModule instance;

	private static final String[] NAMES = {"Violet", "Orchid", "Indigo", "Amethyst", "Aurora", "Rose", "Amber", "Mint"};
	private static final int[] MAIN = {
			0xFF9B5CFF, 0xFFD65CFF, 0xFF7280FF, 0xFFB794F6,
			0xFF42D6C5, 0xFFFF718E, 0xFFFFC36B, 0xFF5DD6C0
	};
	private static final int[] DARK = {
			0xFF5B21B6, 0xFF7E22CE, 0xFF3730A3, 0xFF6B46C1,
			0xFF087F78, 0xFFBE3455, 0xFFB45309, 0xFF0F766E
	};

	private final ModeSetting accent = add(new ModeSetting("Accent", "Violet", NAMES));
	private final NumberSetting dim = add(new NumberSetting("Background dim", 55, 0, 90, 5));
	private final BooleanSetting notifications = add(new BooleanSetting("Notifications", true));

	public InterfaceModule() {
		super("Interface", "Look of the ClickGUI and toasts", Category.CLIENT);
		instance = this;
	}

	@Override
	public boolean isTogglable() {
		return false;
	}

	public static int accent() {
		return instance == null ? MAIN[0] : MAIN[instance.accent.index()];
	}

	public static int accentDark() {
		return instance == null ? DARK[0] : DARK[instance.accent.index()];
	}

	public static boolean notificationsEnabled() {
		return instance == null || instance.notifications.isOn();
	}

	/** 0..1 */
	public static float dimAmount() {
		return instance == null ? 0.55f : (float) (instance.dim.get() / 100.0);
	}
}
