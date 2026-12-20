package com.lunavisuals.client.component.core.inventory;

import com.google.common.eventbus.Subscribe;
import com.lunavisuals.client.api.nullcry.events.core.network.PacketEvent;
import com.lunavisuals.client.api.nullcry.events.core.network.UpdateEvent;
import com.lunavisuals.client.api.nullcry.helper.entity.world.ItemUseHelper;
import com.lunavisuals.client.component.Component;

public class ItemUseComponent extends Component {

    @Subscribe
    public void onUpdate(UpdateEvent event) {
        ItemUseHelper.handleUpdate();
    }

    @Subscribe
    public void onPacket(PacketEvent event) {
        ItemUseHelper.handlePacket(event);
    }
}
