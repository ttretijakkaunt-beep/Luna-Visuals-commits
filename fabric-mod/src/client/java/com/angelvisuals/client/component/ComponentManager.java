package com.angelvisuals.client.component;

import com.angelvisuals.client.AngelVisuals;
import com.angelvisuals.client.component.core.client.ClientComponent;
import com.angelvisuals.client.component.core.client.ModuleConnectionUpdate;
import com.angelvisuals.client.component.core.client.ServerAutoConfigurator;
import com.angelvisuals.client.component.core.inventory.HandComponent;
import com.angelvisuals.client.component.core.inventory.ItemUseComponent;
import com.angelvisuals.client.component.core.sync.SyncFixComponent;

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

        this.values().forEach(component -> AngelVisuals.getInstance().getEventBus().register(component));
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
