// src/client/java/com/toolskins/client/config/GlintMode.java
package com.toolskins.client.config;

/** Переливание на инструментах со скином. */
public enum GlintMode {
    AUTO, ON, OFF;

    public GlintMode next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
