package com.toolskins.client.config;

/** Эффект частиц конкретного скина. AUTO: родные частицы скина. */
public enum ParticleMode {
	AUTO, SPARKS, FLAME, ICE, RUNES, REDSTONE, OFF;

	private static final ParticleMode[] VALUES = values();

	public ParticleMode next() {
		return VALUES[(ordinal() + 1) % VALUES.length];
	}
}
