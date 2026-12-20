package com.lunavisuals.client.modules.core.combat;

import com.lunavisuals.client.api.nullcry.modules.Module;
import com.lunavisuals.client.api.nullcry.modules.ModuleCategory;

public class NoEntityTrace extends Module {
    public static NoEntityTrace INSTANCE;

    public NoEntityTrace() {
        super("NoEntityTrace", ModuleCategory.Combat, "Убирает взаимодействие с хитбоксами игроков");
    }
}
