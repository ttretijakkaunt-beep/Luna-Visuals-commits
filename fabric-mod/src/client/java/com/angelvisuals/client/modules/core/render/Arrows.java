package com.angelvisuals.client.modules.core.render;

import com.google.common.eventbus.Subscribe;
import com.angelvisuals.client.api.compat.RenderSystem;
import com.angelvisuals.client.api.nullcry.ClientApi;
import com.angelvisuals.client.api.nullcry.events.core.render.RenderEvent;
import com.angelvisuals.client.api.nullcry.helper.entity.MovingUtil;
import com.angelvisuals.client.api.nullcry.helper.math.MathUtil;
import com.angelvisuals.client.api.nullcry.modules.Module;
import com.angelvisuals.client.api.nullcry.modules.ModuleCategory;
import com.angelvisuals.client.api.nullcry.modules.settings.*;
import com.angelvisuals.client.api.nullcry.render.ClientTexture;
import com.angelvisuals.client.api.nullcry.render.ColorUtils;
import com.angelvisuals.client.api.nullcry.render.core.builders.Builder;
import com.angelvisuals.client.api.nullcry.render.core.builders.states.QuadColorState;
import com.angelvisuals.client.api.nullcry.render.core.builders.states.SizeState;
import lombok.Getter;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.awt.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Arrows extends Module {

    public Arrows() {
        super("Arrows", ModuleCategory.Render, "Отображает стрелочки к целям");
    }

    CheckBox showInThirdPerson = new CheckBox("Отображать при F5", () -> true).defaultValue(false).register(this);
    Slider radius = new Slider("Радиус", () -> true).set(10f, 100f, 0.1f).defaultValue(50f).register(this);
    Slider radiusArrows = new Slider("Радиус Стрелок", () -> true).set(0, 10, 1).defaultValue(5).register(this);

    SelectElements filter = new SelectElements("Фильтр на", () -> true).set("Игроков", "Мобов", "Животных", "Друзей", "Голых", "Инвизок", "Предметы").defaultValue("Игроков", "Инвизок").register(this);

    SelectElements type = new SelectElements("Отображать", () -> true).set("Никнейм", "Метры").defaultValue("Никнейм", "Метры").register(this);
    ModeElement color = new ModeElement("Цвет", () -> true).set("Клиент", "Свой").defaultValue("Клиент").register(this);
    ColorPicker customColor = new ColorPicker("Выбор цвета", () -> color.isSelected("Свой")).set(-1).register(this);
    CheckBox itemStack = new CheckBox("Отображать стак-предметы", () -> filter.isSelected("Предметы")).defaultValue(false).register(this);
    CheckBox jumpArrows = new CheckBox("Анимация прыганья", () -> true).defaultValue(false).register(this);

    private final List<Target> renderableTargets = new ArrayList<>();

    private static final long FADE_IN_MS = 220L;
    private static final long FADE_OUT_MS = 260L;

    private final java.util.Map<String, FadingTarget> fadingTargets = new java.util.LinkedHashMap<>();
    private long lastFrameTime;

    float animatedYaw;
    float animatedPitch;
    float animationStep;
    float textAnimation;
    float lastYaw;
    float lastPitch;
    float yaw;
    float arrowBounce;

    @Subscribe
    public void onRender2D(RenderEvent.Draw2D draw2D) {
        if (mc.player == null || mc.world == null) {
            return;
        }

        collectTargets();
        updateFadingTargets();

        if (fadingTargets.isEmpty()) {
            return;
        }

        float smoothingFactor = 8;

        if (com.angelvisuals.client.api.compat.InputCompat.movementSideways(mc.player.input) == 0) {
            animatedYaw = MathUtil.fast(animatedYaw, com.angelvisuals.client.api.compat.InputCompat.movementSideways(mc.player.input) * 10, smoothingFactor);
        } else {
            animatedYaw = 0;
        }

        animatedYaw = MathUtil.fast(animatedYaw, (com.angelvisuals.client.api.compat.InputCompat.movementSideways(mc.player.input)) * 10, smoothingFactor);
        animatedPitch = MathUtil.fast(animatedPitch, (com.angelvisuals.client.api.compat.InputCompat.movementForward(mc.player.input)) * 10, smoothingFactor);

        if (jumpArrows.getEnabled()) {
            arrowBounce = (float) (Math.sin(System.currentTimeMillis() % 1000 / 1000.0 * Math.PI * 2) * 5);
        } else {
            arrowBounce = 0;
        }

        yaw = MathUtil.fast(yaw, mc.player.getYaw(), smoothingFactor);
        textAnimation = MathUtil.fast(textAnimation, 1.0f, smoothingFactor);

        float size = 50 + radiusArrows.getValue();
        if (mc.currentScreen instanceof InventoryScreen) {
            size += 80 + radiusArrows.getValue();
        }
        if (MovingUtil.isMoving()) {
            size += 10;
        }
        animationStep = MathUtil.fast(animationStep, size, smoothingFactor);

        if (mc.options.getPerspective() == Perspective.FIRST_PERSON || showInThirdPerson.getEnabled()) {
            boolean renderedAny = false;
            for (FadingTarget fading : fadingTargets.values()) {
                renderArrowAndText(draw2D, fading.target, easeOutQuart(fading.progress));
                renderedAny = true;
            }
            if (renderedAny) {
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            }
        }
    }

    private void collectTargets() {
        renderableTargets.clear();
        if (mc.world == null || mc.player == null) {
            return;
        }

        double radiusValue = radius.getValue();

        for (Entity entity : mc.world.getEntities()) {
            if (entity == mc.player) {
                continue;
            }

            String gameName = null;
            boolean isFriend = false;

            if (entity instanceof AbstractClientPlayerEntity player) {
                gameName = player.getGameProfile().name();
                isFriend = handlerClient().getFriendManager().isFriend(gameName);
            }

            double distanceToPlayer = entity.distanceTo(mc.player);
            if (distanceToPlayer > radiusValue) {
                continue;
            }

            if (!shouldRenderEntity(entity)) {
                continue;
            }

            renderableTargets.add(Target.forEntity(entity, gameName, isFriend));
        }
    }

    private void updateFadingTargets() {
        long now = System.currentTimeMillis();
        float delta = lastFrameTime == 0L ? 0f : Math.min(200L, now - lastFrameTime);
        lastFrameTime = now;

        Set<String> present = new HashSet<>();
        for (Target target : renderableTargets) {
            String key = target.key();
            present.add(key);

            FadingTarget fading = fadingTargets.computeIfAbsent(key, ignored -> new FadingTarget());
            fading.target = target;
            fading.progress = Math.min(1f, fading.progress + delta / FADE_IN_MS);
        }

        fadingTargets.entrySet().removeIf(entry -> {
            if (present.contains(entry.getKey())) return false;

            FadingTarget fading = entry.getValue();
            fading.progress -= delta / FADE_OUT_MS;
            return fading.progress <= 0f || fading.target == null;
        });
    }

    private static float easeOutQuart(float x) {
        float inverted = 1f - MathHelper.clamp(x, 0f, 1f);
        return 1f - inverted * inverted * inverted * inverted;
    }

    private static final class FadingTarget {
        private Target target;
        private float progress;
    }

    private void renderArrowAndText(RenderEvent.Draw2D draw2D, Target target, float alpha) {
        if (mc.getEntityRenderDispatcher().camera == null || alpha <= 0.01f) {
            return;
        }

        double tickDelta = mc.getRenderTickCounter().getTickProgress(false);
        Vec3d cameraPos = mc.getEntityRenderDispatcher().camera.getCameraPos();
        Vec3d relativePos = target.toRelativePosition(tickDelta, cameraPos);

        double x = relativePos.x;
        double z = relativePos.z;

        double cos = MathHelper.cos((float) (yaw * (Math.PI * 2 / 360)));
        double sin = MathHelper.sin((float) (yaw * (Math.PI * 2 / 360)));
        double rotY = -(z * cos - x * sin);
        double rotX = -(x * cos + z * sin);

        float angle = (float) (Math.atan2(rotY, rotX) * 180 / Math.PI);
        double x2 = animationStep * MathHelper.cos((float) Math.toRadians(angle)) + mc.getWindow().getScaledWidth() / 2f;
        double y2 = animationStep * MathHelper.sin((float) Math.toRadians(angle)) + mc.getWindow().getScaledHeight() / 2f;

        x2 += animatedYaw;
        y2 += animatedPitch + arrowBounce;

        if (x2 > 0 && y2 > 0 && x2 < mc.getWindow().getScaledWidth() && y2 < mc.getWindow().getScaledHeight()) {
            draw2D.getContext().getMatrices().pushMatrix();
            draw2D.getContext().getMatrices().translate((float) x2, (float) y2);
            draw2D.getContext().getMatrices().rotate((float) Math.toRadians(angle));

            double distance = target.distanceToPlayer(mc.player);

            int baseArrowColor = ColorUtils.resolveModeColor(color, customColor, Interface.INSTANCE.getMainColor(4));
            int arrowColor = target.isFriend()
                    ? Color.GREEN.getRGB()
                    : baseArrowColor;

            float scale = 0.55f + 0.45f * alpha;

            renderBloom(draw2D, 24f * scale * 2.4f, ColorUtils.setAlpha(arrowColor, (int) (70 * alpha)));
            renderArrowTexture(draw2D, 42f * scale, ColorUtils.setAlpha(arrowColor, (int) (24 * alpha)));
            renderArrowTexture(draw2D, 34f * scale, ColorUtils.setAlpha(arrowColor, (int) (45 * alpha)));
            renderArrowTexture(draw2D, 28f * scale, ColorUtils.setAlpha(arrowColor, (int) (70 * alpha)));
            renderArrowTexture(draw2D, 24f * scale, ColorUtils.setAlpha(arrowColor, (int) (255 * alpha)));
            if (type.isSelected("Никнейм") || type.isSelected("Метры")) {
                int nameColor = target.isFriend() ? Color.GREEN.getRGB() : Color.WHITE.getRGB();
                renderTargetText(draw2D, target, angle, nameColor, distance);
            }
            draw2D.getContext().getMatrices().popMatrix();
        }

        lastYaw = mc.player.getYaw();
        lastPitch = mc.player.getPitch();
    }

    private void renderBloom(RenderEvent.Draw2D draw2D, float size, int color) {
        if ((color >>> 24) <= 0) return;

        Builder.TEXTURE_BUILDER
                .size(new SizeState(size, size))
                .texture(0, 0, 1, 1, ClientTexture.of("particle/bloom.png"))
                .color(new QuadColorState(color))
                .build()
                .render(com.angelvisuals.client.api.compat.GuiMatrixCompat.toMatrix4(draw2D.getContext()), -size / 2f, -size / 2f);
    }

    private void renderArrowTexture(RenderEvent.Draw2D draw2D, float size, int color) {
        Builder.TEXTURE_BUILDER
                .size(new SizeState(size, size))
                .texture(0, 0, 1, 1, ClientTexture.of("images/world/arrows.png"))
                .color(new QuadColorState(color))
                .build()
                .render(com.angelvisuals.client.api.compat.GuiMatrixCompat.toMatrix4(draw2D.getContext()), -size / 2f, -size / 2f);
    }

    private void renderTargetText(RenderEvent.Draw2D draw2D, Target target, float angle, int nameColor, double distance) {
        String nameText = "";

        if (type.isSelected("Никнейм")) {
            nameText = getDisplayName(target);
        }

        if (type.isSelected("Метры")) {
            if (!nameText.isEmpty()) {
                nameText += " ";
            }
            if (!Double.isNaN(distance) && !Double.isInfinite(distance)) {
                nameText += String.format("%.0fm", distance);
            } else {
                nameText += "?m";
            }
        }

        if (!nameText.isEmpty()) {
            var matrices = draw2D.getContext().getMatrices();
            matrices.pushMatrix();
            matrices.rotate((float) Math.toRadians(-angle));
            matrices.translate(-Builder.INTER.get().getWidth(nameText, 8) / 2.0f, -21f * textAnimation);
            Builder.TEXT_BUILDER
                    .text(nameText)
                    .size(8)
                    .font(Builder.INTER.get())
                    .color(nameColor)
                    .build()
                    .render(com.angelvisuals.client.api.compat.GuiMatrixCompat.toMatrix4(draw2D.getContext()), 0, 0);
            matrices.popMatrix();
        }
    }

    private boolean shouldRenderEntity(Entity entity) {
        if (entity instanceof AbstractClientPlayerEntity) return shouldRenderPlayer((AbstractClientPlayerEntity) entity);
        if (entity instanceof MobEntity) return filter.isSelected("Мобов");
        if (entity instanceof AnimalEntity) return filter.isSelected("Животных");
        return entity instanceof ItemEntity && filter.isSelected("Предметы");
    }

    private boolean shouldRenderPlayer(AbstractClientPlayerEntity player) {
        if (filter.get("Друзей").getEnabled() && handlerClient().getFriendManager().isFriend(player.getGameProfile().name())) {
            return true;
        }

        if (!filter.get("Игроков").getEnabled()) return false;

        boolean hasArmor = false;
        for (ItemStack armorPiece : com.angelvisuals.client.api.compat.InventoryCompat.armorItems(player)) {
            if (!armorPiece.isEmpty()) {
                hasArmor = true;
                break;
            }
        }

        if (!hasArmor && !filter.get("Голых").getEnabled()) return false;

        if (player.isInvisible()) {
            if (!filter.get("Инвизок").getEnabled()) return false;
            return hasArmor || filter.get("Голых").getEnabled();
        }

        return true;
    }

    private String getDisplayName(Target target) {
        Entity entity = target.getEntity();
        if (entity instanceof AbstractClientPlayerEntity playerEntity) {
            return playerEntity.getName().getString();
        }

        if (entity instanceof ItemEntity && filter.isSelected("Предметы")) {
            ItemStack stack = ((ItemEntity) entity).getStack();
            int count = stack.getCount();
            String displayName = stack.getName().getString();
            if (itemStack.getEnabled() && count > 1) {
                displayName += " (" + count + ")";
            }
            return displayName;
        }

        if (entity != null) {
            return entity.getType().getName().getString();
        }

        if (target.getGameName() != null && !target.getGameName().isBlank()) {
            return target.getGameName();
        }
        return "unknown";
    }

    @Getter
    public static final class Target {
        private final Entity entity;
        private final boolean friend;
        private final String gameName;

        private Target(Entity entity, boolean friend, String gameName) {
            this.entity = entity;
            this.friend = friend;
            this.gameName = gameName;
        }

        public static Target forEntity(Entity entity, String gameName, boolean friend) {
            return new Target(entity, friend, gameName);
        }

        public double distanceToPlayer(PlayerEntity player) {
            if (player == null) {
                return Double.NaN;
            }
            if (entity != null) {
                return entity.distanceTo(player);
            }
            return Double.NaN;
        }

        public String key() {
            if (entity != null) return "e:" + entity.getUuidAsString();
            if (gameName != null && !gameName.isBlank()) return "g:" + gameName;
            return "unknown";
        }

        public Vec3d toRelativePosition(double tickDelta, Vec3d cameraPos) {
            if (entity != null) {
                double x = entity.lastRenderX + (entity.getX() - entity.lastRenderX) * tickDelta - cameraPos.x;
                double y = entity.lastRenderY + (entity.getY() - entity.lastRenderY) * tickDelta - cameraPos.y;
                double z = entity.lastRenderZ + (entity.getZ() - entity.lastRenderZ) * tickDelta - cameraPos.z;
                return new Vec3d(x, y, z);
            }
            return Vec3d.ZERO;
        }
    }
}
