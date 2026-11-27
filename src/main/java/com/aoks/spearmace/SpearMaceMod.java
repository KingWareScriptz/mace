package com.aoks.spearmace;

import com.aoks.spearmace.config.ComboConfig;
import com.aoks.spearmace.gui.ComboScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/**
 * Spear → Mace Combo mod — client entrypoint.
 *
 * Registers:
 *  • L keybind  → open/close GUI (never triggers combo)
 *  • ClientTickEvent → advance ComboManager state machine each tick
 */
public class SpearMaceMod implements ClientModInitializer {

    private static SpearMaceMod INSTANCE;

    private ComboConfig  config;
    private ComboManager comboManager;
    private KeyBinding   guiKey;

    @Override
    public void onInitializeClient() {
        INSTANCE = this;

        // Load persisted config
        config       = ComboConfig.load();
        comboManager = new ComboManager(config);

        // Register L keybind (GUI open only — does NOT activate combo)
        guiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.spearmace.gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_L,
                "category.spearmace"
        ));

        // Tick pump: advance combo state machine + poll GUI keybind
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            comboManager.tick();

            // GUI toggle — only while in-game and no other screen is open
            while (guiKey.wasPressed()) {
                if (client.player != null) {
                    if (client.currentScreen instanceof ComboScreen) {
                        client.setScreen(null);
                    } else {
                        client.setScreen(new ComboScreen());
                    }
                }
            }
        });
    }

    public static SpearMaceMod getInstance() { return INSTANCE; }
    public ComboManager getComboManager()    { return comboManager; }
}
