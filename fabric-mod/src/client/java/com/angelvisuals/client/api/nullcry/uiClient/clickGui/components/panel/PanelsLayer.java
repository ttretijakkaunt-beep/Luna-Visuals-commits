package com.angelvisuals.client.api.nullcry.uiClient.clickGui.components.panel;

import com.angelvisuals.client.AngelVisuals;
import com.angelvisuals.client.api.nullcry.ClientApi;
import com.angelvisuals.client.api.nullcry.MouseClick;
import com.angelvisuals.client.api.nullcry.modules.ModuleCategory;
import com.angelvisuals.client.api.nullcry.render.ColorUtils;
import com.angelvisuals.client.api.nullcry.render.CursorsUtil;
import com.angelvisuals.client.api.nullcry.render.ScissorUtil;
import com.angelvisuals.client.api.nullcry.render.core.builders.Builder;
import com.angelvisuals.client.api.nullcry.render.core.builders.states.QuadColorState;
import com.angelvisuals.client.api.nullcry.render.core.builders.states.QuadRadiusState;
import com.angelvisuals.client.api.nullcry.render.core.builders.states.SizeState;
import com.angelvisuals.client.api.nullcry.uiClient.clickGui.api.component.Component;
import com.angelvisuals.client.api.nullcry.uiClient.clickGui.api.setting.SettingComponent;
import com.angelvisuals.client.api.nullcry.uiClient.clickGui.components.settings.ModuleComponent;
import com.angelvisuals.client.modules.core.render.Interface;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;

/** Three-column Angel Visuals ClickGUI: navigation, module browser and inspector. */
public class PanelsLayer extends Component implements ClientApi {
    private static final float RAIL_WIDTH = 126f;
    private static final float RAIL_GAP = 8f;
    private static final float INSPECTOR_GAP = 9f;
    private static final float TAB_HEIGHT = 28f;
    private static final float TAB_GAP = 4f;
    private static final float MODULE_HEADER_HEIGHT = 28f;
    private static final float INSPECTOR_WIDTH = 268f;
    private static final List<ModuleCategory> CATEGORIES = List.of(
            ModuleCategory.Combat, ModuleCategory.Movement, ModuleCategory.Render,
            ModuleCategory.Player, ModuleCategory.Misc
    );

    private final List<Component> componentsList = new ArrayList<>();
    private ModuleCategory selectedCategory = ModuleCategory.Combat;
    private ModuleComponent selectedModule;
    private String currentFilter = "";
    private float revealProgress = 1f;

    public void setRevealProgress(float revealProgress) {
        this.revealProgress = MathHelper.clamp(revealProgress, 0f, 1f);
    }

    @Override
    public void init() {
        rebuildPanel();
    }

    private PanelComponent currentPanel() {
        return componentsList.isEmpty() ? null : (PanelComponent) componentsList.get(0);
    }

    private void rebuildPanel() {
        componentsList.clear();
        PanelComponent panel = new PanelComponent(selectedCategory);
        panel.updateFilter(currentFilter);
        panel.revealProgress(revealProgress);
        panel.getModuleComponents().forEach(module -> module.setExternalSettingsMode(true));
        componentsList.add(panel);
        selectedModule = panel.getModuleComponents().isEmpty() ? null : panel.getModuleComponents().get(0);
    }

    @Override
    public PanelsLayer render(DrawContext context, int mouseX, int mouseY, float delta) {
        var matrix = com.angelvisuals.client.api.compat.GuiMatrixCompat.toMatrix4(context);
        float x = getX();
        float y = getY();
        float railY = y;

        // Left navigation card with brand and grouped categories.
        com.angelvisuals.client.api.nullcry.uiClient.draggables.HelperElements.rectGui(
                context, x, railY, RAIL_WIDTH, getHeight(), revealProgress);
        Builder.TEXT_BUILDER.size(10f).font(Builder.INTER.get())
                .color(ColorUtils.setAlpha(0xFFF3F1FA, (int) (255 * revealProgress)))
                .text("ANGEL VISUALS").build().render(matrix, x + 13f, y + 16f);
        Builder.TEXT_BUILDER.size(7f).font(Builder.INTER.get())
                .color(ColorUtils.setAlpha(0xFF8992A7, (int) (210 * revealProgress)))
                .text("МОДУЛИ И НАСТРОЙКИ").build().render(matrix, x + 13f, y + 34f);

        float tabY = y + 52f;
        for (ModuleCategory category : CATEGORIES) {
            boolean selected = category == selectedCategory;
            boolean hovered = MouseClick.isClick(mouseX, mouseY, x + 7f, tabY, RAIL_WIDTH - 14f, TAB_HEIGHT);
            if (hovered) CursorsUtil.setCursor(CursorsUtil.HAND);
            if (selected || hovered) {
                int accent = ColorUtils.setAlpha(Interface.INSTANCE.getMainColor(), (int) ((selected ? 50 : 22) * revealProgress));
                Builder.RECTANGLE_BUILDER.size(new SizeState(RAIL_WIDTH - 14f, TAB_HEIGHT))
                        .color(new QuadColorState(accent)).radius(new QuadRadiusState(5f)).build()
                        .render(matrix, x + 7f, tabY);
                if (selected) {
                    int bright = ColorUtils.setAlpha(Interface.INSTANCE.getMainColor(), (int) (220 * revealProgress));
                    Builder.RECTANGLE_BUILDER.size(new SizeState(2f, 15f))
                            .color(new QuadColorState(bright)).radius(new QuadRadiusState(1f)).build()
                            .render(matrix, x + 7f, tabY + 6.5f);
                }
            }

            String icon = String.valueOf(category.getIcon());
            int iconColor = ColorUtils.setAlpha(selected ? Interface.INSTANCE.getMainColor() : 0xFFB7BECE, (int) (255 * revealProgress));
            Builder.TEXT_BUILDER.size(9f).font(Builder.OTHER_ICONS.get()).color(iconColor)
                    .text(icon).build().render(matrix, x + 17f, tabY + 8f);
            String label = switch (category) {
                case Combat -> "Combat";
                case Movement -> "Movement";
                case Render -> "Visuals";
                case Player -> "Player";
                case Misc -> "Other";
            };
            Builder.TEXT_BUILDER.size(8f).font(Builder.INTER.get())
                    .color(ColorUtils.setAlpha(selected ? 0xFFF4F0FF : 0xFFB9C0D0, (int) (255 * revealProgress)))
                    .text(label).build().render(matrix, x + 35f, tabY + 9f);

            int count = (int) AngelVisuals.getInstance().getModuleManager().getModules().stream()
                    .filter(module -> module.getModuleCategory() == category).count();
            String countText = Integer.toString(count);
            float countWidth = Builder.INTER.get().getWidth(countText, 6.5f);
            Builder.TEXT_BUILDER.size(6.5f).font(Builder.INTER.get())
                    .color(ColorUtils.setAlpha(0xFF8790A6, (int) (190 * revealProgress)))
                    .text(countText).build().render(matrix, x + RAIL_WIDTH - 13f - countWidth, tabY + 10f);
            tabY += TAB_HEIGHT + TAB_GAP;
        }

        PanelComponent panel = currentPanel();
        if (panel == null) return this;

        float moduleX = x + RAIL_WIDTH + RAIL_GAP;
        float remaining = getWidth() - RAIL_WIDTH - RAIL_GAP - INSPECTOR_GAP;
        float moduleWidth = remaining - INSPECTOR_WIDTH;
        panel.position(moduleX, y).size(moduleWidth, getHeight());
        panel.revealProgress(revealProgress).render(context, mouseX, mouseY, delta);

        if (!currentFilter.isBlank() && !panel.hasModules()) {
            Builder.TEXT_BUILDER.size(8f).font(Builder.INTER.get())
                    .color(ColorUtils.setAlpha(0xFF9AA4B9, (int) (200 * revealProgress)))
                    .text("Ничего не найдено").build().render(matrix, moduleX + 18f, y + 43f);
        }

        renderInspector(context, mouseX, mouseY, delta,
                moduleX + moduleWidth + INSPECTOR_GAP, y, INSPECTOR_WIDTH, getHeight());
        return this;
    }

    private void renderInspector(DrawContext context, int mouseX, int mouseY, float delta,
                                 float x, float y, float width, float height) {
        var matrix = com.angelvisuals.client.api.compat.GuiMatrixCompat.toMatrix4(context);
        com.angelvisuals.client.api.nullcry.uiClient.draggables.HelperElements.rectGui(context, x, y, width, height, revealProgress);
        String title = selectedModule == null ? "Параметры" : selectedModule.getModule().getName();
        Builder.TEXT_BUILDER.size(9f).font(Builder.INTER.get())
                .color(ColorUtils.setAlpha(0xFFF2F0F7, (int) (255 * revealProgress)))
                .text(title).build().render(matrix, x + 14f, y + 16f);
        Builder.TEXT_BUILDER.size(7f).font(Builder.INTER.get())
                .color(ColorUtils.setAlpha(0xFF939CAF, (int) (220 * revealProgress)))
                .text("НАСТРОЙКИ МОДУЛЯ").build().render(matrix, x + 14f, y + 31f);
        int line = ColorUtils.setAlpha(Interface.INSTANCE.getMainColor(), (int) (80 * revealProgress));
        Builder.RECTANGLE_BUILDER.size(new SizeState(width - 24f, 0.7f))
                .color(new QuadColorState(line)).radius(new QuadRadiusState(0f)).build()
                .render(matrix, x + 12f, y + 43f);

        if (selectedModule == null) {
            Builder.TEXT_BUILDER.size(8f).font(Builder.INTER.get())
                    .color(ColorUtils.setAlpha(0xFF9AA4B9, (int) (210 * revealProgress)))
                    .text("Выберите модуль слева").build().render(matrix, x + 14f, y + 58f);
            return;
        }

        String description = selectedModule.getModule().getDescription();
        if (description != null && !description.isBlank()) {
            Builder.TEXT_BUILDER.size(7f).font(Builder.INTER.get())
                    .color(ColorUtils.setAlpha(0xFF9AA4B9, (int) (210 * revealProgress)))
                    .text(description).build().render(matrix, x + 14f, y + 51f);
        }

        float top = y + 66f;
        float available = height - (top - y) - 10f;
        ScissorUtil.enable(x + 7f, top, width - 14f, available);
        float offset = 0f;
        for (SettingComponent setting : selectedModule.getComponents()) {
            if (!setting.getSetting().getShown().get()) continue;
            setting.init();
            setting.setGlobalAlpha(revealProgress);
            setting.size(width - 26f, setting.getHeight());
            setting.position(x + 13f, top + offset).render(context, mouseX, mouseY, delta);
            offset += setting.getHeight() + 7f;
        }
        ScissorUtil.disable();
        if (offset < 1f) {
            Builder.TEXT_BUILDER.size(7.5f).font(Builder.INTER.get())
                    .color(ColorUtils.setAlpha(0xFF9AA4B9, (int) (200 * revealProgress)))
                    .text("У этого модуля нет настроек").build().render(matrix, x + 14f, top + 5f);
        }
    }

    public void updateFilter(String searchText) {
        currentFilter = searchText == null ? "" : searchText;
        PanelComponent panel = currentPanel();
        if (panel == null) rebuildPanel();
        else panel.updateFilter(currentFilter);
    }

    private boolean clickInspector(double mouseX, double mouseY, int button) {
        if (selectedModule == null) return false;
        PanelComponent panel = currentPanel();
        if (panel == null) return false;
        float inspectorX = getX() + getWidth() - INSPECTOR_WIDTH;
        float top = getY() + 66f;
        if (!MouseClick.isClick(mouseX, mouseY, inspectorX, top, INSPECTOR_WIDTH, getHeight() - 66f)) return false;
        for (SettingComponent setting : selectedModule.getComponents()) {
            if (setting.getSetting().getShown().get() && setting.mouseClicked(mouseX, mouseY, button)) return true;
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float tabY = getY() + 52f;
        for (ModuleCategory category : CATEGORIES) {
            if (MouseClick.isClick(mouseX, mouseY, getX() + 7f, tabY, RAIL_WIDTH - 14f, TAB_HEIGHT)) {
                if (selectedCategory != category) {
                    selectedCategory = category;
                    rebuildPanel();
                }
                return true;
            }
            tabY += TAB_HEIGHT + TAB_GAP;
        }
        if (clickInspector(mouseX, mouseY, button)) return true;

        PanelComponent panel = currentPanel();
        if (panel != null) {
            for (ModuleComponent module : panel.getModuleComponents()) {
                if (MouseClick.isClick(mouseX, mouseY, module.getX(), module.getY(), module.getWidth(), 22f)) {
                    selectedModule = module;
                    break;
                }
            }
            if (panel.mouseClicked(mouseX, mouseY, button)) return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        componentsList.forEach(component -> component.mouseReleased(mouseX, mouseY, button));
        if (selectedModule != null) selectedModule.getComponents().forEach(setting -> setting.mouseReleased(mouseX, mouseY, button));
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        componentsList.forEach(component -> component.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount));
        if (selectedModule != null) selectedModule.getComponents().forEach(setting -> setting.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount));
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        componentsList.forEach(component -> component.keyPressed(keyCode, scanCode, modifiers));
        if (selectedModule != null) selectedModule.getComponents().forEach(setting -> setting.keyPressed(keyCode, scanCode, modifiers));
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        componentsList.forEach(component -> component.keyReleased(keyCode, scanCode, modifiers));
        if (selectedModule != null) selectedModule.getComponents().forEach(setting -> setting.keyReleased(keyCode, scanCode, modifiers));
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        componentsList.forEach(component -> component.charTyped(chr, modifiers));
        if (selectedModule != null) selectedModule.getComponents().forEach(setting -> setting.charTyped(chr, modifiers));
        return super.charTyped(chr, modifiers);
    }
}
