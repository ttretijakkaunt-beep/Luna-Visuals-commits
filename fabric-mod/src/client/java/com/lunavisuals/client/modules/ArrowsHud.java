package com.lunavisuals.client.modules;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.settings.BooleanSetting;
import com.lunavisuals.client.settings.NumberSetting;
import com.lunavisuals.client.util.Render2D;
import com.lunavisuals.client.util.Theme;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Screen-edge bearings for nearby entities that are currently visible to the player. */
public final class ArrowsHud extends Module {
    private final BooleanSetting playersOnly = add(new BooleanSetting("Players only", true));
    private final NumberSetting maxDistance = add(new NumberSetting("Range", 32, 8, 64, 4));

    public ArrowsHud() {
        super("Arrows", "Shows screen-edge bearings for visible nearby entities", Category.HUD);
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        List<Entity> targets = new ArrayList<>();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity == mc.player || !entity.isAlive() || entity.isRemoved() || entity.isInvisible()) continue;
            if (playersOnly.isOn() && !(entity instanceof Player)) continue;
            if (mc.player.distanceTo(entity) > maxDistance.get() || !mc.player.hasLineOfSight(entity)) continue;
            targets.add(entity);
        }
        targets.sort(Comparator.comparingDouble(mc.player::distanceTo));
        if (targets.size() > 6) targets = new ArrayList<>(targets.subList(0, 6));
        if (targets.isEmpty()) return;

        int cx = g.guiWidth() / 2;
        int cy = g.guiHeight() / 2;
        int radius = Math.min(g.guiWidth(), g.guiHeight()) / 3;
        float playerYaw = mc.player.getYRot();
        for (Entity entity : targets) {
            double dx = entity.getX() - mc.player.getX();
            double dz = entity.getZ() - mc.player.getZ();
            float targetYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float relative = wrap(targetYaw - playerYaw);
            double radians = Math.toRadians(relative);
            int x = cx + (int) Math.round(Math.sin(radians) * radius);
            int y = cy - (int) Math.round(Math.cos(radians) * radius);
            int accent = Theme.accent();
            Render2D.roundRect(g, x - 3, y - 3, 7, 7, 2, accent);
            String distance = String.format(java.util.Locale.ROOT, "%.0fm", mc.player.distanceTo(entity));
            Render2D.text(g, distance, x + 6, y - 3, Theme.TEXT, false);
        }
    }

    private static float wrap(float degrees) {
        while (degrees > 180f) degrees -= 360f;
        while (degrees < -180f) degrees += 360f;
        return degrees;
    }
}
