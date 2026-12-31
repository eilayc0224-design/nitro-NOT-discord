package dev.nitro;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;

public class Hud implements HudElement {
    private final ArrayDeque<Long> leftClicks = new ArrayDeque<>();
    private final ArrayDeque<Long> rightClicks = new ArrayDeque<>();
    private boolean leftDown, rightDown;
    private int line;

    @Override
    public void render(DrawContext ctx, RenderTickCounter counter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud()) return;
        Config c = NitroClient.config;
        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        countClicks(mc);

        line = 4;
        if (c.fps) text(ctx, mc, "FPS " + mc.getCurrentFps());
        if (c.cps) text(ctx, mc, "CPS " + leftClicks.size() + " | " + rightClicks.size());
        if (c.ping && mc.getNetworkHandler() != null) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (entry != null) text(ctx, mc, "Ping " + entry.getLatency() + " ms");
        }
        if (c.coords) {
            text(ctx, mc, String.format("XYZ %.0f %.0f %.0f  %s", mc.player.getX(), mc.player.getY(),
                    mc.player.getZ(), mc.player.getHorizontalFacing().asString()));
        }
        if (c.clock) text(ctx, mc, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        if (c.itemCounter) {
            text(ctx, mc, "Totems " + count(mc, Items.TOTEM_OF_UNDYING)
                    + "  Pearls " + count(mc, Items.ENDER_PEARL)
                    + "  Gaps " + count(mc, Items.GOLDEN_APPLE));
        }

        if (c.keystrokes) keystrokes(ctx, mc, w - 70, 6);
        if (c.armor) armor(ctx, mc, w - 58, h - 90);
        if (c.targetInfo) target(ctx, mc, w / 2, h / 2 + 20);

        if (c.cooldownBar) {
            float charge = mc.player.getAttackCooldownProgress(0f);
            if (charge < 1f) {
                ctx.fill(w / 2 - 15, h / 2 + 12, w / 2 + 15, h / 2 + 14, 0x90000000);
                ctx.fill(w / 2 - 15, h / 2 + 12, w / 2 - 15 + (int) (30 * charge), h / 2 + 14, Theme.accent(0));
            }
        }
        if (c.lowHealthWarn && mc.player.getHealth() <= 8f && !mc.player.isCreative()) {
            for (int i = 0; i < 6; i++) {
                int color = ((60 - i * 10) << 24) | 0xFF0000;
                ctx.fill(0, i * 3, w, i * 3 + 3, color);
                ctx.fill(0, h - i * 3 - 3, w, h - i * 3, color);
            }
        }
    }

    private void text(DrawContext ctx, MinecraftClient mc, String s) {
        ctx.fill(3, line - 2, 9 + mc.textRenderer.getWidth(s), line + 10, 0x90101018);
        ctx.fill(3, line - 2, 4, line + 10, Theme.accent(line / 12));
        ctx.drawTextWithShadow(mc.textRenderer, s, 7, line, 0xFFFFFFFF);
        line += 13;
    }

    private void countClicks(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        boolean playing = mc.currentScreen == null;
        boolean l = playing && mc.options.attackKey.isPressed();
        boolean r = playing && mc.options.useKey.isPressed();
        if (l && !leftDown) leftClicks.add(now);
        if (r && !rightDown) rightClicks.add(now);
        leftDown = l;
        rightDown = r;
        while (!leftClicks.isEmpty() && now - leftClicks.peek() > 1000) leftClicks.poll();
        while (!rightClicks.isEmpty() && now - rightClicks.peek() > 1000) rightClicks.poll();
    }

    private static int count(MinecraftClient mc, Item item) {
        int total = 0;
        for (int i = 0; i < mc.player.getInventory().size(); i++) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            if (stack.isOf(item)) total += stack.getCount();
        }
        return total;
    }

    private void keystrokes(DrawContext ctx, MinecraftClient mc, int x, int y) {
        key(ctx, mc, mc.options.forwardKey, "W", x + 22, y, 20);
        key(ctx, mc, mc.options.leftKey, "A", x, y + 22, 20);
        key(ctx, mc, mc.options.backKey, "S", x + 22, y + 22, 20);
        key(ctx, mc, mc.options.rightKey, "D", x + 44, y + 22, 20);
        key(ctx, mc, mc.options.attackKey, "LMB", x, y + 44, 31);
        key(ctx, mc, mc.options.useKey, "RMB", x + 33, y + 44, 31);
        key(ctx, mc, mc.options.jumpKey, "___", x, y + 66, 64);
    }

    private void key(DrawContext ctx, MinecraftClient mc, KeyBinding bind, String label, int x, int y, int width) {
        boolean on = bind.isPressed();
        ctx.fill(x, y, x + width, y + 20, on ? Theme.accent(x / 10) : 0x90101018);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, label, x + width / 2, y + 6, 0xFFFFFFFF);
    }

    private void armor(DrawContext ctx, MinecraftClient mc, int x, int y) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (EquipmentSlot slot : slots) {
            ItemStack stack = mc.player.getEquippedStack(slot);
            if (!stack.isEmpty()) {
                ctx.drawItem(stack, x, y);
                if (stack.isDamageable()) {
                    int percent = 100 * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage();
                    int color = percent > 50 ? 0xFF4ADE80 : percent > 20 ? 0xFFFACC15 : 0xFFF87171;
                    ctx.drawTextWithShadow(mc.textRenderer, percent + "%", x + 20, y + 4, color);
                }
            }
            y += 18;
        }
    }

    private void target(DrawContext ctx, MinecraftClient mc, int cx, int y) {
        if (!(mc.targetedEntity instanceof LivingEntity living)) return;
        String name = living.getName().getString();
        String hp = String.format("%.1f HP", living.getHealth());
        int half = Math.max(50, mc.textRenderer.getWidth(name) / 2 + 6);
        ctx.fill(cx - half, y, cx + half, y + 28, 0xB0101018);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, name, cx, y + 3, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, hp, cx, y + 13, 0xFFFCA5A5);
        float ratio = Math.min(1f, living.getHealth() / Math.max(1f, living.getMaxHealth()));
        ctx.fill(cx - half, y + 26, cx - half + (int) (2 * half * ratio), y + 28, Theme.accent(0));
    }
}
