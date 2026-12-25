package com.angelvisuals.client.api.nullcry.modules.listener;

import com.angelvisuals.client.AngelVisuals;
import com.angelvisuals.client.api.nullcry.modules.listener.impl.EventListener;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ListenerRepository {
    final List<Listener> listeners = new ArrayList<>();

    public void setup() {
        registerListeners(new EventListener());
    }

    public void registerListeners(Listener... listeners) {
        this.listeners.addAll(List.of(listeners));
        Arrays.stream(listeners).forEach(listener -> AngelVisuals.getInstance().getEventBus().register(listener));
    }
}
