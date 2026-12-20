package com.lunavisuals.client.modules.core.render.custommodels;

public interface ICustomPlayerModelState {
    boolean luna_visuals$hasCustomModel();

    String luna_visuals$getCustomModel();

    void luna_visuals$setCustomModel(boolean enabled, String model);
}
