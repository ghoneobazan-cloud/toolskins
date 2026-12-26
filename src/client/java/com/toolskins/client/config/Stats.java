package com.toolskins.client.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;

/** Счётчики в стиле StatTrak по id скина: [0] блоки, [1] удары. */
public final class Stats {
    private static final Map<String, long[]> DATA = new HashMap<>();
    private static boolean dirty;
    private static int ticks;

    private Stats() {
    }

    public static void addBlock(String id) { add(id, 0); }

    public static void addHit(String id) { add(id, 1); }

    private static void add(String id, int index) {
        long[] v = DATA.get(id);
        if (v == null) DATA.put(id, v = new long[2]);
        v[index]++;
        dirty = true;
    }

    public static long get(String id, int index) {
        long[] v = DATA.get(id);
        return v == null ? 0L : v[index];
    }

    /** Раз в тик: сбрасывает изменения на диск не чаще раза в 30 секунд. */
    public static void tick() {
        if (++ticks >= 600) {
            ticks = 0;
            flush();
        }
    }

    public static void flush() {
        if (dirty) SkinConfig.save();
    }

    static void read(JsonObject json) {
        for (Map.Entry<String, JsonElement> e : json.entrySet()) {
            JsonArray a = e.getValue().getAsJsonArray();
            DATA.put(e.getKey(), new long[]{a.get(0).getAsLong(), a.get(1).getAsLong()});
        }
    }

    static JsonObject write() {
        dirty = false;
        JsonObject json = new JsonObject();
        for (Map.Entry<String, long[]> e : DATA.entrySet()) {
            JsonArray a = new JsonArray();
            a.add(e.getValue()[0]);
            a.add(e.getValue()[1]);
            json.add(e.getKey(), a);
        }
        return json;
    }
}
