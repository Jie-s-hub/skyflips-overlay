# SkyFlips Overlay (Observational Edition · Fabric 26.1.2)

A **100% observational, open-source** Hypixel SkyBlock Auction House flip overlay and 5-lane valuation HUD for **Minecraft 26.1.2 (Fabric, Java 25)**.

> **Hypixel ToS & Anti-Cheat Safe:** This standalone edition contains **zero macros, zero auto-buy, zero auto-inspect, zero automated clicks, and zero Microsoft OAuth / credential access**. Pressing `[K]` opens a read-only market table where you can inspect prices and explicitly click **View** to run `/viewauction <uuid>` yourself.

## Features
- **Zero Key Required Out of the Box:** Connects read-only to the public delayed SkyFlips feed (`https://api.skyflips.site/api/v1/public/recent-flips`) every 10 seconds.
- **5-Lane Valuation Tags:** Clean Floor BIN, Upgraded Networth, Sold Comps (`p25`), Pet Brackets, and Kuudra God Rolls.
- **Compact Toggleable Corner HUD:** Displays live connection status and top delayed flip profit while playing (`OverlayHudRenderer`).
- **Purse & Min-Profit Filters:** Filter flips in-screen by lane and minimum net profit (`OverlayConfig`, persisted in `config/skyflips-overlay.json`).
- **Manual Only `/viewauction` Button:** Only sends `/viewauction <uuid>` when the player explicitly clicks a row's **View** button.

## Requirements
- **Minecraft:** `26.1.2`
- **Mod Loader:** Fabric Loader `>=0.18.0`
- **Dependencies:** Fabric API (`0.155.3+26.1.2` or compatible `26.1.2` release), Java `>=25`

## Controls & Companion Web Feed
- **`K`** — Open the SkyFlips Overlay Screen
- **`HUD On/Off`** button inside the screen — Toggle the corner Mini-HUD
- **Live Browser Feed (No Download):** Inspect the past 1 hour of live SkyBlock AH flips and hover any item for a full 5-lane + AH tax profit breakdown at [https://skyflips.site/live-flips.html](https://skyflips.site/live-flips.html).

## Verification & Checksum (`v1.3.0`)
- **Artifact:** `SkyFlips-Overlay-1.3.0.jar`
- **SHA-256:** `5b457f933d3bce4c4bbacfed9ebefa84bb8ff929c9aead739258d2dbf91c20b5`
- **License:** MIT ([LICENSE](LICENSE))

## Build from Source
1. Ensure **Java 25** is installed.
2. Place your mapped/compiled Minecraft `26.1.2` and `fabric-api` client dependency `.jar`s in `libs/` (or build directly inside the monorepo where `../client-mod/libs` is present).
3. Run Gradle:
   ```bash
   ./gradlew build
   ```
   Output JAR: `build/libs/SkyFlips-Overlay-1.3.0.jar`
