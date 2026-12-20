package com.lunavisuals.client.modules;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public class FullBright extends Module {
	private boolean applied;

	public FullBright() {
		super("FullBright", "Full brightness everywhere (client-side night vision)", Category.RENDER);
	}

	@Override
	public void onTick(Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null) return;
		MobEffectInstance current = player.getEffect(MobEffects.NIGHT_VISION);
		if (current == null || current.getDuration() < 400) {
			player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0, false, false, false));
			applied = true;
		}
	}

	@Override
	protected void onDisable() {
		remove(Minecraft.getInstance());
	}

	@Override
	public void onShutdown(Minecraft mc) {
		remove(mc);
	}

	private void remove(Minecraft mc) {
		if (applied && mc.player != null) {
			mc.player.removeEffect(MobEffects.NIGHT_VISION);
		}
		applied = false;
	}
}
