package com.toolskins.client.anim;

/** Поза модели. Один объект переиспользуется каждый кадр. Углы в градусах. */
public final class Pose {
	public float x, y, z, rx, ry, rz;

	public void reset() {
		x = y = z = rx = ry = rz = 0f;
	}

	/** Смешивание с нейтральной позой; углы сначала приводятся к -180..180. */
	public void weight(float w) {
		x *= w;
		y *= w;
		z *= w;
		rx = wrap(rx) * w;
		ry = wrap(ry) * w;
		rz = wrap(rz) * w;
	}

	private static float wrap(float a) {
		a %= 360f;
		if (a > 180f) a -= 360f;
		if (a < -180f) a += 360f;
		return a;
	}
}
