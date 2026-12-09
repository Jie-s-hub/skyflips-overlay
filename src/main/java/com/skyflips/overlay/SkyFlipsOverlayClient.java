package com.skyflips.overlay;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Main entrypoint for SkyFlips Overlay (100% observational, read-only public feed client).
 */
@Environment(EnvType.CLIENT)
public class SkyFlipsOverlayClient implements ClientModInitializer {
    public static final String MOD_ID = "skyflips_overlay";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final CopyOnWriteArrayList<OverlayFlip> ACTIVE_FLIPS = new CopyOnWriteArrayList<>();
    public static final AtomicBoolean IS_SYNCED = new AtomicBoolean(false);

    private static KeyMapping openOverlayKey;
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .build();
    private static final ScheduledExecutorService POLLER = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "skyflips-overlay-poller");
        t.setDaemon(true);
        return t;
    });

    @Override
    public void onInitializeClient() {
        LOGGER.info("[SkyFlips Overlay] Initializing clean observational overlay mod...");
        OverlayConfig.load();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main")
        );
        openOverlayKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.skyflips_overlay.open",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                category
        ));

        OverlayHudRenderer.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openOverlayKey.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(new OverlayFlipScreen());
                }
            }
        });

        POLLER.scheduleAtFixedRate(() -> fetchNow(null), 1L, 10L, TimeUnit.SECONDS);

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> POLLER.shutdownNow());
    }

    public static List<OverlayFlip> getFilteredFlips() {
        OverlayConfig cfg = OverlayConfig.get();
        List<OverlayFlip> out = new ArrayList<>();
        for (OverlayFlip flip : ACTIVE_FLIPS) {
            if (flip.projectedProfit() < cfg.minProfit) {
                continue;
            }
            if (cfg.maxBuyPrice > 0 && flip.buyPrice() > cfg.maxBuyPrice) {
                continue;
            }
            if (!cfg.laneFilter.isEmpty() && !flip.lane().equalsIgnoreCase(cfg.laneFilter)) {
                continue;
            }
            out.add(flip);
        }
        return out;
    }

    public static void fetchNowAsync(Runnable onDone) {
        POLLER.execute(() -> fetchNow(onDone));
    }

    private static void fetchNow(Runnable onDone) {
        OverlayConfig cfg = OverlayConfig.get();
        if (!cfg.enabled) {
            return;
        }
        try {
            String base = cfg.apiBaseUrl.endsWith("/")
                    ? cfg.apiBaseUrl.substring(0, cfg.apiBaseUrl.length() - 1)
                    : cfg.apiBaseUrl;
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(base + "/api/v1/public/recent-flips?limit=30"))
                    .timeout(Duration.ofSeconds(5))
                    .header("Accept", "application/json")
                    .GET()
                    .build();

            HttpResponse<String> resp = HTTP_CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200 || resp.body() == null || resp.body().isBlank()) {
                IS_SYNCED.set(false);
                return;
            }

            JsonObject root = JsonParser.parseString(resp.body()).getAsJsonObject();
            JsonArray arr = root.has("flips") && root.get("flips").isJsonArray()
                    ? root.getAsJsonArray("flips")
                    : new JsonArray();

            List<OverlayFlip> parsed = new ArrayList<>(arr.size());
            for (JsonElement el : arr) {
                if (!el.isJsonObject()) continue;
                JsonObject obj = el.getAsJsonObject();
                parsed.add(new OverlayFlip(
                        getStr(obj, "auction_uuid", ""),
                        getStr(obj, "item_name", "Unknown Item"),
                        getStr(obj, "lane", "floor"),
                        getLong(obj, "buy_price", 0L),
                        getLong(obj, "estimated_resell", 0L),
                        getLong(obj, "projected_profit", 0L),
                        getDouble(obj, "margin_pct", 0.0),
                        getStr(obj, "confidence", "MEDIUM"),
                        (int) getLong(obj, "age_seconds", 20L)
                ));
            }
            ACTIVE_FLIPS.clear();
            ACTIVE_FLIPS.addAll(parsed);
            IS_SYNCED.set(true);
            if (onDone != null) {
                onDone.run();
            }
        } catch (Exception exc) {
            IS_SYNCED.set(false);
            LOGGER.debug("[SkyFlips Overlay] Public feed poll error: {}", exc.getMessage());
        }
    }

    private static String getStr(JsonObject obj, String key, String fallback) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsString() : fallback;
    }

    private static long getLong(JsonObject obj, String key, long fallback) {
        try {
            return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsLong() : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    private static double getDouble(JsonObject obj, String key, double fallback) {
        try {
            return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsDouble() : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }
}
