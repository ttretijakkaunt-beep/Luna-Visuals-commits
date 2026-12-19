package com.lunavisuals.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Mouse-driven module browser for Luna's client-side visual modules. */
public final class LunaClickGuiScreen extends Screen {
    private static final List<String> CATEGORIES = List.of("HUD", "Visuals", "Effects", "Player", "Themes");
    private static String selectedCategory = "HUD";
    private static final int PANEL_W = 620;
    private static final int PANEL_H = 390;
    private static final int SIDEBAR_W = 142;
    private boolean layoutEditMode;
    private String draggingId;
    private boolean resizing;
    private double lastMouseX, lastMouseY;
    private record Box(String id, String label, int x, int y, int w, int h) {}

    public LunaClickGuiScreen() {
        super(Component.literal("Luna Visuals — Click GUI"));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int w = g.guiWidth(), h = g.guiHeight();
        g.fill(0, 0, w, h, 0x99070A12);
        if (layoutEditMode) {
            renderLayoutEditor(g, w, h);
            return;
        }
        int left = (w - PANEL_W) / 2, top = (h - PANEL_H) / 2;
        g.fill(left, top, left + PANEL_W, top + PANEL_H, 0xF20E1220);
        g.renderOutline(left, top, PANEL_W, PANEL_H, 0xFF765BE8);
        g.fill(left, top, left + SIDEBAR_W, top + PANEL_H, 0xFF111625);
        g.fill(left + SIDEBAR_W, top + 48, left + PANEL_W, top + 49, 0xFF282E40);
        g.fill(left, top, left + 3, top + PANEL_H, 0xFF9D78FF);

        g.drawString(font, "LUNA  VISUALS", left + 18, top + 15, 0xFFFFFFFF, false);
        g.drawString(font, "CLICK GUI  /  CLIENT MODULES", left + SIDEBAR_W + 20, top + 18, 0xFFB8A5FF, false);
        g.fill(left + PANEL_W - 112, top + 10, left + PANEL_W - 14, top + 36, 0xFF29233E);
        g.renderOutline(left + PANEL_W - 112, top + 10, 98, 26, 0xFF765BE8);
        g.drawString(font, "EDIT HUD", left + PANEL_W - 94, top + 19, 0xFFFFFFFF, false);
        g.drawString(font, "RIGHT CONTROL  ·  CLOSE WITH ESC", left + SIDEBAR_W + 20, top + PANEL_H - 22, 0xFF777F94, false);

        for (int i = 0; i < CATEGORIES.size(); i++) {
            int y = top + 63 + i * 37;
            boolean active = CATEGORIES.get(i).equals(selectedCategory);
            if (active) {
                g.fill(left + 10, y - 5, left + SIDEBAR_W - 10, y + 22, 0xFF27233E);
                g.fill(left + 10, y - 5, left + 12, y + 22, 0xFFB29AFF);
            }
            g.drawString(font, CATEGORIES.get(i), left + 22, y + 3, active ? 0xFFFFFFFF : 0xFF9AA2B5, false);
        }

        List<String> ids = modulesFor(selectedCategory);
        int contentX = left + SIDEBAR_W + 20;
        int contentW = PANEL_W - SIDEBAR_W - 38;
        int columns = 2;
        int gap = 10;
        int cardW = (contentW - gap) / columns;
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            int col = i % columns, row = i / columns;
            int x = contentX + col * (cardW + gap);
            int y = top + 64 + row * 66;
            boolean on = LunaVisualsClient.moduleEnabled(id);
            g.fill(x, y, x + cardW, y + 56, 0xFF171D2C);
            g.renderOutline(x, y, cardW, 56, on ? 0xFF5C4C86 : 0xFF30374A);
            g.drawString(font, id.equals("theme") ? "Theme · " + LunaVisualsClient.paletteName() : moduleName(id), x + 12, y + 10, 0xFFFFFFFF, false);
            g.drawString(font, moduleHint(id), x + 12, y + 29, 0xFF929BAF, false);
            int sx = x + cardW - 43, sy = y + 18;
            g.fill(sx, sy, sx + 30, sy + 16, on ? 0xFF9877F5 : 0xFF343A4A);
            g.fill(on ? sx + 16 : sx + 2, sy + 2, on ? sx + 28 : sx + 14, sy + 14, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x(), mouseY = event.y();
        int button = event.button();
        if (button != 0) return super.mouseClicked(event, doubleClick);
        if (layoutEditMode) {
            for (Box box : layoutBoxes()) {
                if (mouseX >= box.x && mouseX <= box.x + box.w && mouseY >= box.y && mouseY <= box.y + box.h) {
                    draggingId = box.id;
                    resizing = mouseX >= box.x + box.w - 14 && mouseY >= box.y + box.h - 14;
                    lastMouseX = mouseX; lastMouseY = mouseY;
                    return true;
                }
            }
            return true;
        }
        int left = (width - PANEL_W) / 2, top = (height - PANEL_H) / 2;
        if (mouseX >= left + PANEL_W - 112 && mouseX <= left + PANEL_W - 14 && mouseY >= top + 10 && mouseY <= top + 36) {
            layoutEditMode = true;
            return true;
        }
        for (int i = 0; i < CATEGORIES.size(); i++) {
            int y = top + 58 + i * 37;
            if (mouseX >= left + 8 && mouseX <= left + SIDEBAR_W - 8 && mouseY >= y && mouseY <= y + 30) {
                selectedCategory = CATEGORIES.get(i);
                return true;
            }
        }
        int contentX = left + SIDEBAR_W + 20;
        int contentW = PANEL_W - SIDEBAR_W - 38;
        int gap = 10;
        int cardW = (contentW - gap) / 2;
        List<String> ids = modulesFor(selectedCategory);
        for (int i = 0; i < ids.size(); i++) {
            int col = i % 2, row = i / 2;
            int x = contentX + col * (cardW + gap), y = top + 64 + row * 66;
            if (mouseX >= x && mouseX <= x + cardW && mouseY >= y && mouseY <= y + 56) {
                LunaVisualsClient.toggleModule(ids.get(i));
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void renderLayoutEditor(GuiGraphics g, int w, int h) {
        g.fill(0, 0, w, h, 0x72070A12);
        g.drawString(font, "HUD LAYOUT EDITOR", 18, 18, 0xFFFFFFFF, false);
        g.drawString(font, "Drag widgets to move · drag the lower-right handle to resize · Esc returns", 18, 34, 0xFFD3C9F6, false);
        for (Box box : layoutBoxes()) {
            g.fill(box.x, box.y, box.x + box.w, box.y + box.h, 0xB91A1F2E);
            g.renderOutline(box.x, box.y, box.w, box.h, 0xFF9C7BFF);
            g.drawString(font, box.label, box.x + 7, box.y + 7, 0xFFFFFFFF, false);
            g.fill(box.x + box.w - 11, box.y + box.h - 11, box.x + box.w, box.y + box.h, 0xFFFF8BAA);
        }
    }

    private List<Box> layoutBoxes() {
        int w = width, h = height;
        List<Box> boxes = new ArrayList<>();
        addBox(boxes, "stats", "FPS / PING", (w - LunaVisualsClient.layoutWidth("stats", 142)) / 2 + LunaVisualsClient.layoutX("stats"), 9 + LunaVisualsClient.layoutY("stats"), 142, 24);
        addBox(boxes, "target", "TARGET", 10 + LunaVisualsClient.layoutX("target"), 10 + LunaVisualsClient.layoutY("target"), 172, 61);
        addBox(boxes, "world", "XYZ / FACING", 10 + LunaVisualsClient.layoutX("world"), 77 + LunaVisualsClient.layoutY("world"), 154, 47);
        addBox(boxes, "gear", "ARMOR DURABILITY", w - LunaVisualsClient.layoutWidth("gear", 148) - 10 + LunaVisualsClient.layoutX("gear"), 54 + LunaVisualsClient.layoutY("gear"), 148, 74);
        addBox(boxes, "effects", "ACTIVE EFFECTS", w - LunaVisualsClient.layoutWidth("effects", 145) - 10 + LunaVisualsClient.layoutX("effects"), 134 + LunaVisualsClient.layoutY("effects"), 145, 72);
        addBox(boxes, "keys", "KEYS / CPS", 11 + LunaVisualsClient.layoutX("keys"), h - 78 + LunaVisualsClient.layoutY("keys"), 87, 66);
        addBox(boxes, "items", "HELD ITEMS", (w - LunaVisualsClient.layoutWidth("items", 210)) / 2 + LunaVisualsClient.layoutX("items"), h - LunaVisualsClient.layoutHeight("items", 26) - 10 + LunaVisualsClient.layoutY("items"), 210, 26);
        addBox(boxes, "status", "PLAYER STATUS", w - LunaVisualsClient.layoutWidth("status", 114) - 11 + LunaVisualsClient.layoutX("status"), h - LunaVisualsClient.layoutHeight("status", 37) - 11 + LunaVisualsClient.layoutY("status"), 114, 37);
        return boxes;
    }

    private void addBox(List<Box> boxes, String id, String label, int x, int y, int defaultW, int defaultH) {
        boxes.add(new Box(id, label, x, y, LunaVisualsClient.layoutWidth(id, defaultW), LunaVisualsClient.layoutHeight(id, defaultH)));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        double mouseX = event.x(), mouseY = event.y();
        if (layoutEditMode && draggingId != null && event.button() == 0) {
            int dx = (int) Math.round(mouseX - lastMouseX);
            int dy = (int) Math.round(mouseY - lastMouseY);
            if (resizing) LunaVisualsClient.resizeLayout(draggingId, dx, dy);
            else LunaVisualsClient.moveLayout(draggingId, dx, dy);
            lastMouseX = mouseX; lastMouseY = mouseY;
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (layoutEditMode && draggingId != null) LunaVisualsClient.saveLayoutSettings();
        draggingId = null;
        resizing = false;
        return super.mouseReleased(event);
    }

    private static List<String> modulesFor(String category) {
        return switch (category) {
            case "HUD" -> List.of("hud", "stats", "target", "keystrokes", "world", "effects", "gear", "items");
            case "Visuals" -> List.of("targeting", "hitcolor", "viewmodel", "ambience", "baby", "swing");
            case "Effects" -> List.of("particles", "jumpcircles", "trails", "chinahat", "nimb", "jumpparticles");
            case "Player" -> List.of("menu", "cosmetics");
            case "Themes" -> List.of("theme");
            default -> List.of();
        };
    }

    private static String moduleName(String id) {
        return switch (id) {
            case "hud" -> "HUD modules"; case "stats" -> "FPS / Ping"; case "target" -> "Target card";
            case "keystrokes" -> "Keystrokes + CPS"; case "world" -> "Coordinates"; case "effects" -> "Potion effects";
            case "gear" -> "Armor durability"; case "items" -> "Held items"; case "targeting" -> "Targeting style";
            case "hitcolor" -> "HitColor"; case "viewmodel" -> "ViewModel"; case "ambience" -> "Ambience";
            case "baby" -> "BabyMode"; case "swing" -> "SwingAnimations"; case "particles" -> "Damage particles";
            case "jumpcircles" -> "JumpCircles"; case "trails" -> "Trails"; case "chinahat" -> "ChinaHat";
            case "nimb" -> "Nimb / halo"; case "jumpparticles" -> "JumpParticles";
            case "menu" -> "MenuSettings"; case "cosmetics" -> "Cosmetics"; case "theme" -> "Themes";
            default -> id;
        };
    }

    private static String moduleHint(String id) {
        return switch (id) {
            case "stats", "world", "gear", "effects", "items", "keystrokes", "target", "hud" -> "On-screen client information";
            case "theme" -> "Click to cycle Luna palette";
            case "particles" -> "Damage hearts + floating damage value";
            case "jumpcircles", "jumpparticles" -> "Client particles on takeoff";
            case "trails" -> "Particle trail while moving";
            case "chinahat", "nimb" -> "Orbiting particle halo above you";
            case "targeting" -> "Visible crosshair target card; no wall reveal";
            case "hitcolor" -> "Brief red flash when target takes damage";
            case "ambience" -> "Subtle tinted screen overlay";
            case "viewmodel", "baby", "swing", "menu", "cosmetics" -> "Saved option · renderer integration pending";
            default -> "Client-side visual module";
        };
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (layoutEditMode && event.key() == GLFW.GLFW_KEY_ESCAPE) {
            layoutEditMode = false;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(null);
    }
}
