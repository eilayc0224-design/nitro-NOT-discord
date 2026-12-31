package dev.nitro;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.particle.ParticlesMode;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class MenuScreen extends Screen {
    private static final String[] TABS = {"PvP", "HUD", "Performance", "Style"};
    private static final int PANEL_W = 320, PANEL_H = 214, SIDE = 90, ROW = 19;
    private static int tab = 0;

    private final long opened = System.currentTimeMillis();

    /** A row is a switch when state != null, otherwise a button showing value. */
    private record Row(String name, BooleanSupplier state, Supplier<String> value, Runnable click) {}

    public MenuScreen() {
        super(Text.literal("Nitro PvP"));
    }

    private static Row toggle(String name, BooleanSupplier get, Consumer<Boolean> set) {
        return new Row(name, get, null, () -> set.accept(!get.getAsBoolean()));
    }

    private List<Row> rows() {
        Config c = NitroClient.config;
        List<Row> r = new ArrayList<>();
        switch (tab) {
            case 0 -> {
                r.add(new Row("Spear swap mode", null, () -> c.spearHold ? "Hold" : "Toggle",
                        () -> c.spearHold = !c.spearHold));
                r.add(toggle("Auto sprint", () -> c.toggleSprint, v -> c.toggleSprint = v));
                r.add(toggle("Target info", () -> c.targetInfo, v -> c.targetInfo = v));
                r.add(toggle("Attack cooldown bar", () -> c.cooldownBar, v -> c.cooldownBar = v));
                r.add(toggle("Low health warning", () -> c.lowHealthWarn, v -> c.lowHealthWarn = v));
                r.add(toggle("Totem/pearl counter", () -> c.itemCounter, v -> c.itemCounter = v));
            }
            case 1 -> {
                r.add(toggle("FPS", () -> c.fps, v -> c.fps = v));
                r.add(toggle("CPS", () -> c.cps, v -> c.cps = v));
                r.add(toggle("Ping", () -> c.ping, v -> c.ping = v));
                r.add(toggle("Coordinates", () -> c.coords, v -> c.coords = v));
                r.add(toggle("Keystrokes", () -> c.keystrokes, v -> c.keystrokes = v));
                r.add(toggle("Armor durability", () -> c.armor, v -> c.armor = v));
                r.add(toggle("Clock", () -> c.clock, v -> c.clock = v));
            }
            case 2 -> {
                r.add(toggle("Fewer particles", () -> c.lowParticles, this::particles));
                r.add(toggle("No entity shadows", () -> c.noShadows, this::shadows));
                r.add(toggle("No clouds", () -> c.noClouds, this::clouds));
                r.add(toggle("Short entity distance", () -> c.shortEntities, this::entities));
                r.add(toggle("No screen distortion", () -> c.noDistortion, this::distortion));
                r.add(toggle("No view bobbing", () -> c.noBobbing, this::bobbing));
            }
            default -> {
                r.add(toggle("Fullbright", () -> c.fullbright, v -> c.fullbright = v));
                r.add(toggle("Rainbow mode", () -> c.rainbow, v -> c.rainbow = v));
                r.add(new Row("Accent color", null, () -> Theme.NAMES[Math.floorMod(c.accent, Theme.NAMES.length)],
                        () -> { c.accent = (c.accent + 1) % Theme.NAMES.length; c.rainbow = false; }));
            }
        }
        return r;
    }

    private GameOptions opts() {
        return client.options;
    }

    private void particles(boolean on) {
        Config c = NitroClient.config;
        if (on) {
            c.oldParticles = opts().getParticles().getValue().name();
            opts().getParticles().setValue(ParticlesMode.MINIMAL);
        } else if (c.oldParticles != null) {
            opts().getParticles().setValue(ParticlesMode.valueOf(c.oldParticles));
        }
        c.lowParticles = on;
    }

    private void shadows(boolean on) {
        Config c = NitroClient.config;
        if (on) {
            c.oldShadows = opts().getEntityShadows().getValue();
            opts().getEntityShadows().setValue(false);
        } else if (c.oldShadows != null) {
            opts().getEntityShadows().setValue(c.oldShadows);
        }
        c.noShadows = on;
    }

    private void clouds(boolean on) {
        Config c = NitroClient.config;
        if (on) {
            c.oldClouds = opts().getCloudRenderMode().getValue().name();
            opts().getCloudRenderMode().setValue(CloudRenderMode.OFF);
        } else if (c.oldClouds != null) {
            opts().getCloudRenderMode().setValue(CloudRenderMode.valueOf(c.oldClouds));
        }
        c.noClouds = on;
    }

    private void entities(boolean on) {
        Config c = NitroClient.config;
        if (on) {
            c.oldEntityDistance = opts().getEntityDistanceScaling().getValue();
            opts().getEntityDistanceScaling().setValue(0.75);
        } else if (c.oldEntityDistance != null) {
            opts().getEntityDistanceScaling().setValue(c.oldEntityDistance);
        }
        c.shortEntities = on;
    }

    private void distortion(boolean on) {
        Config c = NitroClient.config;
        if (on) {
            c.oldDistortion = opts().getDistortionEffectScale().getValue();
            opts().getDistortionEffectScale().setValue(0.0);
        } else if (c.oldDistortion != null) {
            opts().getDistortionEffectScale().setValue(c.oldDistortion);
        }
        c.noDistortion = on;
    }

    private void bobbing(boolean on) {
        Config c = NitroClient.config;
        if (on) {
            c.oldBobbing = opts().getBobView().getValue();
            opts().getBobView().setValue(false);
        } else if (c.oldBobbing != null) {
            opts().getBobView().setValue(c.oldBobbing);
        }
        c.noBobbing = on;
    }

    private int left() {
        return (width - PANEL_W) / 2;
    }

    private int top() {
        return (height - PANEL_H) / 2;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Slide the panel up during the first 180 ms.
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 180f);
        int slide = (int) ((1 - t) * (1 - t) * 30);
        int x = left(), y = top() + slide;

        ctx.fill(0, 0, width, height, 0x88000008);
        ctx.fill(x - 3, y - 3, x + PANEL_W + 3, y + PANEL_H + 3, 0x40000000);
        ctx.fill(x, y, x + PANEL_W, y + PANEL_H, 0xF0111119);
        ctx.fill(x, y, x + SIDE, y + PANEL_H, 0xFF0B0B12);
        for (int i = 0; i < PANEL_W; i += 4) {
            ctx.fill(x + i, y, x + i + 4, y + 2, Theme.accent(i / 4));
        }
        ctx.drawTextWithShadow(textRenderer, "NITRO PVP", x + 10, y + 12, Theme.accent(0));

        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 34 + i * 22;
            boolean hover = mouseX >= x && mouseX < x + SIDE && mouseY >= ty && mouseY < ty + 20;
            if (i == tab || hover) ctx.fill(x, ty, x + SIDE, ty + 20, i == tab ? 0xFF1D1D2B : 0xFF15151F);
            if (i == tab) ctx.fill(x, ty, x + 3, ty + 20, Theme.accent(i * 3));
            ctx.drawTextWithShadow(textRenderer, TABS[i], x + 10, ty + 6, i == tab ? 0xFFFFFFFF : 0xFF9CA3AF);
        }

        List<Row> rows = rows();
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            int rx = x + SIDE + 8, ry = y + 12 + i * ROW, right = x + PANEL_W - 8;
            boolean hover = mouseX >= rx && mouseX < right && mouseY >= ry && mouseY < ry + ROW - 2;
            ctx.fill(rx, ry, right, ry + ROW - 2, hover ? 0xFF26263A : 0xFF1A1A27);
            ctx.drawTextWithShadow(textRenderer, row.name(), rx + 6, ry + 5, 0xFFE5E7EB);
            if (row.state() != null) {
                boolean on = row.state().getAsBoolean();
                ctx.fill(right - 30, ry + 4, right - 6, ry + 13, on ? Theme.accent(i * 2) : 0xFF374151);
                int knob = on ? right - 15 : right - 29;
                ctx.fill(knob, ry + 5, knob + 8, ry + 12, 0xFFFFFFFF);
            } else {
                String value = row.value().get();
                ctx.drawTextWithShadow(textRenderer, value, right - 6 - textRenderer.getWidth(value), ry + 5,
                        Theme.accent(i * 2));
            }
        }
        if (tab == 0) {
            ctx.drawTextWithShadow(textRenderer, "Keys: Options > Controls", x + SIDE + 8, y + PANEL_H - 14, 0xFF6B7280);
        } else if (tab == 2) {
            ctx.drawTextWithShadow(textRenderer, "More FPS: add Sodium too", x + SIDE + 8, y + PANEL_H - 14, 0xFF6B7280);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) return false;
        int x = left(), y = top();
        double mx = click.x(), my = click.y();
        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 34 + i * 22;
            if (mx >= x && mx < x + SIDE && my >= ty && my < ty + 20) {
                tab = i;
                return true;
            }
        }
        List<Row> rows = rows();
        for (int i = 0; i < rows.size(); i++) {
            int ry = y + 12 + i * ROW;
            if (mx >= x + SIDE + 8 && mx < x + PANEL_W - 8 && my >= ry && my < ry + ROW - 2) {
                rows.get(i).click().run();
                NitroClient.config.save();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (NitroClient.menuKey.matchesKey(input)) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void removed() {
        NitroClient.config.save();
        client.options.write();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
