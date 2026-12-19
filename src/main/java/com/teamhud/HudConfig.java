package com.teamhud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Settings, saved to config/teamhud.json. */
public class HudConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("teamhud.json");
    private static HudConfig instance = new HudConfig();

    public boolean enabled = true;
    /** Top-left corner of the HUD in GUI-scaled pixels. */
    public int x = 4;
    public int y = 4;
    public float scale = 1.0f;

    public boolean showCoords = true;
    public boolean showHealth = true;
    public boolean showDistance = true;
    public boolean showSelf = true;
    public boolean background = true;
    /** Include everyone on your vanilla scoreboard team. */
    public boolean useScoreboardTeam = true;
    /** Extra players to track by name (for servers without scoreboard teams). */
    public List<String> extraPlayers = new ArrayList<>();

    public static HudConfig get() {
        return instance;
    }

    public void resetPosition() {
        x = 4;
        y = 4;
        scale = 1.0f;
    }

    public static void load() {
        if (Files.exists(PATH)) {
            try (Reader r = Files.newBufferedReader(PATH)) {
                HudConfig loaded = GSON.fromJson(r, HudConfig.class);
                if (loaded != null) {
                    instance = loaded;
                }
            } catch (Exception e) {
                System.err.println("[TeamHUD] Could not read config, using defaults: " + e);
            }
        }
        if (instance.extraPlayers == null) {
            instance.extraPlayers = new ArrayList<>();
        }
        instance.scale = Math.max(0.5f, Math.min(3.0f, instance.scale));
        save();
    }

    public static void save() {
        try (Writer w = Files.newBufferedWriter(PATH)) {
            GSON.toJson(instance, w);
        } catch (IOException e) {
            System.err.println("[TeamHUD] Could not save config: " + e);
        }
    }
}
