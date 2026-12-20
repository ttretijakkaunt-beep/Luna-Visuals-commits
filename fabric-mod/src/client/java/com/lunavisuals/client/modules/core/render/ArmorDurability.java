package com.lunavisuals.client.modules.core.render;

import com.lunavisuals.client.api.nullcry.modules.Module;
import com.lunavisuals.client.api.nullcry.modules.ModuleCategory;

public class ArmorDurability extends Module {
    public static ArmorDurability INSTANCE;

    public ArmorDurability() {
        super("ArmorDurability", ModuleCategory.Render, "Заменяет цвет брони на цвет прочности");
    }
}
