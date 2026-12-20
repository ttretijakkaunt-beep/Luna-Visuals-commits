package com.lunavisuals.client.modules;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;

/** Entity highlight module; legacy immediate renderer is incompatible with 1.21.11. */
public final class EntityHighlights extends Module {
    public EntityHighlights() {
        super("Entity Highlights", "Outlines visible entities only; no through-wall rendering", Category.RENDER);
    }

    /** Placeholder: the 1.21.11 extraction/render-state pipeline no longer exposes the legacy immediate line-box API. */
    public static void renderVisibleEntities(Object context) { }
}
