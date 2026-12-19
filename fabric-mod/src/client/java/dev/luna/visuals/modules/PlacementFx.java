package dev.luna.visuals.modules;

import dev.luna.visuals.core.Category;
import dev.luna.visuals.core.Module;
import dev.luna.visuals.settings.ModeSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Cosmetic feedback near the targeted block while the player places blocks. */
public final class PlacementFx extends Module {
    private final ModeSetting style = add(new ModeSetting("Effect", "Spark", "Spark", "Soul", "Heart", "Prism"));
    private int cooldown;

    public PlacementFx() {
        super("Placement FX", "Adds a small client-side effect when placing blocks", Category.RENDER);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (cooldown > 0) cooldown--;
        if (mc.player == null || mc.level == null || mc.options == null || !mc.options.keyUse.isDown() || cooldown > 0) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos placePos = hit.getBlockPos().relative(hit.getDirection());
        double x = placePos.getX() + 0.5;
        double y = placePos.getY() + 0.55;
        double z = placePos.getZ() + 0.5;
        ParticleOptions particle = style.is("Soul") ? ParticleTypes.SOUL
                : style.is("Heart") ? ParticleTypes.HEART
                : style.is("Prism") ? ParticleTypes.HAPPY_VILLAGER
                : ParticleTypes.END_ROD;
        for (int i = 0; i < 5; i++) {
            mc.level.addParticle(particle, x, y, z,
                    (mc.level.random.nextDouble() - 0.5) * 0.12,
                    0.025 + mc.level.random.nextDouble() * 0.08,
                    (mc.level.random.nextDouble() - 0.5) * 0.12);
        }
        cooldown = 8;
    }
}
