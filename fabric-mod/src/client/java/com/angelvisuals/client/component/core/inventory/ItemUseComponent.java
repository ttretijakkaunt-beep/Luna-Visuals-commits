package com.angelvisuals.client.component.core.inventory;

import com.google.common.eventbus.Subscribe;
import com.angelvisuals.client.api.nullcry.events.core.network.PacketEvent;
import com.angelvisuals.client.api.nullcry.events.core.network.UpdateEvent;
import com.angelvisuals.client.api.nullcry.helper.entity.world.ItemUseHelper;
import com.angelvisuals.client.component.Component;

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
