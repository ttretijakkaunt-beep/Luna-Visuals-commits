package com.angelvisuals.client.api.injection.custommodels;

import com.angelvisuals.client.modules.core.render.custommodels.ICustomPlayerModelState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(PlayerEntityRenderState.class)
public class PlayerEntityRenderStateCustomModelsMixin implements ICustomPlayerModelState {
    @Unique
    private boolean angel_visuals$hasCustomModel;
    @Unique
    private String angel_visuals$customModel = "";

    @Override
    public boolean angel_visuals$hasCustomModel() {
        return angel_visuals$hasCustomModel;
    }

    @Override
    public String angel_visuals$getCustomModel() {
        return angel_visuals$customModel;
    }

    @Override
    public void angel_visuals$setCustomModel(boolean enabled, String model) {
        angel_visuals$hasCustomModel = enabled;
        angel_visuals$customModel = model == null ? "" : model;
    }
}
