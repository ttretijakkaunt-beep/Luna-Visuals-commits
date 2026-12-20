package com.lunavisuals.client.modules;

import com.lunavisuals.client.LunaVisuals;
import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.settings.BooleanSetting;
import com.lunavisuals.client.settings.NumberSetting;
import com.lunavisuals.client.util.Anim;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;

/** Зум на удерживаемую клавишу (по умолчанию C, меняется в Controls → Luna Visuals). */
public class Zoom extends Module {
	private final NumberSetting zoomFov = add(new NumberSetting("Zoom FOV", 30, 30, 70, 1));
	private final BooleanSetting smooth = add(new BooleanSetting("Smooth", true));

	private Integer savedFov;
	private double current;

	public Zoom() {
		super("Zoom", "Hold the Zoom key to zoom in", Category.RENDER);
	}

	private static boolean zoomHeld(Minecraft mc) {
		return LunaVisuals.zoomKey != null && LunaVisuals.zoomKey.isDown() && mc.screen == null;
	}

	@Override
	public void onFrame(Minecraft mc, float dt) {
		update(mc, dt);
	}

	@Override
	public void onTick(Minecraft mc) {
		update(mc, 0.05f);
	}

	private void update(Minecraft mc, float dt) {
		boolean want = zoomHeld(mc);
		OptionInstance<Integer> option = mc.options.fov();

		if (savedFov == null) {
			if (!want) return;
			savedFov = option.get();
			current = savedFov;
		}

		double target = want ? zoomFov.get() : savedFov;
		current = smooth.isOn() ? Anim.approach((float) current, (float) target, 14f, dt) : target;

		int value = (int) Math.round(current);
		int shown = option.get();
		if (shown != value) {
			option.set(value);
		}
		if (!want && value == savedFov) {
			savedFov = null;
		}
	}

	@Override
	protected void onDisable() {
		restore(Minecraft.getInstance());
	}

	@Override
	public void onShutdown(Minecraft mc) {
		restore(mc);
	}

	private void restore(Minecraft mc) {
		if (savedFov != null) {
			mc.options.fov().set(savedFov);
			savedFov = null;
		}
	}
}
