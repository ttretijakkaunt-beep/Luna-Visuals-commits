package com.lunavisuals.client.util;

/** Считает FPS и дельту кадра по вызовам из HUD (не зависит от внутренних API игры). */
public final class Fps {
	private static long lastFrame = System.nanoTime();
	private static long windowStart = System.nanoTime();
	private static int frames;
	private static int fps;
	private static float delta = 0.016f;

	private Fps() {
	}

	public static void frame() {
		long now = System.nanoTime();
		delta = Math.min(0.25f, (now - lastFrame) / 1_000_000_000f);
		lastFrame = now;
		frames++;
		if (now - windowStart >= 500_000_000L) {
			fps = Math.round(frames * 1_000_000_000f / (now - windowStart));
			frames = 0;
			windowStart = now;
		}
	}

	public static int get() {
		return fps;
	}

	/** Секунды с прошлого кадра. */
	public static float delta() {
		return delta;
	}
}
