// src/client/java/com/toolskins/client/skin/SwingStyle.java
package com.toolskins.client.skin;

import net.minecraft.client.util.math.MatrixStack;
import org.joml.Quaternionf;

/**
 * Добавка поверх ванильного взмаха от первого лица. Только translate + один поворот.
 * Все стили при p = 1 возвращают предмет в исходное положение.
 */
public enum SwingStyle {
    CHOP, SLASH, THRUST, SPIN, WHIRL, SHAKE, UPPERCUT, DRILL, SWEEP, SLAM;

    private static final float PI = (float) Math.PI;
    private static final float RAD = PI / 180.0f;
    /** Общий буфер: вызывается только из потока рендера. */
    private static final Quaternionf ROTATION = new Quaternionf();

    /**
     * @param p    прогресс взмаха 0..1
     * @param side 1 для правой руки, -1 для левой
     * @param k    сила из настроек скина
     */
    public void apply(MatrixStack matrices, float p, int side, float k) {
        float bell = sin(p * PI);
        float fast = sin((float) Math.sqrt(p) * PI);
        float wave = sin(p * PI * 2);
        float x = 0, y = 0, z = 0, rx = 0, ry = 0, rz = 0;

        switch (this) {
            case CHOP -> {
                rx = -50 * k * fast;
                y = 0.08f * k * bell;
                z = -0.08f * k * bell;
            }
            case SLASH -> {
                rz = side * 65 * k * fast;
                ry = side * 30 * k * bell;
                x = -side * 0.18f * k * bell;
            }
            case THRUST -> {
                z = -0.55f * k * bell;
                y = 0.08f * k * bell;
                rx = -18 * k * bell;
            }
            case SPIN -> {
                // 720°: при добыче взмах перезапускается на середине, 360° сходится без рывка.
                rx = -720 * p;
                y = 0.18f * k * bell;
                z = -0.1f * k * bell;
            }
            case WHIRL -> {
                ry = side * 720 * p;
                rz = side * 20 * k * bell;
                y = 0.12f * k * bell;
            }
            case SHAKE -> {
                rx = -28 * k * fast;
                if (p > 0.25f) {
                    float decay = (1 - p) * k;
                    x = sin(p * PI * 16) * 0.09f * decay;
                    y = sin(p * PI * 13) * 0.07f * decay;
                    rz = sin(p * PI * 16) * 14 * decay;
                }
            }
            case UPPERCUT -> {
                y = -0.22f * k * wave;
                rx = -35 * k * wave;
            }
            case DRILL -> {
                rz = side * 1440 * p;
                z = -0.3f * k * bell;
                x = sin(p * PI * 20) * 0.015f * k;
            }
            case SWEEP -> {
                ry = side * 50 * k * wave;
                rz = -side * 35 * k * wave;
                x = side * 0.22f * k * wave;
                y = 0.05f * k * bell;
            }
            case SLAM -> {
                if (p < 0.4f) {
                    float lift = sin(p / 0.4f * PI / 2);
                    rx = 50 * k * lift;
                    y = 0.25f * k * lift;
                } else {
                    float fall = (p - 0.4f) / 0.6f;
                    float hit = sin(fall * PI);
                    rx = k * (50 * (1 - fall) - 80 * hit);
                    y = k * (0.25f * (1 - fall) - 0.15f * hit);
                    z = -0.2f * k * hit;
                }
            }
        }

        matrices.translate(x, y, z);
        matrices.multiply(ROTATION.rotationXYZ(rx * RAD, ry * RAD, rz * RAD));
    }

    private static float sin(float value) {
        return (float) Math.sin(value);
    }
}
