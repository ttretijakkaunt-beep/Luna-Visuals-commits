package com.angelvisuals.client.api.nullcry;

import com.angelvisuals.client.api.nullcry.cmdHelper.managers.dragHandler.DraggableManager;
import com.angelvisuals.client.api.nullcry.helper.other.DraggableHandler;

public interface IDraggable {
    default DraggableHandler addDraggable(String name, float x, float y) {
        DraggableHandler handler = new DraggableHandler(name, x, y);
        DraggableManager.draggable.put(name, handler);
        return handler;
    }
}
