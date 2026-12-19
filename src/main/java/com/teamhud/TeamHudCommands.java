package com.teamhud;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.command.CommandSource;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

/** /teamhud edit | toggle | add &lt;name&gt; | remove &lt;name&gt; | list */
public final class TeamHudCommands {
    private TeamHudCommands() {}

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(literal("teamhud")
                .then(literal("edit").executes(ctx -> {
                    // The chat screen closes right after a command runs, so open the editor on the next tick.
                    TeamHudClient.openEditorRequested = true;
                    return 1;
                }))
                .then(literal("toggle").executes(ctx -> {
                    HudConfig cfg = HudConfig.get();
                    cfg.enabled = !cfg.enabled;
                    HudConfig.save();
                    ctx.getSource().sendFeedback(Text.literal("Team HUD " + (cfg.enabled ? "enabled" : "disabled")));
                    return 1;
                }))
                .then(literal("add").then(argument("player", StringArgumentType.word())
                        .suggests((ctx, builder) -> suggestOnline(ctx.getSource(), builder))
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "player");
                            List<String> list = HudConfig.get().extraPlayers;
                            if (list.stream().noneMatch(n -> n.equalsIgnoreCase(name))) {
                                list.add(name);
                                HudConfig.save();
                            }
                            ctx.getSource().sendFeedback(Text.literal("Tracking " + name));
                            return 1;
                        })))
                .then(literal("remove").then(argument("player", StringArgumentType.word())
                        .suggests((ctx, builder) -> CommandSource.suggestMatching(
                                new ArrayList<>(HudConfig.get().extraPlayers), builder))
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "player");
                            boolean removed = HudConfig.get().extraPlayers.removeIf(n -> n.equalsIgnoreCase(name));
                            HudConfig.save();
                            ctx.getSource().sendFeedback(Text.literal(removed ? "Stopped tracking " + name : name + " was not in your list"));
                            return 1;
                        })))
                .then(literal("list").executes(ctx -> {
                    List<String> list = HudConfig.get().extraPlayers;
                    ctx.getSource().sendFeedback(Text.literal(list.isEmpty()
                            ? "No extra players tracked (scoreboard team members are always included when enabled)."
                            : "Extra tracked players: " + String.join(", ", list)));
                    return 1;
                })));
    }

    private static CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggestOnline(
            FabricClientCommandSource source, SuggestionsBuilder builder) {
        List<String> names = new ArrayList<>();
        ClientPlayNetworkHandler handler = source.getClient().getNetworkHandler();
        if (handler != null) {
            for (PlayerListEntry entry : handler.getPlayerList()) {
                names.add(entry.getProfile().getName());
            }
        }
        return CommandSource.suggestMatching(names, builder);
    }
}
