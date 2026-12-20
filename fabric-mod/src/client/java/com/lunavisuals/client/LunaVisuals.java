package com.lunavisuals.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.lunavisuals.client.core.ConfigManager;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.core.ModuleManager;
import com.lunavisuals.client.gui.ClickGuiScreen;
import com.lunavisuals.client.gui.Notifications;
import com.lunavisuals.client.modules.CrosshairModule;
import com.lunavisuals.client.modules.EntityHighlights;
import com.lunavisuals.client.modules.BlockOutline;
import com.lunavisuals.client.modules.Zoom;
import com.lunavisuals.client.util.Fps;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.MemoryStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.DoubleBuffer;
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
	private Module draggedHudWidget;
	private double dragOffsetX;
	private double dragOffsetY;
	private boolean leftMouseWasDown;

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

	private void updateHudDragging(Minecraft mc) {
		if (!(mc.screen instanceof ChatScreen) || mc.player == null) {
			if (draggedHudWidget != null) {
				ConfigManager.save();
				draggedHudWidget = null;
			}
			leftMouseWasDown = false;
			return;
		}

		long windowHandle = mc.getWindow().handle();
		boolean leftDown = GLFW.glfwGetMouseButton(windowHandle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
		try (MemoryStack stack = MemoryStack.stackPush()) {
			DoubleBuffer cursorX = stack.mallocDouble(1);
			DoubleBuffer cursorY = stack.mallocDouble(1);
			GLFW.glfwGetCursorPos(windowHandle, cursorX, cursorY);
			var window = mc.getWindow();
			double scaleX = (double) window.getGuiScaledWidth() / Math.max(1, window.getScreenWidth());
			double scaleY = (double) window.getGuiScaledHeight() / Math.max(1, window.getScreenHeight());
			double mouseX = cursorX.get(0) * scaleX;
			double mouseY = cursorY.get(0) * scaleY;
			int screenWidth = window.getGuiScaledWidth();
			int screenHeight = window.getGuiScaledHeight();

			if (leftDown && !leftMouseWasDown && draggedHudWidget == null) {
				var modules = ModuleManager.all();
				for (int i = modules.size() - 1; i >= 0; i--) {
					Module module = modules.get(i);
					if (!module.isEnabled() || !module.isHudDraggable()) continue;
					int width = module.getHudWidth(mc);
					int height = module.getHudHeight(mc);
					if (width <= 0 || height <= 0) continue;
					int x = module.hudX(module.getDefaultHudX(screenWidth, mc), screenWidth, mc);
					int y = module.hudY(module.getDefaultHudY(screenHeight, mc), screenHeight, mc);
					if (mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height) {
						draggedHudWidget = module;
						dragOffsetX = mouseX - x;
						dragOffsetY = mouseY - y;
						break;
					}
				}
			}

			if (leftDown && draggedHudWidget != null) {
				draggedHudWidget.setHudPosition((int) Math.round(mouseX - dragOffsetX),
						(int) Math.round(mouseY - dragOffsetY), screenWidth, screenHeight, mc);
			} else if (!leftDown && leftMouseWasDown && draggedHudWidget != null) {
				ConfigManager.save();
				draggedHudWidget = null;
			}
		}
		leftMouseWasDown = leftDown;
	}

	private void registerEvents() {
		WorldRenderEvents.AFTER_ENTITIES.register(EntityHighlights::renderVisibleEntities);
		WorldRenderEvents.AFTER_ENTITIES.register(BlockOutline::renderTargetBlock);

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			boolean inGame = mc.player != null && mc.level != null;
			updateHudDragging(mc);

			while (openGuiKey.consumeClick()) {
				if (!inGame) continue;
				if (mc.screen instanceof ClickGuiScreen) mc.setScreen(null);
				else if (mc.screen == null) mc.setScreen(new ClickGuiScreen());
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
