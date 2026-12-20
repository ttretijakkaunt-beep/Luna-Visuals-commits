package com.lunavisuals.client.api.nullcry.events;

import com.lunavisuals.client.LunaVisuals;

public class EventManager {

    public static void register(Object listener) {
        LunaVisuals.getInstance().getEventBus().register(listener);
    }

    public static void unregister(Object listener) {
        LunaVisuals.getInstance().getEventBus().unregister(listener);
    }

    public static void call(Event event) {
        LunaVisuals.getInstance().getEventBus().post(event);
    }

    public static void cancelled(Event event) {
        event.cancelled();
    }

    public static boolean isCancelled(Event event) {
        return event.isCancelled();
    }

}
