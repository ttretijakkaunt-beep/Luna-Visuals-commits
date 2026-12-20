package com.lunavisuals.client.util;

public final class Anim {
	private Anim() {
	}

	/** Плавное приближение к цели, не зависит от FPS. speed ~ 8..20. */
	public static float approach(float current, float target, float speed, float dt) {
		float k = 1f - (float) Math.exp(-speed * dt);
		float next = current + (target - current) * k;
		return Math.abs(target - next) < 0.001f ? target : next;
	}

	public static float easeOutCubic(float t) {
		t = Math.max(0f, Math.min(1f, t));
		float u = 1f - t;
		return 1f - u * u * u;
	}

	public static float easeInOutQuad(float t) {
		t = Math.max(0f, Math.min(1f, t));
		return t < 0.5f ? 2f * t * t : 1f - (float) Math.pow(-2f * t + 2f, 2) / 2f;
	}
}
