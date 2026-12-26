package com.toolskins.client.config;

/**
 * AUTO: у каждого скина свой режим. ON/OFF: принудительно ванильный блеск вкл/выкл.
 * Остальные значения включают выбранный перелив для всех скинов.
 */
public enum GlintMode {
	AUTO, ON, OFF, PULSE, RAINBOW_FLOW, FIRE_EMBER, FROST_SHIMMER;

	public GlintMode next() {
		return values()[(ordinal() + 1) % values().length];
	}

	public boolean isAura() {
		return ordinal() >= PULSE.ordinal();
	}
}
