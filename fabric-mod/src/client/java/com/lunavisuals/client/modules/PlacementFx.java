package com.lunavisuals.client.modules;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.settings.ModeSetting;
import com.lunavisuals.client.settings.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.phys.BlockHitResult;

/** Эффект в точке, где ты ставишь блок (срабатывает на реальное использование блока, а не на зажатую кнопку). */
public final class PlacementFx extends Module {
	private final ModeSetting style = add(new ModeSetting("Effect", "Spark", "Spark", "Soul", "Heart", "Prism"));
	private final NumberSetting amount = add(new NumberSetting("Amount", 6, 2, 20, 1));
	private int cooldown;

	public PlacementFx() {
		super("Placement FX", "Adds a small client-side effect when placing blocks", Category.RENDER);
	}

	@Override
	public void onTick(Minecraft mc) {
		if (cooldown > 0) cooldown--;
	}

	@Override
	public void onUseBlock(Minecraft mc, BlockHitResult hit, InteractionHand hand) {
		if (mc.player == null || mc.level == null || cooldown > 0) return;
		if (!(mc.player.getItemInHand(hand).getItem() instanceof BlockItem)) return;

		BlockPos placePos = hit.getBlockPos().relative(hit.getDirection());
		double x = placePos.getX() + 0.5;
		double y = placePos.getY() + 0.55;
		double z = placePos.getZ() + 0.5;
		ParticleOptions particle = style.is("Soul") ? ParticleTypes.SOUL
				: style.is("Heart") ? ParticleTypes.HEART
				: style.is("Prism") ? ParticleTypes.HAPPY_VILLAGER
				: ParticleTypes.END_ROD;
		for (int i = 0; i < amount.intValue(); i++) {
			mc.level.addParticle(particle, x, y, z,
					(mc.level.random.nextDouble() - 0.5) * 0.12,
					0.025 + mc.level.random.nextDouble() * 0.08,
					(mc.level.random.nextDouble() - 0.5) * 0.12);
		}
		cooldown = 3;
	}
}
