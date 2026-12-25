// src/client/java/com/toolskins/client/config/HandTransform.java
package com.toolskins.client.config;

/** Положение предмета в одной руке. x: плюс = дальше от центра экрана. */
public final class HandTransform {
    public float scale = 1.0f;
    public float x;
    public float y;
    public float z;
    /** Поворот по Z в градусах. */
    public float rotation;

    public void set(float scale, float x, float y, float z, float rotation) {
        this.scale = clamp(scale, 0.3f, 1.8f);
        this.x = clamp(x, -1.0f, 1.0f);
        this.y = clamp(y, -1.0f, 1.0f);
        this.z = clamp(z, -1.0f, 1.0f);
        this.rotation = clamp(rotation, -180.0f, 180.0f);
    }

    private static float clamp(float value, float min, float max) {
        if (Float.isNaN(value)) {
            return Math.max(min, 0.0f);
        }
        return Math.max(min, Math.min(max, value));
    }
}
