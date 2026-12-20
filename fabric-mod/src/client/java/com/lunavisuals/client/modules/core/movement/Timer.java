package com.lunavisuals.client.modules.core.movement;

import com.google.common.eventbus.Subscribe;
import com.lunavisuals.client.LunaVisuals;
import com.lunavisuals.client.api.nullcry.events.core.network.UpdateEvent;
import com.lunavisuals.client.api.nullcry.modules.Module;
import com.lunavisuals.client.api.nullcry.modules.ModuleCategory;
import com.lunavisuals.client.api.nullcry.modules.settings.Slider;

public class Timer extends Module {

    public Timer() {
        super("Timer", ModuleCategory.Movement, "Увеличивает скорость игры");
    }

    Slider speed = new Slider("Скорость", () -> true).set(0.1f, 10f, 0.1f).defaultValue(2f).register(this);

    @Subscribe
    public void onUpdate(UpdateEvent event) {
        LunaVisuals.tickTimer = speed.getValue();
    }

    private void reset() {
        LunaVisuals.tickTimer = 1;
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
