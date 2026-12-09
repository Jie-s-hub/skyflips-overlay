package com.skyflips.overlay;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persistent JSON configuration for SkyFlips Overlay (stored in config/skyflips-overlay.json).
 */
public final class OverlayConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("skyflips-overlay.json");

    public boolean enabled = true;
    public boolean hudEnabled = true;
    public long minProfit = 500_000L;
    public long maxBuyPrice = 0L;
    public String laneFilter = "";
    public String apiBaseUrl = "https://api.skyflips.site";

    private static volatile OverlayConfig instance = new OverlayConfig();

    public static OverlayConfig get() {
        return instance;
    }

    public static void load() {
        try {
            if (Files.exists(CONFIG_PATH)) {
                String raw = Files.readString(CONFIG_PATH, StandardCharsets.UTF_8);
                OverlayConfig loaded = GSON.fromJson(raw, OverlayConfig.class);
                if (loaded != null) {
                    if (loaded.apiBaseUrl == null || loaded.apiBaseUrl.isBlank()) {
                        loaded.apiBaseUrl = "https://api.skyflips.site";
                    }
                    if (loaded.laneFilter == null) {
                        loaded.laneFilter = "";
                    }
                    instance = loaded;
                    return;
                }
            }
        } catch (Exception ignored) {
            // Fall back to defaults cleanly
        }
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(instance), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            // Ignore non-fatal disk write error
        }
    }
}
