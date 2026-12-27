package com.toolskins.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.toolskins.client.anim.ModelAxes;
import com.toolskins.client.anim.Pose;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;
import org.joml.Matrix3f;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.DataInputStream;
import java.io.InputStream;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 3D-превью в GUI без FBO и шейдеров: каждая грань модели проецируется программно
 * и рисуется обычным drawTexture с 2D-аффинной матрицей (ортографическая проекция).
 * Геометрия разбирается один раз при выборе скина; в draw() свои объекты не создаются.
 */
final class ModelPreview {
	private static final float RAD = 0.017453292f;
	private static final String[] FACES = {"north", "south", "west", "east", "up", "down"};
	// Для каждой грани: углы TL, TR, BL; цифра 1 = берём "to", 0 = "from" по x, y, z.
	private static final int[][] CORNERS = {
			{1, 1, 0, 0, 1, 0, 1, 0, 0},
			{0, 1, 1, 1, 1, 1, 0, 0, 1},
			{0, 1, 0, 0, 1, 1, 0, 0, 0},
			{1, 1, 1, 1, 1, 0, 1, 0, 1},
			{0, 1, 0, 1, 1, 0, 0, 1, 1},
			{0, 0, 1, 1, 0, 1, 0, 0, 0},
	};

	private static final class Face {
		final float[] points = new float[9];
		Identifier texture;
		int u, v, regionW, regionH, textureH;
	}

	private Face[] faces = new Face[0];
	private float radius = 1f;

	private float[] screen = new float[0];
	private float[] depth = new float[0];
	private float[] shade = new float[0];
	private int[] order = new int[0];

	private final Quaternionf poseRotation = new Quaternionf();
	private final Matrix3f view = new Matrix3f();
	private final Matrix3f full = new Matrix3f();
	private final Matrix3x2f affine = new Matrix3x2f();
	private final Vector3f point = new Vector3f();
	private final Vector3f offset = new Vector3f();

	private float[] axes = ModelAxes.of("");

	boolean isEmpty() {
		return faces.length == 0;
	}

	void load(Identifier itemModel) {
		faces = new Face[0];
		if (itemModel == null) return;
		axes = ModelAxes.of(itemModel.getPath());
		try {
			JsonObject definition = json(Identifier.of(itemModel.getNamespace(), "items/" + itemModel.getPath() + ".json"));
			if (definition == null) return;
			String modelName = modelName(definition.getAsJsonObject("model"));
			if (modelName != null) build(modelName);
		} catch (Exception e) {
			// Неподдерживаемая модель: RpgScreen нарисует плоскую иконку.
			faces = new Face[0];
		}
		screen = new float[faces.length * 6];
		depth = new float[faces.length];
		shade = new float[faces.length];
		order = new int[faces.length];
	}

	private static String modelName(JsonObject node) {
		while (node != null) {
			String type = node.get("type").getAsString();
			if (type.endsWith("model") && node.has("model") && node.get("model").isJsonPrimitive()) {
				return node.get("model").getAsString();
			}
			node = node.has("fallback") ? node.getAsJsonObject("fallback")
					: node.has("on_false") ? node.getAsJsonObject("on_false") : null;
		}
		return null;
	}

	private static JsonObject json(Identifier id) throws Exception {
		Optional<Resource> resource = MinecraftClient.getInstance().getResourceManager().getResource(id);
		if (resource.isEmpty()) return null;
		try (Reader reader = resource.get().getReader()) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private void build(String modelName) throws Exception {
		Map<String, String> textures = new HashMap<>();
		JsonArray elements = null;
		JsonObject display = null;
		String next = modelName;
		for (int depthLimit = 0; next != null && depthLimit < 8; depthLimit++) {
			Identifier id = Identifier.of(next);
			JsonObject model = json(Identifier.of(id.getNamespace(), "models/" + id.getPath() + ".json"));
			if (model == null) break;
			if (model.has("textures")) {
				for (Map.Entry<String, JsonElement> e : model.getAsJsonObject("textures").entrySet()) {
					if (e.getValue().isJsonPrimitive()) textures.putIfAbsent(e.getKey(), e.getValue().getAsString());
				}
			}
			if (elements == null && model.has("elements")) elements = model.getAsJsonArray("elements");
			if (display == null && model.has("display")) {
				JsonObject d = model.getAsJsonObject("display");
				if (d.has("firstperson_righthand")) display = d.getAsJsonObject("firstperson_righthand");
			}
			next = model.has("parent") ? model.get("parent").getAsString() : null;
		}
		if (elements == null) return;

		float[] rot = vector(display, "rotation", 0f);
		float[] scale = vector(display, "scale", 1f);
		Quaternionf displayRotation = new Quaternionf().rotationXYZ(rot[0] * RAD, rot[1] * RAD, rot[2] * RAD);
		Map<Identifier, Integer> heights = new HashMap<>();
		List<Face> result = new ArrayList<>();

		for (JsonElement entry : elements) {
			JsonObject element = entry.getAsJsonObject();
			float[] from = vector(element, "from", 0f);
			float[] to = vector(element, "to", 16f);
			JsonObject faceSet = element.getAsJsonObject("faces");
			for (int f = 0; f < FACES.length; f++) {
				if (!faceSet.has(FACES[f])) continue;
				JsonObject data = faceSet.getAsJsonObject(FACES[f]);
				String texture = resolve(textures, data.get("texture").getAsString());
				if (texture == null) continue;
				Identifier id = Identifier.of(texture);
				Face face = new Face();
				face.texture = Identifier.of(id.getNamespace(), "textures/" + id.getPath() + ".png");
				float[] uv = uv(data, f, from, to);
				face.u = Math.round(uv[0] * 16f);
				face.v = Math.round(uv[1] * 16f);
				face.regionW = Math.round((uv[2] - uv[0]) * 16f);
				face.regionH = Math.round((uv[3] - uv[1]) * 16f);
				if (face.regionW == 0 || face.regionH == 0) continue;
				face.textureH = heights.computeIfAbsent(face.texture, ModelPreview::textureHeight);

				Vector3f[] c = new Vector3f[4];
				for (int k = 0; k < 3; k++) {
					Vector3f v = new Vector3f(
							CORNERS[f][k * 3] == 1 ? to[0] : from[0],
							CORNERS[f][k * 3 + 1] == 1 ? to[1] : from[1],
							CORNERS[f][k * 3 + 2] == 1 ? to[2] : from[2]);
					if (element.has("rotation")) rotateElement(v, element.getAsJsonObject("rotation"));
					v.sub(8f, 8f, 8f).div(16f).mul(scale[0], scale[1], scale[2]).rotate(displayRotation);
					c[k] = v;
				}
				c[3] = new Vector3f(c[1]).add(c[2]).sub(c[0]);
				// поворот UV на 90/180/270: переставляем углы TL, TR, BL
				int turn = data.has("rotation") ? (data.get("rotation").getAsInt() / 90) & 3 : 0;
				int[][] map = {{0, 1, 2}, {1, 3, 0}, {3, 2, 1}, {2, 0, 3}};
				for (int k = 0; k < 3; k++) {
					Vector3f v = c[map[turn][k]];
					face.points[k * 3] = v.x;
					face.points[k * 3 + 1] = v.y;
					face.points[k * 3 + 2] = v.z;
				}
				result.add(face);
			}
		}
		center(result);
		faces = result.toArray(new Face[0]);
	}

	private void center(List<Face> list) {
		float[] min = {1e9f, 1e9f, 1e9f};
		float[] max = {-1e9f, -1e9f, -1e9f};
		for (Face face : list) {
			for (int i = 0; i < 9; i++) {
				min[i % 3] = Math.min(min[i % 3], face.points[i]);
				max[i % 3] = Math.max(max[i % 3], face.points[i]);
			}
		}
		float r = 0.01f;
		for (Face face : list) {
			for (int i = 0; i < 9; i += 3) {
				float sq = 0f;
				for (int a = 0; a < 3; a++) {
					face.points[i + a] -= (min[a] + max[a]) / 2f;
					sq += face.points[i + a] * face.points[i + a];
				}
				r = Math.max(r, (float) Math.sqrt(sq));
			}
		}
		radius = r;
	}

	private static float[] vector(JsonObject object, String key, float fallback) {
		float[] out = {fallback, fallback, fallback};
		if (object != null && object.has(key)) {
			JsonArray a = object.getAsJsonArray(key);
			for (int i = 0; i < 3; i++) out[i] = a.get(i).getAsFloat();
		}
		return out;
	}

	private static String resolve(Map<String, String> textures, String name) {
		for (int i = 0; i < 8 && name != null && name.startsWith("#"); i++) name = textures.get(name.substring(1));
		return name == null || name.startsWith("#") ? null : name;
	}

	private static float[] uv(JsonObject face, int f, float[] a, float[] b) {
		if (face.has("uv")) {
			JsonArray u = face.getAsJsonArray("uv");
			return new float[]{u.get(0).getAsFloat(), u.get(1).getAsFloat(), u.get(2).getAsFloat(), u.get(3).getAsFloat()};
		}
		return switch (f) {
			case 0 -> new float[]{16 - b[0], 16 - b[1], 16 - a[0], 16 - a[1]};
			case 1 -> new float[]{a[0], 16 - b[1], b[0], 16 - a[1]};
			case 2 -> new float[]{a[2], 16 - b[1], b[2], 16 - a[1]};
			case 3 -> new float[]{16 - b[2], 16 - b[1], 16 - a[2], 16 - a[1]};
			case 4 -> new float[]{a[0], a[2], b[0], b[2]};
			default -> new float[]{a[0], 16 - b[2], b[0], 16 - a[2]};
		};
	}

	private static void rotateElement(Vector3f v, JsonObject r) {
		float[] o = vector(r, "origin", 8f);
		v.sub(o[0], o[1], o[2]);
		if (r.has("axis")) {
			float angle = r.get("angle").getAsFloat() * RAD;
			switch (r.get("axis").getAsString()) {
				case "x" -> v.rotateX(angle);
				case "y" -> v.rotateY(angle);
				default -> v.rotateZ(angle);
			}
		} else {
			float x = r.has("x") ? r.get("x").getAsFloat() * RAD : 0f;
			float y = r.has("y") ? r.get("y").getAsFloat() * RAD : 0f;
			float z = r.has("z") ? r.get("z").getAsFloat() * RAD : 0f;
			v.rotate(new Quaternionf().rotationZYX(z, y, x));
		}
		v.add(o[0], o[1], o[2]);
	}

	/** Высота текстуры в виртуальных единицах (ширина = 256): учитывает ленты анимации. */
	private static int textureHeight(Identifier id) {
		try {
			Optional<Resource> resource = MinecraftClient.getInstance().getResourceManager().getResource(id);
			if (resource.isPresent()) {
				try (InputStream in = resource.get().getInputStream(); DataInputStream data = new DataInputStream(in)) {
					data.skipNBytes(16);
					int w = data.readInt();
					int h = data.readInt();
					if (w > 0 && h > w && h % w == 0) return 256 * (h / w);
				}
			}
		} catch (Exception ignored) {
			// берём квадратную текстуру
		}
		return 256;
	}

	/** tint: цвет перелива ARGB. yaw/pitch: вид камеры в градусах. */
	void draw(DrawContext context, float cx, float cy, float size, float yaw, float pitch, Pose pose, int tint) {
		float unit = size / (radius * 2f);
		view.rotationX(pitch * RAD).rotateY(yaw * RAD);
		poseRotation.rotationYXZ((pose.ry + pose.spinY) * RAD, pose.rx * RAD, pose.rz * RAD);
		if (pose.spinLong != 0f) poseRotation.rotateAxis(pose.spinLong * RAD, axes[0], axes[1], axes[2]);
		if (pose.spinFlat != 0f) poseRotation.rotateAxis(pose.spinFlat * RAD, axes[3], axes[4], axes[5]);
		full.set(view).rotate(poseRotation);
		offset.set(pose.x + pose.slide * axes[0], pose.y + pose.slide * axes[1], pose.z + pose.slide * axes[2]).mul(view);

		int visible = 0;
		for (int i = 0; i < faces.length; i++) {
			Face face = faces[i];
			for (int k = 0; k < 3; k++) {
				point.set(face.points[k * 3], face.points[k * 3 + 1], face.points[k * 3 + 2]).mul(full).add(offset);
				screen[i * 6 + k * 2] = cx + point.x * unit;
				screen[i * 6 + k * 2 + 1] = cy - point.y * unit;
			}
			int s = i * 6;
			float ax = screen[s + 2] - screen[s];
			float ay = screen[s + 3] - screen[s + 1];
			float bx = screen[s + 4] - screen[s];
			float by = screen[s + 5] - screen[s + 1];
			float area = ax * by - ay * bx;
			if (area <= 0.01f) continue; // задняя грань
			// центр параллелограмма лежит между TR и BL
			point.set(face.points[3] + face.points[6], face.points[4] + face.points[7], face.points[5] + face.points[8])
					.mul(0.5f).mul(full);
			depth[i] = point.z;
			float nz = normalZ(face);
			shade[i] = 0.62f + 0.38f * Math.max(0f, nz);
			// сортировка вставками: сначала дальние
			int j = visible++;
			while (j > 0 && depth[order[j - 1]] > depth[i]) {
				order[j] = order[j - 1];
				j--;
			}
			order[j] = i;
		}

		Matrix3x2fStack matrices = context.getMatrices();
		for (int n = 0; n < visible; n++) {
			int i = order[n];
			Face face = faces[i];
			int s = i * 6;
			affine.set((screen[s + 2] - screen[s]) / 16f, (screen[s + 3] - screen[s + 1]) / 16f,
					(screen[s + 4] - screen[s]) / 16f, (screen[s + 5] - screen[s + 1]) / 16f,
					screen[s], screen[s + 1]);
			matrices.pushMatrix();
			matrices.mul(affine);
			context.drawTexture(RenderPipelines.GUI_TEXTURED, face.texture, 0, 0, face.u, face.v, 16, 16,
					face.regionW, face.regionH, 256, face.textureH, multiply(tint, shade[i]));
			matrices.popMatrix();
		}
	}

	private float normalZ(Face face) {
		float[] p = face.points;
		float ax = p[3] - p[0], ay = p[4] - p[1], az = p[5] - p[2];
		float bx = p[6] - p[0], by = p[7] - p[1], bz = p[8] - p[2];
		// нормаль наружу = BL-TL x TR-TL
		point.set(by * az - bz * ay, bz * ax - bx * az, bx * ay - by * ax);
		if (point.lengthSquared() == 0f) return 0f;
		return point.normalize().mul(full).z;
	}

	private static int multiply(int color, float f) {
		int r = (int) (((color >> 16) & 255) * f);
		int g = (int) (((color >> 8) & 255) * f);
		int b = (int) ((color & 255) * f);
		return 0xFF000000 | r << 16 | g << 8 | b;
	}
}
