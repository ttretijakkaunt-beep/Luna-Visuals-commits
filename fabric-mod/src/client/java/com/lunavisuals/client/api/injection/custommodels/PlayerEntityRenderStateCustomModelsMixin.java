package com.lunavisuals.client.api.injection.custommodels;

import com.lunavisuals.client.modules.core.render.custommodels.ICustomPlayerModelState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(PlayerEntityRenderState.class)
public class PlayerEntityRenderStateCustomModelsMixin implements ICustomPlayerModelState {
    @Unique
    private boolean luna_visuals$hasCustomModel;
    @Unique
    private String luna_visuals$customModel = "";

    @Override
    public boolean luna_visuals$hasCustomModel() {
        return luna_visuals$hasCustomModel;
    }

    @Override
    public String luna_visuals$getCustomModel() {
        return luna_visuals$customModel;
    }

    @Override
    public void luna_visuals$setCustomModel(boolean enabled, String model) {
        luna_visuals$hasCustomModel = enabled;
        luna_visuals$customModel = model == null ? "" : model;
    }
}
