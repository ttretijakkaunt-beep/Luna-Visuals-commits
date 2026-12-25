package com.angelvisuals.client.api.nullcry.modules.listener.impl;

import com.google.common.eventbus.Subscribe;
import com.angelvisuals.client.AngelVisuals;
import com.angelvisuals.client.api.nullcry.events.core.network.PacketEvent;
import com.angelvisuals.client.api.nullcry.events.core.network.UpdateEvent;
import com.angelvisuals.client.api.nullcry.events.core.other.UsingItemEvent;
import com.angelvisuals.client.api.nullcry.modules.listener.Listener;
import com.angelvisuals.client.component.core.inventory.PlayerInventoryComponent;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;

public class EventListener implements Listener {
    public static boolean serverSprint;
    public static int selectedSlot;

    @Subscribe
    public void onUpdate(UpdateEvent event) {
        AngelVisuals.getInstance().getAttackPerpetrator().tick();
        PlayerInventoryComponent.tick();
    }

    @Subscribe
    public void onPacket(PacketEvent e) {
        switch (e.getPacket()) {
            case ClientCommandC2SPacket command -> serverSprint = switch (command.getMode()) {
                case ClientCommandC2SPacket.Mode.START_SPRINTING -> true;
                case ClientCommandC2SPacket.Mode.STOP_SPRINTING -> false;
                default -> serverSprint;
            };
            case UpdateSelectedSlotC2SPacket slot -> selectedSlot = slot.getSelectedSlot();
            default -> {}
        }

        AngelVisuals.getInstance().getAttackPerpetrator().onPacket(e);
    }

    @Subscribe
    public void onUsingItemEvent(UsingItemEvent event) {
        AngelVisuals.getInstance().getAttackPerpetrator().onUsingItem(event);
    }
}
