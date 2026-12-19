package dev.luna.visuals.modules;

import dev.luna.visuals.core.Category;
import dev.luna.visuals.core.Module;
import dev.luna.visuals.core.ModuleManager;
import dev.luna.visuals.settings.BooleanSetting;
import dev.luna.visuals.settings.ModeSetting;
import dev.luna.visuals.util.Fps;
import dev.luna.visuals.util.Render2D;
import dev.luna.visuals.util.Theme;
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
		super("Info", "FPS, ping, coordinates and time", Category.HUD);
	}

	@Override
	public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
		if (mc.player == null) return;

		List<String[]> lines = new ArrayList<>();
		if (fps.isOn()) lines.add(new String[]{"FPS", Integer.toString(Fps.get())});
		if (ping.isOn()) lines.add(new String[]{"Ping", currentPing(mc) + " ms"});
		if (coords.isOn()) {
			lines.add(new String[]{"XYZ", String.format(Locale.ROOT, "%.1f  %.1f  %.1f",
					mc.player.getX(), mc.player.getY(), mc.player.getZ())});
		}
		if (time.isOn()) lines.add(new String[]{"Time", LocalTime.now().format(TIME)});
		if (lines.isEmpty()) return;

		int lineH = 11;
		int w = 0;
		for (String[] l : lines) {
			w = Math.max(w, Render2D.textWidth(l[0]) + 6 + Render2D.textWidth(l[1]));
		}
		w += 14;
		int h = lines.size() * lineH + 6;

		boolean right = corner.is("Top Right") || corner.is("Bottom Right");
		boolean bottom = corner.is("Bottom Left") || corner.is("Bottom Right");

		int x = right ? g.guiWidth() - w - 6 : 6;
		int y;
		if (bottom) {
			y = g.guiHeight() - h - 6;
		} else {
			y = 6;
			// Под ватермаркой, чтобы не наезжать.
			if (!right && ModuleManager.get(Watermark.class).isEnabled()) y = 28;
		}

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
