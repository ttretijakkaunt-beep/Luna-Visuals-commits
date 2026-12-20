package com.lunavisuals.client.modules.core.movement;

import com.google.common.eventbus.Subscribe;
import com.lunavisuals.client.api.injection.accessor.ILivingEntityAccessor;
import com.lunavisuals.client.api.nullcry.events.core.network.UpdateEvent;
import com.lunavisuals.client.api.nullcry.modules.Module;
import com.lunavisuals.client.api.nullcry.modules.ModuleCategory;

public class NoJumpDelay extends Module {

    public NoJumpDelay() {
        super("NoJumpDelay", ModuleCategory.Movement, "Отключает задержку между прыжками");
    }

    @Subscribe
    public void onUpdate(UpdateEvent event) {
        if (((ILivingEntityAccessor) mc.player).getLastJumpCooldown() > 0) {
            ((ILivingEntityAccessor) mc.player).setLastJumpCooldown(0);
        }
    }
}
