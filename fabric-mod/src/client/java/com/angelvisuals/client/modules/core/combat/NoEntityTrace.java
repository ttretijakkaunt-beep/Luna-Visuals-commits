package com.angelvisuals.client.modules.core.combat;

import com.angelvisuals.client.api.nullcry.modules.Module;
import com.angelvisuals.client.api.nullcry.modules.ModuleCategory;

public class NoEntityTrace extends Module {
    public static NoEntityTrace INSTANCE;

    public NoEntityTrace() {
        super("NoEntityTrace", ModuleCategory.Combat, "Убирает взаимодействие с хитбоксами игроков");
    }
}
