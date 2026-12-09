package com.skyflips.overlay;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import java.util.List;

/**
 * Compact, read-only corner Mini-HUD displaying connection status and top delayed flips.
 */
public final class OverlayHudRenderer {
    private static final int BG_TOP = 0xD90E0C17;
    private static final int BG_BOTTOM = 0xD909080E;
    private static final int BORDER_LIVE = 0xFF28D18C;
    private static final int BORDER_WARN = 0xFFF2B830;
    private static final int TEXT_GOLD = 0xFFFFD166;
    private static final int TEXT_PROFIT = 0xFF28D18C;
    private static final int TEXT_MUTED = 0xFFB8B5CC;

    private OverlayHudRenderer() {}

    public static void register() {
        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("skyflips_overlay", "hud"),
                (extractor, deltaTracker) -> render(extractor)
        );
    }

    public static void render(GuiGraphicsExtractor extractor) {
        OverlayConfig cfg = OverlayConfig.get();
        if (!cfg.enabled || !cfg.hudEnabled) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.font == null || client.getWindow() == null || client.screen != null) {
            return;
        }
        int guiW = client.getWindow().getGuiScaledWidth();
        if (guiW <= 0) {
            return;
        }

        Font font = client.font;
        boolean live = SkyFlipsOverlayClient.IS_SYNCED.get();
        List<OverlayFlip> flips = SkyFlipsOverlayClient.getFilteredFlips();

        String header = "SkyFlips Overlay · [K] Menu · " + (live ? "Live" : "Syncing");
        int maxW = font.width(header);

        int shown = Math.min(3, flips.size());
        String[] lines = new String[Math.max(1, shown)];
        if (shown == 0) {
            lines[0] = live ? "No delayed flips match filters" : "Fetching api.skyflips.site...";
            maxW = Math.max(maxW, font.width(lines[0]));
        } else {
            for (int i = 0; i < shown; i++) {
                OverlayFlip f = flips.get(i);
                String name = f.itemName().length() > 22 ? f.itemName().substring(0, 22) + ".." : f.itemName();
                lines[i] = String.format("%s · +%s (%s)",
                        name,
                        OverlayFlip.formatCoins(f.projectedProfit()),
                        f.lane().replace('_', ' '));
                maxW = Math.max(maxW, font.width(lines[i]));
            }
        }

        int boxW = Math.min(guiW - 12, maxW + 16);
        int boxH = 18 + (lines.length * 10);
        int x = 6;
        int y = 6;

        extractor.fillGradient(x, y, x + boxW, y + boxH, BG_TOP, BG_BOTTOM);
        int borderCol = live ? BORDER_LIVE : BORDER_WARN;
        extractor.fill(x, y, x + boxW, y + 1, borderCol);
        extractor.fill(x, y + boxH - 1, x + boxW, y + boxH, borderCol);
        extractor.fill(x, y, x + 1, y + boxH, borderCol);
        extractor.fill(x + boxW - 1, y, x + boxW, y + boxH, borderCol);

        extractor.text(font, header, x + 7, y + 4, TEXT_GOLD);
        for (int i = 0; i < lines.length; i++) {
            int col = flips.isEmpty() ? TEXT_MUTED : TEXT_PROFIT;
            extractor.text(font, lines[i], x + 7, y + 15 + (i * 10), col);
        }
    }
}
