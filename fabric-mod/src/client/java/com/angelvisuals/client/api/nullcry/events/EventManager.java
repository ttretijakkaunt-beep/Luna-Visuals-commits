package com.angelvisuals.client.api.nullcry.events;

import com.angelvisuals.client.AngelVisuals;

public class EventManager {

    public static void register(Object listener) {
        AngelVisuals.getInstance().getEventBus().register(listener);
    }

    public static void unregister(Object listener) {
        AngelVisuals.getInstance().getEventBus().unregister(listener);
    }

    public static void call(Event event) {
        AngelVisuals.getInstance().getEventBus().post(event);
    }

    public static void cancelled(Event event) {
        event.cancelled();
    }

    public static boolean isCancelled(Event event) {
        return event.isCancelled();
    }

}
