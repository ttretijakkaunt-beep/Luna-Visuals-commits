package com.angelvisuals.client.modules.core.render;

import com.angelvisuals.client.api.nullcry.modules.Module;
import com.angelvisuals.client.api.nullcry.modules.ModuleCategory;
import com.angelvisuals.client.api.nullcry.modules.settings.Slider;

public class ExtraTab extends Module {
    public static ExtraTab INSTANCE;

    public ExtraTab() {
        super("ExtraTab", ModuleCategory.Render, "Количество игроков в табе больше");
    }

    public final Slider limit = new Slider("Лимит игроков", () -> true)
            .set(20, 200, 5)
            .defaultValue(80)
            .register(this);
}
