package com.teamhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class TeamHudRenderer {
    public static final int PAD = 3;
    public static final int LINE_HEIGHT = 10;

    private TeamHudRenderer() {}

    /** Lines to draw plus the unscaled size of the box. */
    public record Layout(List<Text> lines, int width, int height) {}

    public static Layout layout(MinecraftClient mc, boolean preview) {
        List<Text> lines = build(mc);
        if (lines.isEmpty() && preview) {
            lines = sampleLines();
        }
        int w = 0;
        for (Text t : lines) {
            w = Math.max(w, mc.textRenderer.getWidth(t));
        }
        int h = lines.size() * LINE_HEIGHT;
        return new Layout(lines, w + PAD * 2, h + PAD * 2 - 1);
    }

    /** Top-left of the box, clamped so it stays on screen. */
    public static int[] position(MinecraftClient mc, Layout layout) {
        HudConfig cfg = HudConfig.get();
        int maxX = Math.max(0, mc.getWindow().getScaledWidth() - Math.round(layout.width() * cfg.scale));
        int maxY = Math.max(0, mc.getWindow().getScaledHeight() - Math.round(layout.height() * cfg.scale));
        return new int[]{MathHelper.clamp(cfg.x, 0, maxX), MathHelper.clamp(cfg.y, 0, maxY)};
    }

    public static void draw(DrawContext ctx, MinecraftClient mc, Layout layout) {
        HudConfig cfg = HudConfig.get();
        int[] pos = position(mc, layout);
        MatrixStack matrices = ctx.getMatrices();
        matrices.push();
        matrices.translate(pos[0], pos[1], 0);
        matrices.scale(cfg.scale, cfg.scale, 1.0f);
        if (cfg.background) {
            ctx.fill(0, 0, layout.width(), layout.height(), 0x80000000);
        }
        int y = PAD;
        for (Text line : layout.lines()) {
            ctx.drawTextWithShadow(mc.textRenderer, line, PAD, y, 0xFFFFFFFF);
            y += LINE_HEIGHT;
        }
        matrices.pop();
    }

    private static List<Text> build(MinecraftClient mc) {
        List<Text> out = new ArrayList<>();
        ClientPlayerEntity me = mc.player;
        if (me == null || mc.world == null) {
            return out;
        }
        HudConfig cfg = HudConfig.get();

        Map<String, PlayerEntity> loaded = new HashMap<>();
        for (PlayerEntity p : mc.world.getPlayers()) {
            loaded.put(p.getGameProfile().getName().toLowerCase(Locale.ROOT), p);
        }

        String myName = me.getGameProfile().getName();
        if (cfg.showSelf) {
            out.add(line(me, me, myName));
        }

        // Ordered, de-duplicated list of names to show.
        Set<String> seen = new LinkedHashSet<>();
        List<String> names = new ArrayList<>();
        var myTeam = me.getScoreboardTeam();
        if (cfg.useScoreboardTeam && myTeam != null) {
            names.addAll(myTeam.getPlayerList());
        }
        names.addAll(cfg.extraPlayers);

        for (String name : names) {
            String key = name.toLowerCase(Locale.ROOT);
            if (key.equals(myName.toLowerCase(Locale.ROOT)) || !seen.add(key)) {
                continue;
            }
            PlayerEntity p = loaded.get(key);
            if (p != null) {
                out.add(line(me, p, p.getGameProfile().getName()));
            } else {
                out.add(Text.literal(name).formatted(Formatting.WHITE)
                        .append(Text.literal("  out of range").formatted(Formatting.DARK_GRAY)));
            }
        }
        return out;
    }

    private static Text line(PlayerEntity me, PlayerEntity p, String name) {
        HudConfig cfg = HudConfig.get();

        int nameColor = 0xFFFFFF;
        var team = p.getScoreboardTeam();
        if (team != null && team.getColor() != null && team.getColor().getColorValue() != null) {
            nameColor = team.getColor().getColorValue();
        }
        MutableText t = colored(name, nameColor);

        if (cfg.showHealth) {
            float hp = p.getHealth();
            float max = Math.max(1.0f, p.getMaxHealth());
            t.append(Text.literal("  "));
            t.append(colored("HP " + fmt(hp) + "/" + fmt(max), healthColor(hp / max)));
            if (p.getAbsorptionAmount() > 0.0f) {
                t.append(colored(" +" + fmt(p.getAbsorptionAmount()), 0xFFD700));
            }
        }
        if (cfg.showCoords) {
            t.append(Text.literal("  "));
            t.append(Text.literal(MathHelper.floor(p.getX()) + ", " + MathHelper.floor(p.getY()) + ", " + MathHelper.floor(p.getZ()))
                    .formatted(Formatting.GRAY));
        }
        if (cfg.showDistance && p != me) {
            t.append(Text.literal("  (" + Math.round(me.distanceTo(p)) + "m)").formatted(Formatting.DARK_GRAY));
        }
        return t;
    }

    private static List<Text> sampleLines() {
        HudConfig cfg = HudConfig.get();
        List<Text> out = new ArrayList<>();
        out.add(sample("Steve", 20, 20, "120, 64, -33", "", cfg));
        out.add(sample("Alex", 7, 20, "98, 70, -41", "14m", cfg));
        out.add(sample("Notch", 13, 20, "-210, 12, 305", "312m", cfg));
        return out;
    }

    private static Text sample(String name, float hp, float max, String coords, String dist, HudConfig cfg) {
        MutableText t = colored(name, 0xFFFFFF);
        if (cfg.showHealth) {
            t.append(Text.literal("  "));
            t.append(colored("HP " + fmt(hp) + "/" + fmt(max), healthColor(hp / max)));
        }
        if (cfg.showCoords) {
            t.append(Text.literal("  "));
            t.append(Text.literal(coords).formatted(Formatting.GRAY));
        }
        if (cfg.showDistance && !dist.isEmpty()) {
            t.append(Text.literal("  (" + dist + ")").formatted(Formatting.DARK_GRAY));
        }
        return t;
    }

    private static MutableText colored(String s, int rgb) {
        return Text.literal(s).styled(style -> style.withColor(TextColor.fromRgb(rgb)));
    }

    private static String fmt(float v) {
        return String.valueOf(Math.round(v));
    }

    /** Red at 0, yellow at 0.5, green at 1. */
    private static int healthColor(float ratio) {
        ratio = MathHelper.clamp(ratio, 0.0f, 1.0f);
        int r;
        int g;
        if (ratio < 0.5f) {
            r = 0xFF;
            g = Math.round(0x55 + (0xFF - 0x55) * (ratio / 0.5f));
        } else {
            r = Math.round(0xFF - (0xFF - 0x55) * ((ratio - 0.5f) / 0.5f));
            g = 0xFF;
        }
        return (r << 16) | (g << 8) | 0x55;
    }
}
