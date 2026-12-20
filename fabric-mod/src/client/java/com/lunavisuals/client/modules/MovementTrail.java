package com.lunavisuals.client.modules;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.settings.ModeSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

/** Lightweight client-only movement trail. */
public final class MovementTrail extends Module {
    private final ModeSetting style = add(new ModeSetting("Style", "Violet", "Violet", "Soul", "Spark", "Prism"));
    private int ticks;

    public MovementTrail() {
        super("Trails", "Leaves a selectable particle trail while moving", Category.RENDER);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null || mc.level == null || ++ticks % 3 != 0) return;
        double speed = mc.player.getDeltaMovement().horizontalDistanceSqr();
        if (speed < 0.0025 || mc.player.isFallFlying()) return;
        ParticleOptions particle = style.is("Soul") ? ParticleTypes.SOUL
                : style.is("Spark") ? ParticleTypes.END_ROD
                : style.is("Prism") ? ParticleTypes.HAPPY_VILLAGER
                : ParticleTypes.WITCH;
        double x = mc.player.getX() - mc.player.getDeltaMovement().x * 1.5;
        double y = mc.player.getY() + 0.12;
        double z = mc.player.getZ() - mc.player.getDeltaMovement().z * 1.5;
        mc.level.addParticle(particle, x, y, z, 0, 0.015, 0);
    }
}
