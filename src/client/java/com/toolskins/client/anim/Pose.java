package com.toolskins.client.anim;

/** Поза модели. Один объект переиспользуется каждый кадр. Углы в градусах. */
public final class Pose {
	public float x, y, z, rx, ry, rz;
	/** Вращения без сглаживания: вокруг вертикали, длинной оси инструмента и нормали клинка. */
	public float spinY, spinLong, spinFlat;
	/** Сдвиг вдоль длинной оси (вибрация бура). */
	public float slide;
	/** true: spin* и slide берутся как есть, иначе плавно гаснут. */
	public boolean spinning;
	/** true: поза берётся без сглаживания (удар при копании не «съедается»). */
	public boolean direct;

	public void reset() {
		x = y = z = rx = ry = rz = 0f;
		spinY = spinLong = spinFlat = slide = 0f;
		spinning = false;
		direct = false;
	}

	/** Смешивание с нейтральной позой; углы сначала приводятся к -180..180. */
	public void weight(float w) {
		x *= w;
		y *= w;
		z *= w;
		rx = wrap(rx) * w;
		ry = wrap(ry) * w;
		rz = wrap(rz) * w;
		slide *= w;
	}

	private static float wrap(float a) {
		a %= 360f;
		if (a > 180f) a -= 360f;
		if (a < -180f) a += 360f;
		return a;
	}
}
