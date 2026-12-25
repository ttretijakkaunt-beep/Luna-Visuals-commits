package com.angelvisuals.client.modules.core.render;

import com.angelvisuals.client.api.nullcry.modules.Module;
import com.angelvisuals.client.api.nullcry.modules.ModuleCategory;
import com.angelvisuals.client.api.nullcry.modules.settings.SelectElements;

public class NoRender extends Module {
    public static NoRender INSTANCE;

    public NoRender() {
        super("NoRender", ModuleCategory.Render, "Убирает указанные негативные эффекты с экрана");
    }

    public final SelectElements mode = new SelectElements("Убирать", () -> true).set("NoHurtCam","Fire","Totem","Blocks","ScoreBoard","BossBar","Particles", "Bad effects", "Armor", "Fog", "Limbs","Clip").defaultValue("NoHurtCam","Fire","Particles").register(this);
}
