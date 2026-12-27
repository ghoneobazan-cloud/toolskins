package com.toolskins.client.config;

/** Звук конкретного скина. AUTO: кирки звенят, буры гудят. */
public enum SoundMode {
	AUTO, AMETHYST, SWEEP, HUM, OFF;

	private static final SoundMode[] VALUES = values();

	public SoundMode next() {
		return VALUES[(ordinal() + 1) % VALUES.length];
	}
}
