package com.aoks.spearmace.gui;

import com.aoks.spearmace.ComboManager;
import com.aoks.spearmace.SpearMaceMod;
import com.aoks.spearmace.config.ComboConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

/**
 * GUI screen opened with L.
 * Does NOT trigger the combo — purely settings.
 *
 * Layout (all widgets centred horizontally):
 *   [Enable/Disable toggle]
 *   Switch delay    [slider 0–10 ticks]
 *   Mace delay      [slider 1–20 ticks]
 *   Combo cooldown  [slider 5–40 ticks]
 *   Max distance    [slider 1–6 blocks × 10 for precision]
 *   [Restore Spear toggle]
 *   [Close]
 */
public class ComboScreen extends Screen {

    private final ComboConfig cfg;
    private static final int W = 200;
    private static final int H = 20;

    public ComboScreen() {
        super(Text.literal("Spear → Mace Combo"));
        this.cfg = SpearMaceMod.getInstance().getComboManager().getConfig();
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int startY = height / 2 - 110;
        int gap = 26;

        // ── Enable toggle ─────────────────────────────────────────────────
        addDrawableChild(ButtonWidget.builder(
                enableLabel(),
                btn -> { cfg.comboEnabled = !cfg.comboEnabled; btn.setMessage(enableLabel()); cfg.save(); }
        ).dimensions(cx - W / 2, startY, W, H).build());

        // ── Switch delay slider ───────────────────────────────────────────
        addDrawableChild(new IntSliderWidget(
                cx - W / 2, startY + gap,     W, H,
                "Switch Delay", 0, 10, cfg.switchDelayTicks,
                v -> { cfg.switchDelayTicks = v; cfg.save(); }
        ));

        // ── Mace attack delay slider ──────────────────────────────────────
        addDrawableChild(new IntSliderWidget(
                cx - W / 2, startY + gap * 2, W, H,
                "Mace Attack Delay", 1, 20, cfg.maceAttackDelayTicks,
                v -> { cfg.maceAttackDelayTicks = v; cfg.save(); }
        ));

        // ── Combo cooldown slider ─────────────────────────────────────────
        addDrawableChild(new IntSliderWidget(
                cx - W / 2, startY + gap * 3, W, H,
                "Combo Cooldown", 5, 40, cfg.comboCooldownTicks,
                v -> { cfg.comboCooldownTicks = v; cfg.save(); }
        ));

        // ── Max distance slider (×10, so 10–60 → 1.0–6.0) ────────────────
        addDrawableChild(new IntSliderWidget(
                cx - W / 2, startY + gap * 4, W, H,
                "Max Distance", 10, 60, Math.round(cfg.maxTargetDistance * 10),
                v -> { cfg.maxTargetDistance = v / 10f; cfg.save(); }
        ) {
            @Override
            protected String label() {
                return "Max Distance: " + String.format("%.1f", cfg.maxTargetDistance) + " blocks";
            }
        });

        // ── Restore spear toggle ──────────────────────────────────────────
        addDrawableChild(ButtonWidget.builder(
                restoreLabel(),
                btn -> { cfg.restoreSpear = !cfg.restoreSpear; btn.setMessage(restoreLabel()); cfg.save(); }
        ).dimensions(cx - W / 2, startY + gap * 5, W, H).build());

        // ── Close ─────────────────────────────────────────────────────────
        addDrawableChild(ButtonWidget.builder(
                Text.literal("Close"),
                btn -> close()
        ).dimensions(cx - W / 2, startY + gap * 6, W, H).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 130, 0xFFFFFF);
        super.render(ctx, mouseX, mouseY, delta);

        // Status line
        ComboManager mgr = SpearMaceMod.getInstance().getComboManager();
        String status = "State: " + mgr.getState() +
                (mgr.getCooldown() > 0 ? " | CD: " + mgr.getCooldown() : "");
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(status),
                width / 2, height / 2 + 90, 0xAAAAAA);
    }

    @Override
    public boolean shouldPause() { return false; } // keep game running

    private Text enableLabel() {
        return Text.literal("Combo: " + (cfg.comboEnabled ? "§aEnabled" : "§cDisabled"));
    }

    private Text restoreLabel() {
        return Text.literal("Restore Spear: " + (cfg.restoreSpear ? "§aYes" : "§cNo"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Integer slider widget with a callback
    // ─────────────────────────────────────────────────────────────────────────
    private static class IntSliderWidget extends SliderWidget {
        private final String name;
        private final int min;
        private final int max;
        private final java.util.function.IntConsumer onChange;

        IntSliderWidget(int x, int y, int width, int height,
                        String name, int min, int max, int initial,
                        java.util.function.IntConsumer onChange) {
            super(x, y, width, height, Text.empty(), (double)(initial - min) / (max - min));
            this.name     = name;
            this.min      = min;
            this.max      = max;
            this.onChange = onChange;
            updateMessage();
        }

        /** Override in anonymous subclass to customise the label string. */
        protected String label() {
            return name + ": " + currentValue() + " ticks";
        }

        private int currentValue() {
            return min + (int) Math.round(value * (max - min));
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal(label()));
        }

        @Override
        protected void applyValue() {
            onChange.accept(currentValue());
        }
    }
}
