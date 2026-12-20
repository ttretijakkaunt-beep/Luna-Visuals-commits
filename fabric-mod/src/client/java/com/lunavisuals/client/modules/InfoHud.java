package com.lunavisuals.client.modules;

import com.lunavisuals.client.core.Category;
import com.lunavisuals.client.core.Module;
import com.lunavisuals.client.core.ModuleManager;
import com.lunavisuals.client.settings.BooleanSetting;
import com.lunavisuals.client.settings.ModeSetting;
import com.lunavisuals.client.util.Fps;
import com.lunavisuals.client.util.Render2D;
import com.lunavisuals.client.util.Theme;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class InfoHud extends Module {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

	private final ModeSetting corner = add(new ModeSetting("Corner", "Top Left", "Top Left", "Top Right", "Bottom Left", "Bottom Right"));
	private final BooleanSetting fps = add(new BooleanSetting("FPS", true));
	private final BooleanSetting ping = add(new BooleanSetting("Ping", true));
	private final BooleanSetting coords = add(new BooleanSetting("Coordinates", true));
	private final BooleanSetting time = add(new BooleanSetting("Time", false));

	public InfoHud() {
		super("Info", "FPS, ping and coordinates; drag it in chat", Category.HUD);
	}

	@Override public boolean isHudDraggable() { return true; }
	@Override public int getHudWidth(Minecraft mc) { return widthOf(lines(mc)); }
	@Override public int getHudHeight(Minecraft mc) { return lines(mc).size() * 11 + 6; }

	private List<String[]> lines(Minecraft mc) {
		List<String[]> result = new ArrayList<>();
		if (mc.player == null) return result;
		if (fps.isOn()) result.add(new String[]{"FPS", Integer.toString(Fps.get())});
		if (ping.isOn()) result.add(new String[]{"Ping", currentPing(mc) + " ms"});
		if (coords.isOn()) result.add(new String[]{"XYZ", String.format(Locale.ROOT, "%.1f  %.1f  %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ())});
		if (time.isOn()) result.add(new String[]{"Time", LocalTime.now().format(TIME)});
		return result;
	}

	private static int widthOf(List<String[]> lines) {
		int width = 0;
		for (String[] line : lines) width = Math.max(width, Render2D.textWidth(line[0]) + 6 + Render2D.textWidth(line[1]));
		return lines.isEmpty() ? 0 : width + 14;
	}

	@Override public int getDefaultHudX(int screenWidth, Minecraft mc) {
		return defaultX(getHudWidth(mc), screenWidth);
	}
	@Override public int getDefaultHudY(int screenHeight, Minecraft mc) {
		return defaultY(getHudHeight(mc), screenHeight);
	}

	private int defaultX(int width, int screenWidth) {
		boolean right = corner.is("Top Right") || corner.is("Bottom Right");
		return right ? screenWidth - width - 6 : 6;
	}
	private int defaultY(int height, int screenHeight) {
		boolean bottom = corner.is("Bottom Left") || corner.is("Bottom Right");
		if (bottom) return screenHeight - height - 6;
		return corner.is("Top Left") && ModuleManager.get(Watermark.class).isEnabled() ? 28 : 6;
	}

	@Override
	public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
		List<String[]> lines = lines(mc);
		if (lines.isEmpty()) return;
		int lineH = 11;
		int w = widthOf(lines);
		int h = lines.size() * lineH + 6;
		int x = hudX(defaultX(w, g.guiWidth()), g.guiWidth(), mc);
		int y = hudY(defaultY(h, g.guiHeight()), g.guiHeight(), mc);

		Render2D.roundRect(g, x, y, w, h, 3, 0xEB0B0714);
		Render2D.rect(g, x, y + 3, 2, h - 6, Theme.accent());

		int ty = y + 4;
		for (String[] l : lines) {
			Render2D.text(g, l[0], x + 8, ty, Theme.TEXT_DIM, false);
			Render2D.text(g, l[1], x + 8 + Render2D.textWidth(l[0]) + 6, ty, Theme.TEXT);
			ty += lineH;
		}
	}

	private static int currentPing(Minecraft mc) {
		ClientPacketListener connection = mc.getConnection();
		if (connection == null || mc.player == null) return 0;
		PlayerInfo info = connection.getPlayerInfo(mc.player.getUUID());
		return info == null ? 0 : info.getLatency();
	}
}
