package dev.advsword;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** config/advsword.json. Em multiplayer, o arquivo do cliente vale para a fisica e o do servidor para a validacao. */
public final class Config {
    public boolean wallSwordEnabled = true;
    public int ticksPerDurability = 10;
    public boolean comboEnabled = true;
    public double wallJumpAway = 0.55;
    public double wallJumpUp = 0.55;

    // Velocidade final de descida (blocos/tick) e taxa de frenagem (0..1) por material.
    public double stoneSpeed = 0.10, stoneBrake = 0.08;
    public double woodSpeed = 0.06, woodBrake = 0.14;
    public double softSpeed = 0.18, softBrake = 0.10;
    public double iceSpeed = 0.35, iceBrake = 0.04;
    public double defaultSpeed = 0.12, defaultBrake = 0.09;

    public static final Config INSTANCE = load();

    private static Config load() {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        Path file = FabricLoader.getInstance().getConfigDir().resolve("advsword.json");
        try {
            if (Files.exists(file)) {
                Config c = gson.fromJson(Files.readString(file), Config.class);
                if (c != null) return c;
            }
            Config c = new Config();
            Files.writeString(file, gson.toJson(c));
            return c;
        } catch (IOException | RuntimeException e) {
            AdvSword.LOG.warn("Config invalida, usando padroes", e);
            return new Config();
        }
    }
}
