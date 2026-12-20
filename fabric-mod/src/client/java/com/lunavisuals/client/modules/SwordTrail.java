package com.lunavisuals.client.modules;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.settings.ModeSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

/** Decorative attack trail; it does not alter combat or send extra input. */
public final class SwordTrail extends Module {
    private final ModeSetting style = add(new ModeSetting("Style", "Rift", "Rift", "Arc"));
    private int cooldown;

    public SwordTrail() {
        super("Sword Trail", "Adds a cosmetic particle trail while attacking", Category.RENDER);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (cooldown > 0) cooldown--;
        if (mc.player == null || mc.level == null || mc.options == null
                || mc.player.getMainHandItem().isEmpty() || !mc.options.keyAttack.isDown() || cooldown > 0) return;
        ParticleOptions particle = style.is("Arc") ? ParticleTypes.SWEEP_ATTACK : ParticleTypes.CRIT;
        double x = mc.player.getX() + mc.player.getLookAngle().x * 0.75;
        double y = mc.player.getY() + mc.player.getEyeHeight() * 0.65;
        double z = mc.player.getZ() + mc.player.getLookAngle().z * 0.75;
        mc.level.addParticle(particle, x, y, z, 0, 0.02, 0);
        if (style.is("Rift")) mc.level.addParticle(ParticleTypes.END_ROD, x, y + 0.08, z, 0, 0.01, 0);
        cooldown = 3;
    }
}
