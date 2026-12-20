package com.lunavisuals.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.settings.BooleanSetting;
import com.lunavisuals.client.settings.ModeSetting;
import com.lunavisuals.client.util.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Visible-only outline boxes adapted from LynxWave's EntityESP visual module. */
public final class EntityHighlights extends Module {
    private final BooleanSetting livingOnly = add(new BooleanSetting("Living only", true));
    private final BooleanSetting healthTint = add(new BooleanSetting("Health tint", true));
    private final ModeSetting style = add(new ModeSetting("Style", "Luna", "Luna", "Health"));

    public EntityHighlights() {
        super("Entity Highlights", "Outlines visible entities only; no through-wall rendering", Category.RENDER);
    }

    public static void renderVisibleEntities(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || context.matrixStack() == null || context.consumers() == null) return;
        EntityHighlights module;
        try {
            module = com.lunavisuals.client.core.ModuleManager.get(EntityHighlights.class);
        } catch (IllegalStateException ignored) {
            return;
        }
        if (!module.isEnabled()) return;

        PoseStack pose = context.matrixStack();
        Vec3 camera = context.camera().getPosition();
        VertexConsumer lines = context.consumers().getBuffer(RenderType.lines());
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity == mc.player || entity.isRemoved() || !entity.isAlive() || entity.isInvisible()) continue;
            if (module.livingOnly.isOn() && !(entity instanceof LivingEntity)) continue;
            if (!mc.player.hasLineOfSight(entity)) continue;

            int color = module.color(entity);
            AABB box = entity.getBoundingBox().inflate(0.015);
            LevelRenderer.renderLineBox(pose, lines, box,
                    ((color >> 16) & 0xFF) / 255f,
                    ((color >> 8) & 0xFF) / 255f,
                    (color & 0xFF) / 255f,
                    0.9f);
        }
        pose.popPose();
    }

    private int color(Entity entity) {
        if (healthTint.isOn() && style.is("Health") && entity instanceof LivingEntity living) {
            float ratio = living.getMaxHealth() <= 0 ? 1f : Math.max(0f, Math.min(1f, living.getHealth() / living.getMaxHealth()));
            return Theme.lerp(0xFFFF5269, 0xFF61E5A1, ratio);
        }
        return Theme.accent();
    }
}
