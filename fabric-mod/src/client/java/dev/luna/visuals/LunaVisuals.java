package dev.luna.visuals;

import com.mojang.blaze3d.platform.InputConstants;
import dev.luna.visuals.core.ConfigManager;
import dev.luna.visuals.core.Module;
import dev.luna.visuals.core.ModuleManager;
import dev.luna.visuals.gui.ClickGuiScreen;
import dev.luna.visuals.gui.Notifications;
import dev.luna.visuals.modules.CrosshairModule;
import dev.luna.visuals.modules.Zoom;
import dev.luna.visuals.util.Fps;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

public class LunaVisuals implements ClientModInitializer {
	public static final String MOD_ID = "luna_visuals";
	public static final Logger LOGGER = LoggerFactory.getLogger("LunaVisuals");

	/** Открывает ClickGUI клавишей Right Shift (переназначается в Controls → Luna Visuals). */
	public static KeyMapping openGuiKey;
	/** Зум (удерживать). */
	public static KeyMapping zoomKey;

	private static final Map<Module, Boolean> BIND_STATE = new HashMap<>();

	@Override
	public void onInitializeClient() {
		ModuleManager.init();
		ModuleManager.get(Zoom.class).setEnabledSilently(true);
		ConfigManager.load();

		registerKeys();
		registerHud();
		registerEvents();

		LOGGER.info("Luna Visuals loaded: {} modules", ModuleManager.all().size());
	}

	private void registerKeys() {
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));

		openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.luna_visuals.open_gui", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
		zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.luna_visuals.zoom", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, category));
	}

	private void registerHud() {
		// Свой прицел вместо ванильного (ванильный рисуется, если модуль выключен).
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (graphics, delta) -> {
			CrosshairModule crosshair = ModuleManager.get(CrosshairModule.class);
			if (crosshair.isEnabled()) {
				crosshair.renderCrosshair(graphics, Minecraft.getInstance());
			} else {
				original.render(graphics, delta);
			}
		});

		// Всё остальное рисуем поверх HUD (скрывается по F1, как и ваниль).
		HudElementRegistry.attachElementAfter(VanillaHudElements.SUBTITLES,
				Identifier.fromNamespaceAndPath(MOD_ID, "hud"), (graphics, delta) -> {
					Minecraft mc = Minecraft.getInstance();
					Fps.frame();
					if (mc.player == null) return;

					float dt = Fps.delta();
					for (Module m : ModuleManager.all()) {
						if (!m.isEnabled()) continue;
						m.onFrame(mc, dt);
						m.onHud(graphics, delta, mc);
					}
					Notifications.render(graphics);
				});
	}

	private void registerEvents() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			boolean inGame = mc.player != null && mc.level != null;

			while (openGuiKey.consumeClick()) {
				if (inGame && mc.screen == null) {
					mc.setScreen(new ClickGuiScreen());
				}
			}
			if (!inGame) return;

			// Бинды модулей (клавиатура), работают только без открытых экранов.
			if (mc.screen == null) {
				long window = mc.getWindow().handle();
				for (Module m : ModuleManager.all()) {
					int bind = m.getBind();
					if (bind < 0 || !m.isTogglable()) continue;
					boolean down = GLFW.glfwGetKey(window, bind) == GLFW.GLFW_PRESS;
					Boolean was = BIND_STATE.put(m, down);
					if (down && (was == null || !was)) {
						m.toggle();
						ConfigManager.save();
					}
				}
			}

			for (Module m : ModuleManager.all()) {
				if (m.isEnabled()) m.onTick(mc);
			}
		});

		// Реальные игровые события: удар по сущности и использование предмета на блоке.
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
			Minecraft mc = Minecraft.getInstance();
			if (level.isClientSide() && player == mc.player) {
				for (Module m : ModuleManager.all()) {
					if (m.isEnabled()) m.onAttack(mc, entity);
				}
			}
			return InteractionResult.PASS;
		});
		UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
			Minecraft mc = Minecraft.getInstance();
			if (level.isClientSide() && player == mc.player) {
				for (Module m : ModuleManager.all()) {
					if (m.isEnabled()) m.onUseBlock(mc, hitResult, hand);
				}
			}
			return InteractionResult.PASS;
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {
			for (Module m : ModuleManager.all()) m.onShutdown(mc);
		});

		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
			for (Module m : ModuleManager.all()) m.onShutdown(mc);
			ConfigManager.save();
		});
	}
}
