package com.teamhud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Drag the HUD to move it, scroll to resize it, Esc to save and close. */
public class HudEditScreen extends Screen {
    private static final int BTN_W = 100;
    private static final int BTN_H = 20;
    private static final int GAP = 4;

    private boolean dragging = false;
    private double grabX;
    private double grabY;

    public HudEditScreen() {
        super(Text.literal("Team HUD Editor"));
    }

    @Override
    protected void init() {
        HudConfig cfg = HudConfig.get();
        int totalW = BTN_W * 4 + GAP * 3;
        int left = (this.width - totalW) / 2;
        int row2 = this.height - BTN_H - 6;
        int row1 = row2 - BTN_H - GAP;

        this.addDrawableChild(toggle(left, row1, "Coords", () -> cfg.showCoords, v -> cfg.showCoords = v));
        this.addDrawableChild(toggle(left + (BTN_W + GAP), row1, "Health", () -> cfg.showHealth, v -> cfg.showHealth = v));
        this.addDrawableChild(toggle(left + (BTN_W + GAP) * 2, row1, "Distance", () -> cfg.showDistance, v -> cfg.showDistance = v));
        this.addDrawableChild(toggle(left + (BTN_W + GAP) * 3, row1, "Show me", () -> cfg.showSelf, v -> cfg.showSelf = v));

        this.addDrawableChild(toggle(left, row2, "Background", () -> cfg.background, v -> cfg.background = v));
        this.addDrawableChild(toggle(left + (BTN_W + GAP), row2, "Sb. team", () -> cfg.useScoreboardTeam, v -> cfg.useScoreboardTeam = v));
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Reset"), b -> cfg.resetPosition())
                .dimensions(left + (BTN_W + GAP) * 2, row2, BTN_W, BTN_H).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> this.close())
                .dimensions(left + (BTN_W + GAP) * 3, row2, BTN_W, BTN_H).build());
    }

    private ButtonWidget toggle(int x, int y, String name, BooleanSupplier get, Consumer<Boolean> set) {
        return ButtonWidget.builder(label(name, get.getAsBoolean()), b -> {
            set.accept(!get.getAsBoolean());
            b.setMessage(label(name, get.getAsBoolean()));
        }).dimensions(x, y, BTN_W, BTN_H).build();
    }

    private static Text label(String name, boolean on) {
        return Text.literal(name + ": " + (on ? "ON" : "OFF"));
    }

    /** Dim the world and draw the HUD preview; buttons render on top afterwards. */
    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x66000000);

        TeamHudRenderer.Layout layout = TeamHudRenderer.layout(this.client, true);
        TeamHudRenderer.draw(context, this.client, layout);

        int[] pos = TeamHudRenderer.position(this.client, layout);
        float scale = HudConfig.get().scale;
        int w = Math.round(layout.width() * scale);
        int h = Math.round(layout.height() * scale);
        boolean hot = dragging || inside(mouseX, mouseY, pos[0], pos[1], w, h);
        context.drawBorder(pos[0] - 1, pos[1] - 1, w + 2, h + 2, hot ? 0xFFFFFF55 : 0xFFFFFFFF);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("Drag the HUD to move it  |  Scroll to resize  |  Esc to save"),
                this.width / 2, 8, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0) {
            TeamHudRenderer.Layout layout = TeamHudRenderer.layout(this.client, true);
            int[] pos = TeamHudRenderer.position(this.client, layout);
            float scale = HudConfig.get().scale;
            int w = Math.round(layout.width() * scale);
            int h = Math.round(layout.height() * scale);
            if (inside(mouseX, mouseY, pos[0], pos[1], w, h)) {
                dragging = true;
                grabX = mouseX - pos[0];
                grabY = mouseY - pos[1];
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (dragging && button == 0) {
            HudConfig cfg = HudConfig.get();
            TeamHudRenderer.Layout layout = TeamHudRenderer.layout(this.client, true);
            int maxX = Math.max(0, this.width - Math.round(layout.width() * cfg.scale));
            int maxY = Math.max(0, this.height - Math.round(layout.height() * cfg.scale));
            cfg.x = MathHelper.clamp((int) Math.round(mouseX - grabX), 0, maxX);
            cfg.y = MathHelper.clamp((int) Math.round(mouseY - grabY), 0, maxY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging && button == 0) {
            dragging = false;
            HudConfig.save();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        HudConfig cfg = HudConfig.get();
        float next = cfg.scale + (float) Math.signum(verticalAmount) * 0.1f;
        cfg.scale = Math.round(MathHelper.clamp(next, 0.5f, 3.0f) * 10.0f) / 10.0f;
        return true;
    }

    @Override
    public void close() {
        HudConfig.save();
        super.close();
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}
