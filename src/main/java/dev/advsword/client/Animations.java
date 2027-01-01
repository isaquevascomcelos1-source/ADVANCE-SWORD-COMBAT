package dev.advsword.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.advsword.Combat;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Estado de animacao por jogador e interpolacao dos quadros-chave. */
public final class Animations {
    private static final float ATTACH_TICKS = 11, DETACH_TICKS = 8;

    private record Key(float t, float[] pose) {}

    public static final class Swing {
        public final int index;
        public int age;
        Swing(int index) { this.index = index; }
    }

    public static final Map<Integer, Swing> SWINGS = new HashMap<>();
    private static final List<List<Key>> COMBOS = new ArrayList<>();

    public static final class Anim {
        public boolean attached;
        public float wallYaw;
        /** Ticks desde a ultima troca de estado. */
        public int age;
    }

    public static final Map<Integer, Anim> PLAYERS = new HashMap<>();
    private static final List<Key> ATTACH = new ArrayList<>(), DETACH = new ArrayList<>();

    private static JsonObject json(String name) {
        var stream = Animations.class.getResourceAsStream("/assets/advsword/animations/" + name);
        return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    static void load() {
        for (JsonElement combo : json("combos.json").getAsJsonArray("combos")) {
            List<Key> keys = new ArrayList<>();
            read(combo.getAsJsonArray(), keys);
            COMBOS.add(keys);
        }
        JsonObject root = json("wall_sword.json");
        read(root.getAsJsonArray("attach"), ATTACH);
        read(root.getAsJsonArray("detach"), DETACH);
    }

    private static void read(JsonArray keys, List<Key> out) {
        for (JsonElement e : keys) {
            JsonObject o = e.getAsJsonObject();
            JsonArray a = o.getAsJsonArray("pose");
            float[] pose = new float[a.size()];
            for (int i = 0; i < pose.length; i++) pose[i] = a.get(i).getAsFloat();
            out.add(new Key(o.get("t").getAsFloat(), pose));
        }
    }

    static void set(int id, boolean attached, float wallYaw) {
        Anim a = PLAYERS.get(id);
        if (a == null) {
            if (!attached) return;
            a = new Anim();
            PLAYERS.put(id, a);
        } else if (a.attached == attached) {
            a.wallYaw = wallYaw;
            return;
        }
        a.attached = attached;
        a.wallYaw = wallYaw;
        a.age = 0;
    }

    static void tick() {
        SWINGS.values().forEach(s -> s.age++);
        SWINGS.values().removeIf(s -> s.age >= Combat.SWING_TICKS);
        PLAYERS.values().forEach(a -> a.age++);
        PLAYERS.values().removeIf(a -> !a.attached && a.age > DETACH_TICKS);
    }

    /** Peso (0..1) da pose sobre a animacao original: entra e sai suavemente. */
    public static float weight(Anim a, float partial) {
        float p = a.age + partial;
        return a.attached ? smooth(p / 3F) : 1F - smooth((p / DETACH_TICKS - 0.6F) / 0.4F);
    }

    public static float[] pose(Anim a, float partial) {
        float t = (a.age + partial) / (a.attached ? ATTACH_TICKS : DETACH_TICKS);
        return sample(a.attached ? ATTACH : DETACH, t);
    }

    static void swing(int id, int index) {
        SWINGS.put(id, new Swing(Math.floorMod(index, COMBOS.size())));
    }

    public static float[] swingPose(Swing s, float partial) {
        return sample(COMBOS.get(s.index), (s.age + partial) / Combat.SWING_TICKS);
    }

    public static float swingWeight(Swing s, float partial) {
        float p = s.age + partial;
        return Math.min(smooth(p / 2F), smooth((Combat.SWING_TICKS - p) / 3F));
    }

    /** Catmull-Rom: o movimento passa pelos quadros sem parar em cada um. */
    private static float[] sample(List<Key> keys, float t) {
        t = Math.max(0F, Math.min(1F, t));
        int i = 0;
        while (i < keys.size() - 2 && t > keys.get(i + 1).t()) i++;
        Key from = keys.get(i), to = keys.get(i + 1);
        float[] p0 = keys.get(Math.max(0, i - 1)).pose(), p3 = keys.get(Math.min(keys.size() - 1, i + 2)).pose();
        float u = (t - from.t()) / (to.t() - from.t());
        float[] out = new float[to.pose().length];
        for (int n = 0; n < out.length; n++) {
            float a = from.pose()[n], b = to.pose()[n];
            out[n] = 0.5F * (2 * a + (b - p0[n]) * u + (2 * p0[n] - 5 * a + 4 * b - p3[n]) * u * u
                    + (3 * a - p0[n] - 3 * b + p3[n]) * u * u * u);
        }
        return out;
    }

    private static float smooth(float x) {
        x = Math.max(0F, Math.min(1F, x));
        return x * x * (3F - 2F * x);
    }
}
