package com.aoks.spearmace.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.*;

/**
 * Persistent config for the Spear→Mace combo mod.
 * Saved to config/spearmace.json on change.
 */
public class ComboConfig {

    private static final Path CONFIG_PATH =
            FabricLoader.getInstance().getConfigDir().resolve("spearmace.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // ── fields ────────────────────────────────────────────────────────────────

    /** Master toggle. When false the combo never fires. */
    public boolean comboEnabled = true;

    /**
     * Ticks to wait before switching from spear to mace.
     * 0 = switch immediately on the same tick the hit is confirmed.
     * Range: 0–10
     */
    public int switchDelayTicks = 0;

    /**
     * Ticks to wait after switching before sending the mace attack.
     * 1 tick is the minimum useful value (gives the server a tick to process
     * the slot change before the attack packet).
     * Range: 1–20
     */
    public int maceAttackDelayTicks = 1;

    /**
     * Minimum ticks between combo activations to prevent repeat-fire from
     * splash damage / area hits.
     * Range: 5–40
     */
    public int comboCooldownTicks = 10;

    /**
     * Maximum distance (blocks) at which a target entity is considered valid.
     * Entities beyond this range are ignored even if the game reports a hit.
     * Range: 1.0–6.0
     */
    public float maxTargetDistance = 4.5f;

    /**
     * When true the mod tries to re-equip the spear after the mace attack.
     * Uses a fixed 5-tick delay after the mace swing.
     */
    public boolean restoreSpear = true;

    // ── I/O ──────────────────────────────────────────────────────────────────

    public static ComboConfig load() {
        if (Files.exists(CONFIG_PATH)) {
            try (Reader r = Files.newBufferedReader(CONFIG_PATH)) {
                ComboConfig cfg = GSON.fromJson(r, ComboConfig.class);
                return cfg != null ? cfg : new ComboConfig();
            } catch (IOException e) {
                return new ComboConfig();
            }
        }
        ComboConfig defaults = new ComboConfig();
        defaults.save();
        return defaults;
    }

    public void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer w = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(this, w);
            }
        } catch (IOException e) {
            // non-fatal — settings just won't persist
        }
    }
}
