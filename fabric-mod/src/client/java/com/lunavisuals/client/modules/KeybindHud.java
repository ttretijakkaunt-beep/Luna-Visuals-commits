package com.lunavisuals.client.modules;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.core.ModuleManager;
import com.lunavisuals.client.settings.BooleanSetting;
import com.lunavisuals.client.settings.ModeSetting;
import com.lunavisuals.client.util.KeyNames;
import com.lunavisuals.client.util.Render2D;
import com.lunavisuals.client.util.Theme;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.Comparator;
import java.util.List;

/** Draggable list of user-bound toggles, inspired by LynxWave's keybind HUD. */
public final class KeybindHud extends Module {
    private static final int ROW_HEIGHT = 13;
    private final BooleanSetting activeOnly = add(new BooleanSetting("Active only", true));
    private final ModeSetting style = add(new ModeSetting("Style", "Glass", "Glass", "Compact"));

    public KeybindHud() {
        super("Keybinds", "Shows bound modules and their state; drag it in chat", Category.HUD);
    }

    private List<Module> boundModules() {
        return ModuleManager.all().stream()
                .filter(module -> module.isTogglable() && module.getBind() != Module.NO_BIND)
                .filter(module -> !activeOnly.isOn() || module.isEnabled())
                .sorted(Comparator.comparing(Module::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Override public boolean isHudDraggable() { return true; }

    @Override
    public int getHudWidth(Minecraft mc) {
        int width = Render2D.textWidth("KEYBINDS") + 18;
        for (Module module : boundModules()) {
            width = Math.max(width, Render2D.textWidth(module.getName()) + Render2D.textWidth(KeyNames.of(module.getBind())) + 22);
        }
        return boundModules().isEmpty() ? 0 : Math.max(112, width);
    }

    @Override public int getHudHeight(Minecraft mc) {
        int count = boundModules().size();
        return count == 0 ? 0 : (style.is("Compact") ? 0 : 18) + count * ROW_HEIGHT;
    }
    @Override public int getDefaultHudX(int screenWidth, Minecraft mc) { return 8; }
    @Override public int getDefaultHudY(int screenHeight, Minecraft mc) { return screenHeight / 2 + 45; }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        List<Module> modules = boundModules();
        if (modules.isEmpty()) return;
        int width = getHudWidth(mc);
        int height = getHudHeight(mc);
        int x = hudX(getDefaultHudX(g.guiWidth(), mc), g.guiWidth(), mc);
        int y = hudY(getDefaultHudY(g.guiHeight(), mc), g.guiHeight(), mc);
        boolean compact = style.is("Compact");

        if (!compact) {
            Render2D.roundRect(g, x, y, width, height, 4, 0xC90B1020);
            Render2D.outline(g, x, y, width, height, Theme.withAlpha(Theme.accent(), 0xA0));
            Render2D.text(g, "KEYBINDS", x + 7, y + 4, Theme.accent());
        }

        int rowY = y + (compact ? 0 : 17);
        for (Module module : modules) {
            String name = module.getName();
            String key = KeyNames.of(module.getBind());
            int rowBg = compact ? 0xA00B0714 : 0x500B0714;
            Render2D.roundRect(g, x, rowY, width, ROW_HEIGHT - 1, 2, rowBg);
            Render2D.text(g, name, x + 6, rowY + 2, Theme.TEXT);
            int keyWidth = Render2D.textWidth(key) + 8;
            int keyX = x + width - keyWidth - 4;
            Render2D.roundRect(g, keyX, rowY + 1, keyWidth, ROW_HEIGHT - 3, 2, Theme.withAlpha(Theme.accent(), 0x58));
            Render2D.text(g, key, keyX + 4, rowY + 2, Theme.TEXT, false);
            rowY += ROW_HEIGHT;
        }
    }
}
