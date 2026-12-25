package com.angelvisuals.client.api.nullcry.uiClient.clickGui.components.panel;

import com.angelvisuals.client.AngelVisuals;
import com.angelvisuals.client.api.nullcry.ClientApi;
import com.angelvisuals.client.api.nullcry.MouseClick;
import com.angelvisuals.client.api.nullcry.modules.ModuleCategory;
import com.angelvisuals.client.api.nullcry.render.ColorUtils;
import com.angelvisuals.client.api.nullcry.render.CursorsUtil;
import com.angelvisuals.client.api.nullcry.render.core.builders.Builder;
import com.angelvisuals.client.api.nullcry.render.core.builders.states.QuadColorState;
import com.angelvisuals.client.api.nullcry.render.core.builders.states.QuadRadiusState;
import com.angelvisuals.client.api.nullcry.render.core.builders.states.SizeState;
import com.angelvisuals.client.api.nullcry.uiClient.clickGui.api.component.Component;
import com.angelvisuals.client.modules.core.render.Interface;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;

/** Sidebar-driven ClickGUI module browser. */
public class PanelsLayer extends Component implements ClientApi {
    private static final float RAIL_WIDTH = 84f;
    private static final float RAIL_GAP = 8f;
    private static final float TAB_HEIGHT = 27f;
    private static final float TAB_GAP = 3f;
    private static final List<ModuleCategory> CATEGORIES = List.of(
            ModuleCategory.Combat, ModuleCategory.Render, ModuleCategory.Player, ModuleCategory.Misc
    );

    private final List<Component> componentsList = new ArrayList<>();
    private ModuleCategory selectedCategory = ModuleCategory.Combat;
    private String currentFilter = "";
    private float revealProgress = 1f;

    public void setRevealProgress(float revealProgress) {
        this.revealProgress = MathHelper.clamp(revealProgress, 0f, 1f);
    }

    @Override
    public void init() {
        rebuildPanel();
    }

    private void rebuildPanel() {
        componentsList.clear();
        PanelComponent panel = new PanelComponent(selectedCategory);
        panel.updateFilter(currentFilter);
        panel.revealProgress(revealProgress);
        componentsList.add(panel);
    }

    @Override
    public PanelsLayer render(DrawContext context, int mouseX, int mouseY, float delta) {
        var matrix = com.angelvisuals.client.api.compat.GuiMatrixCompat.toMatrix4(context);
        float x = getX();
        float y = getY();
        float railHeight = Math.min(getHeight(), 168f);

        // Compact Angel Visuals-styled navigation rail.
        com.angelvisuals.client.api.nullcry.uiClient.draggables.HelperElements.rectGui(
                context, x, y + (getHeight() - railHeight) / 2f, RAIL_WIDTH, railHeight, revealProgress);
        float tabY = y + (getHeight() - railHeight) / 2f + 10f;
        for (ModuleCategory category : CATEGORIES) {
            boolean selected = category == selectedCategory;
            boolean hovered = MouseClick.isClick(mouseX, mouseY, x + 6f, tabY, RAIL_WIDTH - 12f, TAB_HEIGHT);
            if (hovered) CursorsUtil.setCursor(CursorsUtil.HAND);
            if (selected || hovered) {
                int accent = ColorUtils.setAlpha(Interface.INSTANCE.getMainColor(), (int) ((selected ? 48 : 22) * revealProgress));
                Builder.RECTANGLE_BUILDER.size(new SizeState(RAIL_WIDTH - 12f, TAB_HEIGHT))
                        .color(new QuadColorState(accent)).radius(new QuadRadiusState(4f)).build()
                        .render(matrix, x + 6f, tabY);
                if (selected) {
                    int bright = ColorUtils.setAlpha(Interface.INSTANCE.getMainColor(), (int) (220 * revealProgress));
                    Builder.RECTANGLE_BUILDER.size(new SizeState(1.3f, 14f))
                            .color(new QuadColorState(bright)).radius(new QuadRadiusState(1f)).build()
                            .render(matrix, x + 6f, tabY + 6.5f);
                }
            }

            String icon = String.valueOf(category.getIcon());
            float iconSize = 9f;
            int color = ColorUtils.setAlpha(selected ? Interface.INSTANCE.getMainColor() : 0xFFB7BECE, (int) (255 * revealProgress));
            Builder.TEXT_BUILDER.size(iconSize).font(Builder.OTHER_ICONS.get()).color(color).text(icon).build()
                    .render(matrix, x + 14f, tabY + 8f);
            Builder.TEXT_BUILDER.size(8f).font(Builder.INTER.get()).color(ColorUtils.setAlpha(selected ? 0xFFF4F0FF : 0xFFB9C0D0, (int) (255 * revealProgress)))
                    .text(category.name()).build().render(matrix, x + 31f, tabY + 9f);

            int count = (int) AngelVisuals.getInstance().getModuleManager().getModules().stream().filter(module -> module.getModuleCategory() == category).count();
            String countText = Integer.toString(count);
            float countWidth = Builder.INTER.get().getWidth(countText, 6.5f);
            Builder.TEXT_BUILDER.size(6.5f).font(Builder.INTER.get()).color(ColorUtils.setAlpha(0xFF8790A6, (int) (190 * revealProgress)))
                    .text(countText).build().render(matrix, x + RAIL_WIDTH - 15f - countWidth, tabY + 10f);

            tabY += TAB_HEIGHT + TAB_GAP;
        }

        if (componentsList.isEmpty()) return this;
        PanelComponent panel = (PanelComponent) componentsList.get(0);
        float panelX = x + RAIL_WIDTH + RAIL_GAP;
        float panelWidth = Math.max(90f, getWidth() - RAIL_WIDTH - RAIL_GAP);
        float panelHeight = panel.preferredHeight(getHeight());
        float panelY = y + (getHeight() - panelHeight) / 2f;
        panel.position(panelX, panelY).size(panelWidth, panelHeight);
        panel.revealProgress(revealProgress).render(context, mouseX, mouseY, delta);

        if (!currentFilter.isBlank() && !panel.hasModules()) {
            Builder.TEXT_BUILDER.size(8f).font(Builder.INTER.get()).color(ColorUtils.setAlpha(0xFF9AA4B9, (int) (200 * revealProgress)))
                    .text("В этой категории ничего не найдено").build()
                    .render(matrix, panelX + 18f, panelY + 42f);
        }
        return this;
    }

    public void updateFilter(String searchText) {
        currentFilter = searchText == null ? "" : searchText;
        PanelComponent panel = componentsList.isEmpty() ? null : (PanelComponent) componentsList.get(0);
        if (panel == null) rebuildPanel();
        else panel.updateFilter(currentFilter);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float railY = getY() + (getHeight() - Math.min(getHeight(), 168f)) / 2f + 10f;
        for (ModuleCategory category : CATEGORIES) {
            if (MouseClick.isClick(mouseX, mouseY, getX() + 6f, railY, RAIL_WIDTH - 12f, TAB_HEIGHT)) {
                if (selectedCategory != category) {
                    selectedCategory = category;
                    rebuildPanel();
                }
                return true;
            }
            railY += TAB_HEIGHT + TAB_GAP;
        }
        for (Component component : componentsList) {
            if (component.mouseClicked(mouseX, mouseY, button)) return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        componentsList.forEach(component -> component.mouseReleased(mouseX, mouseY, button));
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        componentsList.forEach(component -> component.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount));
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        componentsList.forEach(component -> component.keyPressed(keyCode, scanCode, modifiers));
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        componentsList.forEach(component -> component.keyReleased(keyCode, scanCode, modifiers));
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        componentsList.forEach(component -> component.charTyped(chr, modifiers));
        return super.charTyped(chr, modifiers);
    }
}
