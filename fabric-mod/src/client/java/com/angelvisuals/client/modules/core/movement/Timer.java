package com.angelvisuals.client.modules.core.movement;

import com.google.common.eventbus.Subscribe;
import com.angelvisuals.client.AngelVisuals;
import com.angelvisuals.client.api.nullcry.events.core.network.UpdateEvent;
import com.angelvisuals.client.api.nullcry.modules.Module;
import com.angelvisuals.client.api.nullcry.modules.ModuleCategory;
import com.angelvisuals.client.api.nullcry.modules.settings.Slider;

public class Timer extends Module {

    public Timer() {
        super("Timer", ModuleCategory.Movement, "Увеличивает скорость игры");
    }

    Slider speed = new Slider("Скорость", () -> true).set(0.1f, 10f, 0.1f).defaultValue(2f).register(this);

    @Subscribe
    public void onUpdate(UpdateEvent event) {
        AngelVisuals.tickTimer = speed.getValue();
    }

    private void reset() {
        AngelVisuals.tickTimer = 1;
    }

    @Override
    public void onEnabled() {
        super.onEnabled();
        reset();
    }

    @Override
    public void onDisabled() {
        super.onDisabled();
        reset();
    }
}
