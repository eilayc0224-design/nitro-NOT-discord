package dev.nitro;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    // PvP
    public boolean spearHold = false;
    public boolean toggleSprint = true;
    public boolean targetInfo = true;
    public boolean cooldownBar = true;
    public boolean lowHealthWarn = true;
    public boolean itemCounter = true;
    // HUD
    public boolean fps = true;
    public boolean cps = true;
    public boolean ping = true;
    public boolean coords = true;
    public boolean keystrokes = true;
    public boolean armor = true;
    public boolean clock = false;
    // Performance (saved vanilla values are restored when switched off)
    public boolean lowParticles = false;
    public boolean noShadows = false;
    public boolean noClouds = false;
    public boolean shortEntities = false;
    public boolean noDistortion = false;
    public boolean noBobbing = false;
    public String oldParticles, oldClouds;
    public Boolean oldShadows, oldBobbing;
    public Double oldEntityDistance, oldDistortion;
    // Style
    public boolean fullbright = false;
    public boolean rainbow = true;
    public int accent = 0;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("nitropvp.json");
    }

    public static Config load() {
        try {
            if (Files.exists(path())) {
                Config c = GSON.fromJson(Files.readString(path()), Config.class);
                if (c != null) return c;
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[NitroPvP] Could not read config: " + e);
        }
        return new Config();
    }

    public void save() {
        try {
            Files.writeString(path(), GSON.toJson(this));
        } catch (IOException e) {
            System.err.println("[NitroPvP] Could not save config: " + e);
        }
    }
}
