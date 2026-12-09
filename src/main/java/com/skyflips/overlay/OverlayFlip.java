package com.skyflips.overlay;

import java.util.Locale;

/**
 * Immutable snapshot of a validated delayed flip received from the public SkyFlips feed.
 */
public record OverlayFlip(
        String auctionUuid,
        String itemName,
        String lane,
        long buyPrice,
        long estimatedResell,
        long projectedProfit,
        double marginPct,
        String confidence,
        int ageSeconds
) {
    /**
     * Format coin amounts compactly (e.g., 14.2M, 650K, 1.25B).
     */
    public static String formatCoins(long amount) {
        long abs = Math.abs(amount);
        String sign = amount < 0 ? "-" : "";
        if (abs >= 1_000_000_000L) {
            return String.format(Locale.US, "%s%.2fB", sign, abs / 1_000_000_000.0);
        }
        if (abs >= 1_000_000L) {
            return String.format(Locale.US, "%s%.1fM", sign, abs / 1_000_000.0);
        }
        if (abs >= 1_000L) {
            return String.format(Locale.US, "%s%.0fK", sign, abs / 1_000.0);
        }
        return sign + abs;
    }

    /**
     * Return a safe 32-char lowercase hex UUID or empty string if invalid.
     */
    public String safeAuctionUuid() {
        if (auctionUuid == null) {
            return "";
        }
        String cleaned = auctionUuid.replace("-", "").trim().toLowerCase(Locale.ROOT);
        if (cleaned.length() != 32) {
            return "";
        }
        for (int i = 0; i < cleaned.length(); i++) {
            char ch = cleaned.charAt(i);
            if (!((ch >= '0' && ch <= '9') || (ch >= 'a' && ch <= 'f'))) {
                return "";
            }
        }
        return cleaned;
    }
}
