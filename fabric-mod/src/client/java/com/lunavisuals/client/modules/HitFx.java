package com.lunavisuals.client.modules;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.settings.BooleanSetting;
import com.lunavisuals.client.settings.ModeSetting;
import com.lunavisuals.client.settings.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;

/** Косметический всплеск частиц при ударе и при убийстве. Только на клиенте, геймплей не меняет. */
public final class HitFx extends Module {
	private final ModeSetting style = add(new ModeSetting("Style", "Violet", "Violet", "Crit", "Sparks", "Souls", "Hearts"));
	private final NumberSetting amount = add(new NumberSetting("Amount", 10, 3, 30, 1));
	private final BooleanSetting killBurst = add(new BooleanSetting("Kill burst", true));

	private Entity lastTarget;
	private int lastTargetTicks;

	public HitFx() {
		super("Hit FX", "Particle burst when you hit or kill something", Category.RENDER);
	}

	@Override
	public void onAttack(Minecraft mc, Entity target) {
		if (mc.level == null || target == null) return;
		burst(mc, target, amount.intValue());
		lastTarget = target;
		lastTargetTicks = 60;
	}

	@Override
	public void onTick(Minecraft mc) {
		if (lastTarget == null) return;
		if (--lastTargetTicks <= 0 || mc.level == null) {
			lastTarget = null;
			return;
		}
		if (killBurst.isOn() && !lastTarget.isAlive()) {
			burst(mc, lastTarget, amount.intValue() * 2);
			lastTarget = null;
		}
	}

	@Override
	protected void onDisable() {
		lastTarget = null;
	}

	private void burst(Minecraft mc, Entity target, int count) {
		double w = Math.max(0.3, target.getBbWidth());
		double h = Math.max(0.3, target.getBbHeight());
		for (int i = 0; i < count; i++) {
			double x = target.getX() + (mc.level.random.nextDouble() - 0.5) * w;
			double y = target.getY() + mc.level.random.nextDouble() * h;
			double z = target.getZ() + (mc.level.random.nextDouble() - 0.5) * w;
			double vx = (mc.level.random.nextDouble() - 0.5) * 0.25;
			double vy = mc.level.random.nextDouble() * 0.2;
			double vz = (mc.level.random.nextDouble() - 0.5) * 0.25;
			mc.level.addParticle(particle(i), x, y, z, vx, vy, vz);
		}
	}

	private ParticleOptions particle(int index) {
		return switch (style.get()) {
			case "Crit" -> ParticleTypes.CRIT;
			case "Sparks" -> ParticleTypes.END_ROD;
			case "Souls" -> ParticleTypes.SOUL;
			case "Hearts" -> ParticleTypes.HEART;
			default -> (index % 2 == 0) ? ParticleTypes.WITCH : ParticleTypes.END_ROD;
		};
	}
}
