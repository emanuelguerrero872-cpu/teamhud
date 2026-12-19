package com.teamhud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class TeamHudClient implements ClientModInitializer {
    public static final String MOD_ID = "teamhud";

    /** Set by /teamhud edit; consumed on the next client tick. */
    public static volatile boolean openEditorRequested = false;

    private static KeyBinding openEditorKey;

    @Override
    public void onInitializeClient() {
        HudConfig.load();

        openEditorKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.teamhud.edit",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_H,
                "category.teamhud"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean open = openEditorRequested;
            openEditorRequested = false;
            while (openEditorKey.wasPressed()) {
                open = true;
            }
            if (open && client.player != null && !(client.currentScreen instanceof HudEditScreen)) {
                client.setScreen(new HudEditScreen());
            }
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            HudConfig cfg = HudConfig.get();
            if (!cfg.enabled || mc.options.hudHidden || mc.player == null || mc.world == null) {
                return;
            }
            // The editor draws its own preview.
            if (mc.currentScreen instanceof HudEditScreen) {
                return;
            }
            TeamHudRenderer.Layout layout = TeamHudRenderer.layout(mc, false);
            if (layout.lines().isEmpty()) {
                return;
            }
            TeamHudRenderer.draw(context, mc, layout);
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                TeamHudCommands.register(dispatcher));
    }
}
