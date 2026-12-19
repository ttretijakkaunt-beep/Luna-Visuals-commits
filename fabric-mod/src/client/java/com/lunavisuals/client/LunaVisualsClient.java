package com.lunavisuals.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.core.particles.ParticleTypes;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * Client-only Luna HUD prototype. Every module reads normal client-visible data;
 * it does not automate input, change packets, or reveal entities through walls.
 */
public final class LunaVisualsClient implements ClientModInitializer {
    private static final String MOD_ID = "luna_visuals";
    private static final Identifier HUD_ID = Identifier.fromNamespaceAndPath(MOD_ID, "pvp_hud");
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(MOD_ID, "visuals")
    );

    private static final KeyMapping TOGGLE_ALL = registerKey("key.luna_visuals.toggle_hud", GLFW.GLFW_KEY_F5);
    private static final KeyMapping TOGGLE_TARGET = registerKey("key.luna_visuals.toggle_target", GLFW.GLFW_KEY_F6);
    private static final KeyMapping TOGGLE_KEYS = registerKey("key.luna_visuals.toggle_keystrokes", GLFW.GLFW_KEY_F7);
    private static final KeyMapping TOGGLE_STATS = registerKey("key.luna_visuals.toggle_stats", GLFW.GLFW_KEY_F8);
    private static final KeyMapping TOGGLE_WORLD = registerKey("key.luna_visuals.toggle_world", GLFW.GLFW_KEY_F9);
    private static final KeyMapping TOGGLE_EFFECTS = registerKey("key.luna_visuals.toggle_effects", GLFW.GLFW_KEY_F10);
    private static final KeyMapping TOGGLE_GEAR = registerKey("key.luna_visuals.toggle_gear", GLFW.GLFW_KEY_F11);
    private static final KeyMapping TOGGLE_ITEMS = registerKey("key.luna_visuals.toggle_items", GLFW.GLFW_KEY_F12);
    private static final KeyMapping OPEN_CLICK_GUI = registerKey("key.luna_visuals.click_gui", GLFW.GLFW_KEY_RIGHT_SHIFT);

    private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("luna-visuals.properties");

    private static boolean hudEnabled = true;
    private static boolean targetEnabled = true;
    private static boolean keystrokesEnabled = true;
    private static boolean statsEnabled = true;
    private static boolean worldEnabled = true;
    private static boolean effectsEnabled = true;
    private static boolean gearEnabled = true;
    private static boolean itemsEnabled = true;
    private static boolean particlesEnabled;
    private static boolean jumpCirclesEnabled;
    private static boolean trailsEnabled;
    private static boolean chinaHatEnabled;
    private static boolean nimbEnabled;
    private static boolean jumpParticlesEnabled;
    private static boolean targetingEnabled;
    private static boolean hitColorEnabled;
    private static boolean viewModelEnabled;
    private static boolean ambienceEnabled;
    private static boolean babyModeEnabled;
    private static boolean swingAnimationsEnabled;
    private static boolean cosmeticsEnabled;
    private static boolean menuSettingsEnabled;
    private static int paletteIndex;
    private static final int[] PALETTE = {0xFF9C7BFF, 0xFF5DD6C0, 0xFFFF718E, 0xFFFFC36B};
    private static final String[] PALETTE_NAMES = {"VIOLET", "MINT", "ROSE", "AMBER"};
    private static final Map<String, int[]> LAYOUT_OFFSETS = new HashMap<>();
    private static final Map<String, int[]> LAYOUT_SIZES = new HashMap<>();
    private static final String[] LAYOUT_IDS = {"stats", "target", "world", "gear", "effects", "keys", "items", "status"};
    private static boolean wasLeftDown;
    private static boolean wasRightDown;
    private static boolean wasOnGround = true;
    private static long visualTick;
    private static java.util.UUID observedTargetId;
    private static float observedTargetHealth = -1.0F;
    private static float lastDamageAmount;
    private static long lastDamageTime;
    private static long lastHitColorTime;

    private static KeyMapping registerKey(String translationKey, int key) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(
                translationKey, InputConstants.Type.KEYSYM, key, CATEGORY
        ));
    }

    @Override
    public void onInitializeClient() {
        loadSettings();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean changed = false;
            while (TOGGLE_ALL.consumeClick()) { hudEnabled = !hudEnabled; changed = true; }
            while (TOGGLE_TARGET.consumeClick()) { targetEnabled = !targetEnabled; changed = true; }
            while (TOGGLE_KEYS.consumeClick()) { keystrokesEnabled = !keystrokesEnabled; changed = true; }
            while (TOGGLE_STATS.consumeClick()) { statsEnabled = !statsEnabled; changed = true; }
            while (TOGGLE_WORLD.consumeClick()) { worldEnabled = !worldEnabled; changed = true; }
            while (TOGGLE_EFFECTS.consumeClick()) { effectsEnabled = !effectsEnabled; changed = true; }
            while (TOGGLE_GEAR.consumeClick()) { gearEnabled = !gearEnabled; changed = true; }
            while (TOGGLE_ITEMS.consumeClick()) { itemsEnabled = !itemsEnabled; changed = true; }
            while (OPEN_CLICK_GUI.consumeClick()) client.setScreen(new LunaClickGuiScreen());
            if (changed) saveSettings();
            updateClickCounters(client);
            updateVisualEffects(client);
        });

        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                HUD_ID,
                LunaVisualsClient::renderHud
        );
    }

    static int accentColor() { return PALETTE[Math.floorMod(paletteIndex, PALETTE.length)]; }
    static String paletteName() { return PALETTE_NAMES[Math.floorMod(paletteIndex, PALETTE_NAMES.length)]; }
    static int layoutX(String id) { return LAYOUT_OFFSETS.getOrDefault(id, new int[]{0, 0})[0]; }
    static int layoutY(String id) { return LAYOUT_OFFSETS.getOrDefault(id, new int[]{0, 0})[1]; }
    static int layoutWidth(String id, int fallback) { return Math.max(48, fallback + LAYOUT_SIZES.getOrDefault(id, new int[]{0, 0})[0]); }
    static int layoutHeight(String id, int fallback) { return Math.max(18, fallback + LAYOUT_SIZES.getOrDefault(id, new int[]{0, 0})[1]); }
    static void moveLayout(String id, int dx, int dy) {
        int[] offset = LAYOUT_OFFSETS.computeIfAbsent(id, ignored -> new int[]{0, 0});
        offset[0] += dx; offset[1] += dy;
    }
    static void resizeLayout(String id, int dw, int dh) {
        int[] size = LAYOUT_SIZES.computeIfAbsent(id, ignored -> new int[]{0, 0});
        size[0] = Math.max(-120, Math.min(260, size[0] + dw));
        size[1] = Math.max(-80, Math.min(220, size[1] + dh));
    }
    static void saveLayoutSettings() { saveSettings(); }

    static boolean moduleEnabled(String id) {
        if (id.equals("theme")) return true;
        return switch (id) {
            case "hud" -> hudEnabled; case "stats" -> statsEnabled; case "target" -> targetEnabled;
            case "keystrokes" -> keystrokesEnabled; case "world" -> worldEnabled; case "effects" -> effectsEnabled;
            case "gear" -> gearEnabled; case "items" -> itemsEnabled; case "particles" -> particlesEnabled;
            case "jumpcircles" -> jumpCirclesEnabled; case "trails" -> trailsEnabled; case "chinahat" -> chinaHatEnabled;
            case "nimb" -> nimbEnabled; case "jumpparticles" -> jumpParticlesEnabled; case "targeting" -> targetingEnabled;
            case "hitcolor" -> hitColorEnabled; case "viewmodel" -> viewModelEnabled; case "ambience" -> ambienceEnabled;
            case "baby" -> babyModeEnabled; case "swing" -> swingAnimationsEnabled; case "cosmetics" -> cosmeticsEnabled; case "menu" -> menuSettingsEnabled;
            default -> false;
        };
    }

    static void toggleModule(String id) {
        switch (id) {
            case "hud" -> hudEnabled = !hudEnabled; case "stats" -> statsEnabled = !statsEnabled;
            case "target" -> targetEnabled = !targetEnabled; case "keystrokes" -> keystrokesEnabled = !keystrokesEnabled;
            case "world" -> worldEnabled = !worldEnabled; case "effects" -> effectsEnabled = !effectsEnabled;
            case "gear" -> gearEnabled = !gearEnabled; case "items" -> itemsEnabled = !itemsEnabled;
            case "particles" -> particlesEnabled = !particlesEnabled; case "jumpcircles" -> jumpCirclesEnabled = !jumpCirclesEnabled;
            case "trails" -> trailsEnabled = !trailsEnabled; case "chinahat" -> chinaHatEnabled = !chinaHatEnabled;
            case "nimb" -> nimbEnabled = !nimbEnabled; case "jumpparticles" -> jumpParticlesEnabled = !jumpParticlesEnabled;
            case "targeting" -> targetingEnabled = !targetingEnabled; case "hitcolor" -> hitColorEnabled = !hitColorEnabled;
            case "viewmodel" -> viewModelEnabled = !viewModelEnabled; case "ambience" -> ambienceEnabled = !ambienceEnabled;
            case "baby" -> babyModeEnabled = !babyModeEnabled; case "swing" -> swingAnimationsEnabled = !swingAnimationsEnabled;
            case "cosmetics" -> cosmeticsEnabled = !cosmeticsEnabled;
            case "menu" -> menuSettingsEnabled = !menuSettingsEnabled;
            case "theme" -> paletteIndex = (paletteIndex + 1) % PALETTE.length;
        }
        saveSettings();
    }

    private static void updateVisualEffects(Minecraft client) {
        if (client.player == null || client.level == null) {
            wasOnGround = true;
            observedTargetId = null;
            observedTargetHealth = -1.0F;
            return;
        }
        visualTick++;
        var player = client.player;
        boolean onGround = player.onGround();
        boolean takeoff = wasOnGround && !onGround && player.getDeltaMovement().y > 0.0;
        wasOnGround = onGround;

        if (takeoff && (jumpParticlesEnabled || jumpCirclesEnabled)) {
            int count = jumpCirclesEnabled ? 28 : 14;
            double radius = jumpCirclesEnabled ? 0.85 : 0.55;
            for (int i = 0; i < count; i++) {
                double angle = Math.PI * 2.0 * i / count;
                double px = player.getX() + Math.cos(angle) * radius;
                double pz = player.getZ() + Math.sin(angle) * radius;
                client.level.addParticle(ParticleTypes.END_ROD, px, player.getY() + 0.12, pz,
                        Math.cos(angle) * 0.015, 0.035, Math.sin(angle) * 0.015);
            }
        }

        if (trailsEnabled && visualTick % 2 == 0 && player.getDeltaMovement().horizontalDistanceSqr() > 0.0025) {
            client.level.addParticle(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.12, player.getZ(), 0, 0.018, 0);
        }

        if ((chinaHatEnabled || nimbEnabled) && visualTick % 3 == 0) {
            double radius = chinaHatEnabled ? 0.58 : 0.34;
            double height = chinaHatEnabled ? 2.05 : 2.35;
            int points = chinaHatEnabled && nimbEnabled ? 8 : 6;
            for (int i = 0; i < points; i++) {
                double angle = visualTick * 0.11 + Math.PI * 2.0 * i / points;
                client.level.addParticle(ParticleTypes.END_ROD,
                        player.getX() + Math.cos(angle) * radius,
                        player.getY() + height,
                        player.getZ() + Math.sin(angle) * radius,
                        0, 0.008, 0);
            }
        }

        if ((particlesEnabled || hitColorEnabled) && client.hitResult instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity target && target != player) {
            if (target.getUUID().equals(observedTargetId) && observedTargetHealth >= 0.0F
                    && target.getHealth() < observedTargetHealth) {
                double damage = observedTargetHealth - target.getHealth();
                lastDamageAmount = (float) damage;
                lastDamageTime = System.currentTimeMillis();
                lastHitColorTime = System.currentTimeMillis();
                if (particlesEnabled) {
                    for (int i = 0; i < Math.min(10, Math.max(2, (int) Math.ceil(damage))); i++) {
                        double ox = (Math.random() - 0.5) * 0.8;
                        double oz = (Math.random() - 0.5) * 0.8;
                        client.level.addParticle(ParticleTypes.HEART, target.getX() + ox,
                                target.getY() + target.getBbHeight() * 0.72, target.getZ() + oz,
                                ox * 0.035, 0.06 + Math.random() * 0.05, oz * 0.035);
                    }
                }
            }
            observedTargetId = target.getUUID();
            observedTargetHealth = target.getHealth();
        } else {
            observedTargetId = null;
            observedTargetHealth = -1.0F;
        }
    }

    private static void updateClickCounters(Minecraft client) {
        long window = client.getWindow().getWindow();
        boolean leftDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_1) == GLFW.GLFW_PRESS;
        boolean rightDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_2) == GLFW.GLFW_PRESS;
        long now = System.currentTimeMillis();
        if (leftDown && !wasLeftDown) LEFT_CLICKS.addLast(now);
        if (rightDown && !wasRightDown) RIGHT_CLICKS.addLast(now);
        wasLeftDown = leftDown;
        wasRightDown = rightDown;
        trimClicks(LEFT_CLICKS, now);
        trimClicks(RIGHT_CLICKS, now);
    }

    private static void trimClicks(Deque<Long> clicks, long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000) clicks.removeFirst();
    }

    private static void renderHud(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (!hudEnabled || client.player == null) return;

        if (ambienceEnabled) graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), 0x147457C9);
        if (hitColorEnabled && System.currentTimeMillis() - lastHitColorTime < 180)
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), 0x38FF344E);

        if (statsEnabled) renderPerformance(graphics, client);
        if (worldEnabled) renderWorldInfo(graphics, client);
        if (targetEnabled || targetingEnabled) renderTarget(graphics, client);
        if (effectsEnabled) renderEffects(graphics, client);
        if (gearEnabled) renderGear(graphics, client);
        if (itemsEnabled) renderHeldItems(graphics, client);
        if (particlesEnabled && System.currentTimeMillis() - lastDamageTime < 900) {
            String popup = String.format(Locale.ROOT, "-%.1f ♥", lastDamageAmount);
            graphics.drawString(client.font, popup, (graphics.guiWidth() - client.font.width(popup)) / 2,
                    graphics.guiHeight() / 2 + 24, 0xFFFF8DB1, true);
        }
        if (keystrokesEnabled) renderKeystrokes(graphics, client);
        renderPlayerStatus(graphics, client);
    }

    private static void renderWorldInfo(GuiGraphics graphics, Minecraft client) {
        int x = 10 + layoutX("world"), y = 77 + layoutY("world");
        int width = layoutWidth("world", 154), height = layoutHeight("world", 47);
        drawPanel(graphics, x, y, width, height);
        graphics.drawString(client.font, "WORLD / " + client.level.dimension().location().getPath(), x + 9, y + 6, 0xFFBCA8FF, false);
        graphics.drawString(client.font, String.format(Locale.ROOT, "XYZ  %.1f  %.1f  %.1f", client.player.getX(), client.player.getY(), client.player.getZ()), x + 9, y + 20, 0xFFFFFFFF, false);
        String direction = client.player.getDirection().getName().toUpperCase(Locale.ROOT);
        graphics.drawString(client.font, "FACING  " + direction, x + 9, y + 33, 0xFFD9DEEA, false);
    }

    private static void renderEffects(GuiGraphics graphics, Minecraft client) {
        var effects = client.player.getActiveEffects();
        if (effects.isEmpty()) return;
        int width = layoutWidth("effects", 145);
        int x = graphics.guiWidth() - width - 10 + layoutX("effects");
        int lineHeight = 13;
        int count = Math.min(effects.size(), 6);
        int y = 134 + layoutY("effects");
        int panelHeight = layoutHeight("effects", 20 + count * lineHeight);
        drawPanel(graphics, x, y, width, panelHeight);
        graphics.drawString(client.font, "ACTIVE EFFECTS", x + 9, y + 5, 0xFFBCA8FF, false);
        int index = 0;
        for (var effect : effects) {
            if (index >= 6) break;
            String effectName = effect.getEffect().value().getDisplayName().getString();
            String amplifier = effect.getAmplifier() > 0 ? " " + (effect.getAmplifier() + 1) : "";
            String duration = String.format(Locale.ROOT, "%d:%02d", effect.getDuration() / 1200, (effect.getDuration() / 20) % 60);
            graphics.drawString(client.font, trimToWidth(client, effectName + amplifier + "  " + duration, width - 18), x + 9, y + 18 + index * lineHeight, 0xFFFFFFFF, false);
            index++;
        }
    }

    private static void renderGear(GuiGraphics graphics, Minecraft client) {
        int width = layoutWidth("gear", 148);
        int height = layoutHeight("gear", 22 + 4 * 13);
        int x = graphics.guiWidth() - width - 10 + layoutX("gear");
        int y = 54 + layoutY("gear");
        int row = 13;
        drawPanel(graphics, x, y, width, height);
        graphics.drawString(client.font, "ARMOR / DURABILITY", x + 9, y + 5, 0xFFBCA8FF, false);
        String[] labels = {"HELMET", "CHEST", "LEGS", "BOOTS"};
        net.minecraft.world.entity.EquipmentSlot[] slots = {
                net.minecraft.world.entity.EquipmentSlot.HEAD,
                net.minecraft.world.entity.EquipmentSlot.CHEST,
                net.minecraft.world.entity.EquipmentSlot.LEGS,
                net.minecraft.world.entity.EquipmentSlot.FEET
        };
        for (int i = 0; i < labels.length; i++) {
            var stack = client.player.getItemBySlot(slots[i]);
            String value = stack.isEmpty() ? "—" : Math.max(0, stack.getMaxDamage() - stack.getDamageValue()) + "/" + stack.getMaxDamage();
            graphics.drawString(client.font, labels[i] + "  " + value, x + 9, y + 18 + i * row, stack.isEmpty() ? 0xFF858A9B : 0xFFFFFFFF, false);
        }
    }

    private static void renderHeldItems(GuiGraphics graphics, Minecraft client) {
        int width = layoutWidth("items", 210);
        int height = layoutHeight("items", 26);
        int x = (graphics.guiWidth() - width) / 2 + layoutX("items");
        int y = graphics.guiHeight() - height - 10 + layoutY("items");
        drawPanel(graphics, x, y, width, height);
        String main = client.player.getMainHandItem().isEmpty() ? "Empty" : trimToWidth(client, client.player.getMainHandItem().getHoverName().getString(), 70);
        String off = client.player.getOffhandItem().isEmpty() ? "Empty" : trimToWidth(client, client.player.getOffhandItem().getHoverName().getString(), 70);
        graphics.drawString(client.font, "MAIN  " + main, x + 8, y + 5, 0xFFFFFFFF, false);
        graphics.drawString(client.font, "OFF  " + off, x + 8, y + 16, 0xFFD9DEEA, false);
    }

    private static void renderPerformance(GuiGraphics graphics, Minecraft client) {
        int width = 142;
        width = layoutWidth("stats", width);
        int height = layoutHeight("stats", 24);
        int x = (graphics.guiWidth() - width) / 2 + layoutX("stats");
        int y = 9 + layoutY("stats");
        drawPanel(graphics, x, y, width, height);
        graphics.drawString(client.font, "FPS  " + client.getFps(), x + 10, y + height / 2 - 4, 0xFFFFFFFF, false);

        String ping = "SINGLEPLAYER";
        if (client.getConnection() != null && client.player != null) {
            PlayerInfo info = client.getConnection().getPlayerInfo(client.player.getUUID());
            if (info != null) ping = "PING  " + info.getLatency() + " ms";
        }
        int pingX = x + width - 10 - client.font.width(ping);
        graphics.drawString(client.font, ping, pingX, y + height / 2 - 4, accentColor(), false);
    }

    private static void renderTarget(GuiGraphics graphics, Minecraft client) {
        if (!(client.hitResult instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof LivingEntity target)
                || target == client.player
                || !target.isAlive()) return;

        int width = layoutWidth("target", 172);
        int height = layoutHeight("target", 61);
        int x = 10 + layoutX("target");
        int y = 10 + layoutY("target");
        drawPanel(graphics, x, y, width, height);

        String name = trimToWidth(client, target.getDisplayName().getString(), width - 18);
        graphics.drawString(client.font, "TARGET / VISIBLE", x + 9, y + 6, 0xFFBCA8FF, false);
        graphics.drawString(client.font, name, x + 9, y + 19, 0xFFFFFFFF, false);

        double distance = client.player.distanceTo(target);
        String info = String.format(Locale.ROOT, "%.1fm   ARMOR %d", distance, target.getArmorValue());
        graphics.drawString(client.font, info, x + 9, y + 32, 0xFFD9DEEA, false);

        float maxHealth = Math.max(1.0F, target.getMaxHealth());
        float healthRatio = Math.max(0.0F, Math.min(1.0F, target.getHealth() / maxHealth));
        int barLeft = x + 9;
        int barTop = y + height - 13;
        int barWidth = width - 18;
        graphics.fill(barLeft, barTop, barLeft + barWidth, barTop + 4, 0xFF303648);
        graphics.fill(barLeft, barTop, barLeft + Math.round(barWidth * healthRatio), barTop + 4, 0xFFFF607B);
    }

    private static void renderKeystrokes(GuiGraphics graphics, Minecraft client) {
        int cell = Math.max(14, 20 + (layoutWidth("keys", 87) - 87 + layoutHeight("keys", 66) - 66) / 8);
        int x = 11 + layoutX("keys");
        int y = graphics.guiHeight() - 78 + layoutY("keys");
        int gap = 3;
        drawKey(graphics, client, "W", client.options.keyUp.isDown(), x + cell + gap, y, cell, cell);
        drawKey(graphics, client, "A", client.options.keyLeft.isDown(), x, y + cell + gap, cell, cell);
        drawKey(graphics, client, "S", client.options.keyDown.isDown(), x + cell + gap, y + cell + gap, cell, cell);
        drawKey(graphics, client, "D", client.options.keyRight.isDown(), x + (cell + gap) * 2, y + cell + gap, cell, cell);

        int mouseY = y + (cell + gap) * 2;
        drawKey(graphics, client, "LMB " + LEFT_CLICKS.size(), wasLeftDown, x, mouseY, 42, cell);
        drawKey(graphics, client, "RMB " + RIGHT_CLICKS.size(), wasRightDown, x + 45, mouseY, 42, cell);
    }

    private static void drawKey(GuiGraphics graphics, Minecraft client, String label,
                                boolean pressed, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, pressed ? 0xE66F58C8 : 0xD9161B2A);
        graphics.renderOutline(x, y, width, height, pressed ? 0xFFBDA7FF : 0x665D6785);
        int textWidth = client.font.width(label);
        graphics.drawString(client.font, label, x + (width - textWidth) / 2, y + 6,
                pressed ? 0xFFFFFFFF : 0xFFD9DEEA, false);
    }

    private static void renderPlayerStatus(GuiGraphics graphics, Minecraft client) {
        int width = layoutWidth("status", 114);
        int height = layoutHeight("status", 37);
        int x = graphics.guiWidth() - width - 11 + layoutX("status");
        int y = graphics.guiHeight() - height - 11 + layoutY("status");
        drawPanel(graphics, x, y, width, height);
        graphics.drawString(client.font, "HP  " + Math.round(client.player.getHealth()), x + 9, y + 7, 0xFFFF8092, false);
        graphics.drawString(client.font, "ARMOR  " + client.player.getArmorValue(), x + 9, y + 21, 0xFFBCA8FF, false);
    }

    private static void drawPanel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0xD9161B2A);
        graphics.fill(x, y, x + 2, y + height, accentColor());
        graphics.fill(x + 2, y, x + width, y + 1, (accentColor() & 0x00FFFFFF) | 0x66000000);
    }

    private static String trimToWidth(Minecraft client, String text, int maxWidth) {
        if (client.font.width(text) <= maxWidth) return text;
        String ellipsis = "…";
        String result = text;
        while (!result.isEmpty() && client.font.width(result + ellipsis) > maxWidth) {
            result = result.substring(0, result.length() - 1);
        }
        return result + ellipsis;
    }

    private static int readInt(Properties properties, String key, int fallback) {
        try { return Integer.parseInt(properties.getProperty(key, Integer.toString(fallback))); }
        catch (NumberFormatException ignored) { return fallback; }
    }

    private static void loadSettings() {
        Properties properties = new Properties();
        if (Files.exists(CONFIG)) {
            try (InputStream in = Files.newInputStream(CONFIG)) {
                properties.load(in);
                hudEnabled = Boolean.parseBoolean(properties.getProperty("hud", "true"));
                targetEnabled = Boolean.parseBoolean(properties.getProperty("target", "true"));
                keystrokesEnabled = Boolean.parseBoolean(properties.getProperty("keystrokes", "true"));
                statsEnabled = Boolean.parseBoolean(properties.getProperty("stats", "true"));
                worldEnabled = Boolean.parseBoolean(properties.getProperty("world", "true"));
                effectsEnabled = Boolean.parseBoolean(properties.getProperty("effects", "true"));
                gearEnabled = Boolean.parseBoolean(properties.getProperty("gear", "true"));
                itemsEnabled = Boolean.parseBoolean(properties.getProperty("items", "true"));
                particlesEnabled = Boolean.parseBoolean(properties.getProperty("particles", "false"));
                jumpCirclesEnabled = Boolean.parseBoolean(properties.getProperty("jumpcircles", "false"));
                trailsEnabled = Boolean.parseBoolean(properties.getProperty("trails", "false"));
                chinaHatEnabled = Boolean.parseBoolean(properties.getProperty("chinahat", "false"));
                nimbEnabled = Boolean.parseBoolean(properties.getProperty("nimb", "false"));
                jumpParticlesEnabled = Boolean.parseBoolean(properties.getProperty("jumpparticles", "false"));
                targetingEnabled = Boolean.parseBoolean(properties.getProperty("targeting", "false"));
                hitColorEnabled = Boolean.parseBoolean(properties.getProperty("hitcolor", "false"));
                viewModelEnabled = Boolean.parseBoolean(properties.getProperty("viewmodel", "false"));
                ambienceEnabled = Boolean.parseBoolean(properties.getProperty("ambience", "false"));
                babyModeEnabled = Boolean.parseBoolean(properties.getProperty("baby", "false"));
                swingAnimationsEnabled = Boolean.parseBoolean(properties.getProperty("swing", "false"));
                cosmeticsEnabled = Boolean.parseBoolean(properties.getProperty("cosmetics", "false"));
                menuSettingsEnabled = Boolean.parseBoolean(properties.getProperty("menu", "false"));
                try { paletteIndex = Math.floorMod(Integer.parseInt(properties.getProperty("palette", "0")), PALETTE.length); }
                catch (NumberFormatException ignored) { paletteIndex = 0; }
                for (String id : LAYOUT_IDS) {
                    int ox = readInt(properties, "layout." + id + ".x", 0);
                    int oy = readInt(properties, "layout." + id + ".y", 0);
                    int sw = readInt(properties, "layout." + id + ".w", 0);
                    int sh = readInt(properties, "layout." + id + ".h", 0);
                    LAYOUT_OFFSETS.put(id, new int[]{ox, oy});
                    LAYOUT_SIZES.put(id, new int[]{sw, sh});
                }
            } catch (IOException ignored) {
                // Keep safe defaults if the local settings file is damaged or unreadable.
            }
        }
    }

    private static void saveSettings() {
        Properties properties = new Properties();
        properties.setProperty("hud", Boolean.toString(hudEnabled));
        properties.setProperty("target", Boolean.toString(targetEnabled));
        properties.setProperty("keystrokes", Boolean.toString(keystrokesEnabled));
        properties.setProperty("stats", Boolean.toString(statsEnabled));
        properties.setProperty("world", Boolean.toString(worldEnabled));
        properties.setProperty("effects", Boolean.toString(effectsEnabled));
        properties.setProperty("gear", Boolean.toString(gearEnabled));
        properties.setProperty("items", Boolean.toString(itemsEnabled));
        properties.setProperty("particles", Boolean.toString(particlesEnabled));
        properties.setProperty("jumpcircles", Boolean.toString(jumpCirclesEnabled));
        properties.setProperty("trails", Boolean.toString(trailsEnabled));
        properties.setProperty("chinahat", Boolean.toString(chinaHatEnabled));
        properties.setProperty("nimb", Boolean.toString(nimbEnabled));
        properties.setProperty("jumpparticles", Boolean.toString(jumpParticlesEnabled));
        properties.setProperty("targeting", Boolean.toString(targetingEnabled));
        properties.setProperty("hitcolor", Boolean.toString(hitColorEnabled));
        properties.setProperty("viewmodel", Boolean.toString(viewModelEnabled));
        properties.setProperty("ambience", Boolean.toString(ambienceEnabled));
        properties.setProperty("baby", Boolean.toString(babyModeEnabled));
        properties.setProperty("swing", Boolean.toString(swingAnimationsEnabled));
        properties.setProperty("cosmetics", Boolean.toString(cosmeticsEnabled));
        properties.setProperty("menu", Boolean.toString(menuSettingsEnabled));
        properties.setProperty("palette", Integer.toString(paletteIndex));
        for (String id : LAYOUT_IDS) {
            int[] offset = LAYOUT_OFFSETS.getOrDefault(id, new int[]{0, 0});
            int[] size = LAYOUT_SIZES.getOrDefault(id, new int[]{0, 0});
            properties.setProperty("layout." + id + ".x", Integer.toString(offset[0]));
            properties.setProperty("layout." + id + ".y", Integer.toString(offset[1]));
            properties.setProperty("layout." + id + ".w", Integer.toString(size[0]));
            properties.setProperty("layout." + id + ".h", Integer.toString(size[1]));
        }
        try {
            Files.createDirectories(CONFIG.getParent());
            try (OutputStream out = Files.newOutputStream(CONFIG)) {
                properties.store(out, "Luna Visuals client-side HUD settings");
            }
        } catch (IOException ignored) {
            // The HUD remains usable for this session if settings cannot be saved.
        }
    }
}
