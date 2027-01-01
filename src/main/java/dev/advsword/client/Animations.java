package dev.advsword.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Estado de animacao por jogador e interpolacao dos quadros-chave. */
public final class Animations {
    private static final float ATTACH_TICKS = 8, DETACH_TICKS = 7;

    private record Key(float t, float[] pose) {}

    public static final class Anim {
        public boolean attached;
        public float wallYaw;
        /** Ticks desde a ultima troca de estado. */
        public int age;
    }

    public static final Map<Integer, Anim> PLAYERS = new HashMap<>();
    private static final List<Key> ATTACH = new ArrayList<>(), DETACH = new ArrayList<>();

    static void load() {
        var stream = Animations.class.getResourceAsStream("/assets/advsword/animations/wall_sword.json");
        JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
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
        PLAYERS.values().forEach(a -> a.age++);
        PLAYERS.values().removeIf(a -> !a.attached && a.age > DETACH_TICKS);
    }

    /** Peso (0..1) da pose sobre a animacao original: entra e sai suavemente. */
    public static float weight(Anim a, float partial) {
        float p = a.age + partial;
        return a.attached ? smooth(p / 3F) : 1F - smooth((p / DETACH_TICKS - 0.6F) / 0.4F);
    }

    public static float[] pose(Anim a, float partial) {
        List<Key> keys = a.attached ? ATTACH : DETACH;
        float t = Math.min(1F, (a.age + partial) / (a.attached ? ATTACH_TICKS : DETACH_TICKS));
        Key from = keys.get(0), to = keys.get(keys.size() - 1);
        for (int i = 1; i < keys.size(); i++) {
            if (t <= keys.get(i).t()) { from = keys.get(i - 1); to = keys.get(i); break; }
            from = keys.get(i);
        }
        float k = to.t() > from.t() ? smooth((t - from.t()) / (to.t() - from.t())) : 1F;
        float[] out = new float[to.pose().length];
        for (int i = 0; i < out.length; i++) out[i] = from.pose()[i] + (to.pose()[i] - from.pose()[i]) * k;
        return out;
    }

    private static float smooth(float x) {
        x = Math.max(0F, Math.min(1F, x));
        return x * x * (3F - 2F * x);
    }
}
