package com.lunavisuals.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.settings.ModeSetting;
import com.lunavisuals.client.util.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Client-side outline for the single block the vanilla raycast is already targeting. */
public final class BlockOutline extends Module {
    private final ModeSetting style = add(new ModeSetting("Style", "Edge", "Edge", "Pulse", "Amber"));

    public BlockOutline() {
        super("Block Highlight", "Outlines only the block selected by the vanilla crosshair raycast", Category.RENDER);
    }

    public static void renderTargetBlock(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !(mc.hitResult instanceof BlockHitResult hit)) return;
        BlockOutline module;
        try {
            module = com.lunavisuals.client.core.ModuleManager.get(BlockOutline.class);
        } catch (IllegalStateException ignored) {
            return;
        }
        if (!module.isEnabled() || context.matrixStack() == null || context.consumers() == null) return;

        int color = module.style.is("Amber") ? 0xFFFFC36B : Theme.accent();
        if (module.style.is("Pulse")) {
            float pulse = (float) ((Math.sin(System.nanoTime() / 250_000_000.0) + 1) * 0.5);
            color = Theme.lerp(Theme.accentDark(), Theme.accent(), pulse);
        }
        PoseStack pose = context.matrixStack();
        Vec3 camera = context.camera().getPosition();
        VertexConsumer lines = context.consumers().getBuffer(RenderType.lines());
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        AABB bounds = new AABB(hit.getBlockPos()).inflate(0.002);
        LevelRenderer.renderLineBox(pose, lines, bounds,
                ((color >> 16) & 0xFF) / 255f,
                ((color >> 8) & 0xFF) / 255f,
                (color & 0xFF) / 255f,
                0.95f);
        pose.popPose();
    }
}
