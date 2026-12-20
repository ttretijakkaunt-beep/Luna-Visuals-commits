package com.lunavisuals.client.component.core.sync;

import com.google.common.eventbus.Subscribe;
import com.lunavisuals.client.api.nullcry.events.core.world.WorldLoadEvent;
import com.lunavisuals.client.component.Component;
import net.minecraft.client.option.KeyBinding;

public class SyncFixComponent extends Component {

    @Subscribe
    public void onWorldLoad(WorldLoadEvent event) {
        KeyBinding.unpressAll();
        for (KeyBinding binding : mc.options.allKeys) {
            binding.setPressed(false);
        }
    }
}
