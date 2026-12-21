package com.angelvisuals.client.modules.core.player;

import com.google.common.eventbus.Subscribe;
import com.angelvisuals.client.api.nullcry.events.core.network.UpdateEvent;
import com.angelvisuals.client.api.nullcry.modules.Module;
import com.angelvisuals.client.api.nullcry.modules.ModuleCategory;
import com.angelvisuals.client.api.nullcry.modules.settings.Input;
import com.angelvisuals.client.api.nullcry.modules.settings.Slider;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;

public class AutoFix extends Module {

    public AutoFix() {
        super("AutoFix", ModuleCategory.Player, "Автоматически чинит предмет на гране поломки");
    }

    Input repairText = new Input("Что отправлять в чат", () -> true).set("/fix").register(this);
    Slider repair = new Slider("Прочность", () -> true).set(1, 100, 1).defaultValue(75).register(this);

    private boolean hasRepaired = false;

    @Subscribe
    public void onUpdate(UpdateEvent event) {
        if (mc.player == null || mc.world == null) return;

        PlayerInventory inv = mc.player.getInventory();
        boolean foundItemToRepair = false;

        for (int i = 0; i < inv.getMainStacks().size(); i++) {
            ItemStack stack = inv.getMainStacks().get(i);
            if (stack.isEmpty() || !stack.isDamageable()) continue;

            int maxDamage = stack.getMaxDamage();
            int currentDamage = stack.getDamage();
            int durabilityPercent = (int) ((1.0 - (double) currentDamage / maxDamage) * 100);

            if (durabilityPercent <= repair.getValue()) {
                foundItemToRepair = true;

                if (!hasRepaired) {
                    mc.player.getInventory().setSelectedSlot(i);
                    printChat(repairText.getValue());
                    hasRepaired = true;
                }

                break;
            }
        }

        if (!foundItemToRepair) {
            hasRepaired = false;
        }
    }
}
