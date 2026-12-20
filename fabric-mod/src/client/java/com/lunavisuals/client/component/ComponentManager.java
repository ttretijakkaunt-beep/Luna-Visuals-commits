package com.lunavisuals.client.component;

import com.lunavisuals.client.LunaVisuals;
import com.lunavisuals.client.component.core.client.ClientComponent;
import com.lunavisuals.client.component.core.client.ModuleConnectionUpdate;
import com.lunavisuals.client.component.core.client.ServerAutoConfigurator;
import com.lunavisuals.client.component.core.inventory.HandComponent;
import com.lunavisuals.client.component.core.inventory.ItemUseComponent;
import com.lunavisuals.client.component.core.sync.SyncFixComponent;

import java.util.HashMap;

public class ComponentManager extends HashMap<Class<? extends Component>, Component> {

    public void initComponents() {
        add(
                // client
                new ClientComponent(),
                new ModuleConnectionUpdate(),
                new ServerAutoConfigurator(),

                // inventory
                new HandComponent(),
                new ItemUseComponent(),

                // sync
                new SyncFixComponent()
        );

        this.values().forEach(component -> LunaVisuals.getInstance().getEventBus().register(component));
    }

    public void add(Component... components) {
        for (Component component : components) {
            this.put(component.getClass(), component);
        }
    }

    public <T extends Component> T get(final Class<T> clazz) {
        return this.values()
                .stream()
                .filter(component -> component.getClass() == clazz)
                .map(clazz::cast)
                .findFirst()
                .orElse(null);
    }
}
