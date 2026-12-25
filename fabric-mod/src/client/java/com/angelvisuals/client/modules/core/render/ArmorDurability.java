package com.angelvisuals.client.modules.core.render;

import com.angelvisuals.client.api.nullcry.modules.Module;
import com.angelvisuals.client.api.nullcry.modules.ModuleCategory;

public class ArmorDurability extends Module {
    public static ArmorDurability INSTANCE;

    public ArmorDurability() {
        super("ArmorDurability", ModuleCategory.Render, "Заменяет цвет брони на цвет прочности");
    }
}
