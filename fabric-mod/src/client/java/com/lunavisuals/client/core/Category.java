package com.lunavisuals.client.core;

public enum Category {
	RENDER("Render"),
	HUD("HUD"),
	CLIENT("Client");

	private final String displayName;

	Category(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}
}
