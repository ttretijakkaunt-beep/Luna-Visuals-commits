package com.angelvisuals.client.api.nullcry.uiClient.autobuy.items;

import com.angelvisuals.client.api.nullcry.uiClient.autobuy.settings.AutoBuyItemSettings;
import net.minecraft.item.ItemStack;

public interface AutoBuyableItem {
    String getDisplayName();
    ItemStack createItemStack();
    int getPrice();
    boolean isEnabled();
    void setEnabled(boolean enabled);
    AutoBuyItemSettings getSettings();
}
