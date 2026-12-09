package com.skyflips.overlay;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * 100% observational Flip Overlay Screen.
 * Displays live 5-lane delayed flips; runs /viewauction ONLY when the user explicitly clicks View.
 */
@Environment(EnvType.CLIENT)
public class OverlayFlipScreen extends Screen {
    private static final String[] LANES = {"", "floor", "upgraded_networth", "sold_comps", "pets", "god_roll"};
    private static final long[] PROFIT_STEPS = {0L, 500_000L, 2_000_000L, 10_000_000L};

    private List<OverlayFlip> displayedFlips = List.of();
    private int scrollOffset = 0;

    public OverlayFlipScreen() {
        super(Component.literal("SkyFlips Observational Overlay"));
    }

    @Override
    protected void init() {
        super.init();
        this.clearWidgets();

        OverlayConfig cfg = OverlayConfig.get();
        this.displayedFlips = SkyFlipsOverlayClient.getFilteredFlips();

        int panelW = Math.min(540, this.width - 24);
        int panelX = (this.width - panelW) / 2;

        // Top control row
        int ctrlY = 34;
        String laneLabel = cfg.laneFilter.isEmpty() ? "Lane: All" : "Lane: " + cfg.laneFilter;
        this.addRenderableWidget(Button.builder(Component.literal(laneLabel), b -> {
            cycleLane();
            this.rebuildWidgets();
        }).bounds(panelX, ctrlY, 130, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Min: +" + OverlayFlip.formatCoins(cfg.minProfit)),
                b -> {
                    cycleMinProfit();
                    this.rebuildWidgets();
                }).bounds(panelX + 136, ctrlY, 110, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("HUD: " + (cfg.hudEnabled ? "ON" : "OFF")),
                b -> {
                    cfg.hudEnabled = !cfg.hudEnabled;
                    OverlayConfig.save();
                    this.rebuildWidgets();
                }).bounds(panelX + 252, ctrlY, 85, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Refresh"),
                b -> SkyFlipsOverlayClient.fetchNowAsync(this::refreshOnClient))
                .bounds(panelX + 343, ctrlY, 80, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Close"),
                b -> this.onClose())
                .bounds(panelX + panelW - 70, ctrlY, 70, 20).build());

        // Flip rows with explicit manual "View" buttons (zero automation)
        int listTop = 66;
        int rowH = 24;
        int maxRows = Math.max(1, (this.height - listTop - 38) / rowH);
        int maxStart = Math.max(0, this.displayedFlips.size() - maxRows);
        if (this.scrollOffset > maxStart) {
            this.scrollOffset = maxStart;
        }

        int end = Math.min(this.displayedFlips.size(), this.scrollOffset + maxRows);
        for (int i = this.scrollOffset; i < end; i++) {
            final OverlayFlip flip = this.displayedFlips.get(i);
            int rowY = listTop + ((i - this.scrollOffset) * rowH);
            String safeUuid = flip.safeAuctionUuid();
            Button viewBtn = Button.builder(Component.literal("View AH"), b -> {
                if (!safeUuid.isEmpty() && this.minecraft != null && this.minecraft.getConnection() != null) {
                    this.minecraft.getConnection().sendCommand("viewauction " + safeUuid);
                    this.onClose();
                }
            }).bounds(panelX + panelW - 76, rowY + 2, 70, 18).build();
            viewBtn.active = !safeUuid.isEmpty();
            this.addRenderableWidget(viewBtn);
        }
    }

    private void refreshOnClient() {
        if (this.minecraft != null) {
            this.minecraft.execute(this::rebuildWidgets);
        }
    }

    private static void cycleLane() {
        OverlayConfig cfg = OverlayConfig.get();
        int idx = 0;
        for (int i = 0; i < LANES.length; i++) {
            if (LANES[i].equalsIgnoreCase(cfg.laneFilter)) {
                idx = (i + 1) % LANES.length;
                break;
            }
        }
        cfg.laneFilter = LANES[idx];
        OverlayConfig.save();
    }

    private static void cycleMinProfit() {
        OverlayConfig cfg = OverlayConfig.get();
        int idx = 0;
        for (int i = 0; i < PROFIT_STEPS.length; i++) {
            if (PROFIT_STEPS[i] == cfg.minProfit) {
                idx = (i + 1) % PROFIT_STEPS.length;
                break;
            }
        }
        cfg.minProfit = PROFIT_STEPS[idx];
        OverlayConfig.save();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (verticalAmount < 0 && this.scrollOffset + 1 < this.displayedFlips.size()) {
            this.scrollOffset++;
            this.rebuildWidgets();
            return true;
        }
        if (verticalAmount > 0 && this.scrollOffset > 0) {
            this.scrollOffset--;
            this.rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float delta) {
        this.extractTransparentBackground(extractor);

        int panelW = Math.min(540, this.width - 24);
        int panelX = (this.width - panelW) / 2;
        int panelH = this.height - 20;

        extractor.fillGradient(panelX - 6, 8, panelX + panelW + 6, 8 + panelH, 0xE6111019, 0xE609080E);
        extractor.fill(panelX - 6, 8, panelX + panelW + 6, 9, 0xFFF2B830);
        extractor.fill(panelX - 6, 8 + panelH - 1, panelX + panelW + 6, 8 + panelH, 0xFF342F4E);

        String titleStr = "SkyFlips Overlay (Observational · Public 20s Feed · Zero Macros)";
        extractor.text(this.font, titleStr, panelX, 16, 0xFFFFD166);

        int listTop = 66;
        int rowH = 24;
        int maxRows = Math.max(1, (this.height - listTop - 38) / rowH);
        int end = Math.min(this.displayedFlips.size(), this.scrollOffset + maxRows);

        if (this.displayedFlips.isEmpty()) {
            extractor.text(this.font, "No delayed flips match filters. Wait ~10s or lower Min Profit.", panelX + 6, listTop + 14, 0xFFB8B5CC);
        } else {
            for (int i = this.scrollOffset; i < end; i++) {
                OverlayFlip f = this.displayedFlips.get(i);
                int rowY = listTop + ((i - this.scrollOffset) * rowH);
                int bg = (i % 2 == 0) ? 0x66181624 : 0x44100E18;
                extractor.fill(panelX, rowY, panelX + panelW, rowY + rowH - 2, bg);

                String name = f.itemName().length() > 28 ? f.itemName().substring(0, 28) + ".." : f.itemName();
                String line = String.format("%s  |  Buy %s -> %s  |  +%s (%.1f%%)  [%s]",
                        name,
                        OverlayFlip.formatCoins(f.buyPrice()),
                        OverlayFlip.formatCoins(f.estimatedResell()),
                        OverlayFlip.formatCoins(f.projectedProfit()),
                        f.marginPct(),
                        f.lane());
                extractor.text(this.font, line, panelX + 6, rowY + 7, 0xFF28D18C);
            }
        }

        String footer = "100% ToS-Safe Read-Only Overlay | Instant Day-1 Zero-Ad Key: skyflips.site/get-key.html";
        extractor.text(this.font, footer, panelX, this.height - 20, 0xFF84809C);

        super.extractRenderState(extractor, mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
