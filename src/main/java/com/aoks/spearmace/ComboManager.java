package com.aoks.spearmace;

import com.aoks.spearmace.config.ComboConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

/**
 * Core combo state machine.
 *
 * States:
 *   IDLE            → waiting for a spear hit
 *   SWITCH_PENDING  → hit confirmed, counting down switchDelayTicks
 *   ATTACK_PENDING  → slot swapped to mace, counting down maceAttackDelayTicks
 *   RESTORE_PENDING → mace attack sent, counting down restore delay (5 ticks)
 *
 * Tick pump: called every client tick from the mod's ClientTickEvent.
 */
public class ComboManager {

    public enum State { IDLE, SWITCH_PENDING, ATTACK_PENDING, RESTORE_PENDING }

    private State state = State.IDLE;
    private int tickCounter = 0;
    private int cooldownRemaining = 0;

    /** The hotbar slot the spear was in when the combo started. */
    private int spearSlot = -1;
    /** The hotbar slot the mace is in (discovered at combo-start). */
    private int maceSlot  = -1;

    private final ComboConfig cfg;

    public ComboManager(ComboConfig cfg) {
        this.cfg = cfg;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Called by the mixin when a successful attack on a living entity is
    // confirmed by ClientPlayerInteractionManager#attackEntity returning without
    // short-circuiting (i.e., the packet was actually sent).
    // ─────────────────────────────────────────────────────────────────────────
    public void onSuccessfulSpearHit(Entity target) {
        if (!cfg.comboEnabled) return;
        if (cooldownRemaining > 0) return;
        if (state != State.IDLE) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player == null) return;

        // Confirm the held item is actually a trident
        ItemStack held = player.getMainHandStack();
        if (!held.isOf(Items.TRIDENT)) return;

        // Distance guard — cheap dot-product free check
        double dist = player.distanceTo(target);
        if (dist > cfg.maxTargetDistance) return;

        spearSlot = player.getInventory().selectedSlot;
        maceSlot  = findMaceSlot(player);
        if (maceSlot < 0) return; // no mace in hotbar, skip

        state = State.SWITCH_PENDING;
        tickCounter = cfg.switchDelayTicks;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Tick pump — advance the state machine each client tick.
    // ─────────────────────────────────────────────────────────────────────────
    public void tick() {
        if (cooldownRemaining > 0) cooldownRemaining--;

        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player == null) { reset(); return; }

        switch (state) {
            case IDLE -> { /* nothing */ }

            case SWITCH_PENDING -> {
                if (tickCounter > 0) { tickCounter--; return; }
                // Swap to mace slot
                player.getInventory().selectedSlot = maceSlot;
                // Tell server about the slot change
                mc.getNetworkHandler().getConnection().send(
                    new net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket(maceSlot)
                );
                state = State.ATTACK_PENDING;
                tickCounter = cfg.maceAttackDelayTicks;
            }

            case ATTACK_PENDING -> {
                if (tickCounter > 0) { tickCounter--; return; }
                // Fire mace attack via the interaction manager so all vanilla
                // hooks (cooldown, reach checks, etc.) still apply.
                Entity target = getNearestLivingEntity(player, cfg.maxTargetDistance);
                if (target != null) {
                    mc.interactionManager.attackEntity(player, target);
                    player.swingHand(Hand.MAIN_HAND);
                }
                cooldownRemaining = cfg.comboCooldownTicks;

                if (cfg.restoreSpear && spearSlot >= 0) {
                    state = State.RESTORE_PENDING;
                    tickCounter = 5; // fixed 5-tick restore delay
                } else {
                    reset();
                }
            }

            case RESTORE_PENDING -> {
                if (tickCounter > 0) { tickCounter--; return; }
                player.getInventory().selectedSlot = spearSlot;
                mc.getNetworkHandler().getConnection().send(
                    new net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket(spearSlot)
                );
                reset();
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────

    private void reset() {
        state       = State.IDLE;
        tickCounter = 0;
        spearSlot   = -1;
        maceSlot    = -1;
    }

    /** Scan hotbar (slots 0–8) for the first mace stack. Returns -1 if none. */
    private static int findMaceSlot(ClientPlayerEntity player) {
        for (int i = 0; i < 9; i++) {
            if (player.getInventory().getStack(i).isOf(Items.MACE)) return i;
        }
        return -1;
    }

    /**
     * Cheap nearest-entity scan limited to living entities within reach.
     * Uses the world's entity list — O(n) but n is small in render distance.
     */
    private static Entity getNearestLivingEntity(ClientPlayerEntity player, double maxDist) {
        Entity best  = null;
        double bestD = maxDist * maxDist; // compare squared to skip sqrt
        for (Entity e : player.getWorld().getEntities()) {
            if (e == player) continue;
            if (!(e instanceof net.minecraft.entity.LivingEntity)) continue;
            double d2 = player.squaredDistanceTo(e);
            if (d2 < bestD) { bestD = d2; best = e; }
        }
        return best;
    }

    public State getState()          { return state; }
    public int   getCooldown()       { return cooldownRemaining; }
    public ComboConfig getConfig()   { return cfg; }
}
