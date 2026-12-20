package com.lunavisuals.client.api.nullcry.modules;

import com.google.common.eventbus.Subscribe;
import com.lunavisuals.client.LunaVisuals;
import com.lunavisuals.client.api.nullcry.ClientApi;
import com.lunavisuals.client.api.nullcry.events.core.input.KeyBindEvent;
import com.lunavisuals.client.modules.core.combat.*;
import com.lunavisuals.client.modules.core.misc.*;
import com.lunavisuals.client.modules.core.movement.*;
import com.lunavisuals.client.modules.core.player.*;
import com.lunavisuals.client.modules.core.render.*;
import com.lunavisuals.client.modules.core.render.motionblur.MotionBlur;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ModuleManager extends CopyOnWriteArrayList<Module> implements ClientApi {

    public void init() {
        registerModule(
                // Combat
                new NoFriendDamage(),
                new HitSound(),

                // Movement
                new ElytraGlide(),

                // Player
                new ItemScroller(),
                new TapeMouse(),

                // MISCELLANEOUS
                new ActionDetect(),
                new AutoClanUpgrade(),
                new AHHelper(),
                new DiscordRPC(),
                new LockSlot(),
                new NameProtect(),
                // new IRC(),  <--- УДАЛЕНО
                new UseTracker(),
                new TotemSound(),

                // Render
                new ArmorDurability(),
                new BlockHighLight(),
                new Crosshair(),
                new Cosmetic(),
                new SmoothCamera(),
                new FriendMarkers(),
                new NameTags(),
                new HitEffect(),
                new LineGlyphs(),
                new Zoom(),
                new AspectRatio(),
                new FrameSync(),
                new Beautifully(),
                new CustomWorld(),
                new Rain(),
                new FullBright(),
                new NoRender(),
                new ViewModel(),
                new JumpCircle(),
                new Particles(),
                new WorldParticles(),
                new ItemPhysic(),
                //
                new Trails(),
                new MotionBlur(),
                new Interface(),
                new SwordAnimation(),
                new ShaderHand(),
                new ExtraTab(),
                new TargetEsp(),
                new Chat()
        );
        LunaVisuals.getInstance().getEventBus().register(this);
    }

    private void registerModule(Module... modules) {
        addAll(Arrays.asList(modules));
    }

    public List<Module> getModules() {
        return new java.util.ArrayList<>(this);
    }

    public <T extends Module> T get(final Class<T> clazz) {
        return this.stream()
                .filter(module -> module.getClass().equals(clazz))
                .map(clazz::cast)
                .findFirst()
                .orElse(null);
    }

    public <T extends Module> T get(final String name, Class<T> clazz) {
        return this.stream()
                .filter(module -> module.getName().equalsIgnoreCase(name) && clazz.isInstance(module))
                .map(clazz::cast)
                .findFirst()
                .orElse(null);
    }

    public List<Module> get(final ModuleCategory moduleCategory) {
        return this.stream().filter(module -> module.getModuleCategory() == moduleCategory)
                .sorted(java.util.Comparator.comparingInt(this::indexOf))
                .toList();
    }


    @Subscribe
    private void onKey(KeyBindEvent event) {
        int pressedKey = event.getKey();
        if (pressedKey == GLFW.GLFW_KEY_UNKNOWN || pressedKey == 0) return;

        for (Module module : this) {
            Integer moduleKey = module.getKey();
            if (moduleKey == null || moduleKey == GLFW.GLFW_KEY_UNKNOWN || moduleKey == 0) continue;

            if (moduleKey == pressedKey) {
                module.toggle();
            }
        }
    }
}
