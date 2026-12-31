package dev.nitro;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class NitroClient implements ClientModInitializer {
    public static Config config;
    public static KeyBinding menuKey;
    private static KeyBinding spearKey, swordKey, axeKey, maceKey, zoomKey;

    private int slotBeforeSpear = -1;
    private boolean spearWasDown = false;
    private boolean sprintForced = false;
    private Integer fovBeforeZoom = null;

    @Override
    public void onInitializeClient() {
        config = Config.load();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("nitropvp", "main"));
        menuKey = key("menu", GLFW.GLFW_KEY_M, category);
        spearKey = key("spear", GLFW.GLFW_KEY_R, category);
        swordKey = key("sword", GLFW.GLFW_KEY_UNKNOWN, category);
        axeKey = key("axe", GLFW.GLFW_KEY_UNKNOWN, category);
        maceKey = key("mace", GLFW.GLFW_KEY_UNKNOWN, category);
        zoomKey = key("zoom", GLFW.GLFW_KEY_C, category);

        HudElementRegistry.addLast(Identifier.of("nitropvp", "hud"), new Hud());
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private static KeyBinding key(String name, int code, KeyBinding.Category category) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.nitropvp." + name, InputUtil.Type.KEYSYM, code, category));
    }

    private void tick(MinecraftClient client) {
        zoom(client);
        if (client.player == null) {
            slotBeforeSpear = -1;
            return;
        }
        while (menuKey.wasPressed()) {
            if (client.currentScreen == null) client.setScreen(new MenuScreen());
        }
        spearSwap(client);
        while (swordKey.wasPressed()) select(client, "_sword");
        while (axeKey.wasPressed()) select(client, "_axe");
        while (maceKey.wasPressed()) select(client, "mace");
        sprint(client);
        fullbright(client);
    }

    /** One key press = one swap. It never attacks for you. */
    private void spearSwap(MinecraftClient client) {
        PlayerInventory inv = client.player.getInventory();
        boolean down = spearKey.isPressed();
        boolean pressed = false;
        while (spearKey.wasPressed()) pressed = true;

        if (config.spearHold) {
            if ((down || pressed) && !spearWasDown) {
                int before = inv.getSelectedSlot();
                if (select(client, "_spear")) slotBeforeSpear = before;
            } else if (!down && slotBeforeSpear >= 0) {
                inv.setSelectedSlot(slotBeforeSpear);
                slotBeforeSpear = -1;
            }
        } else if (pressed) {
            boolean holdingSpear = matches(inv, inv.getSelectedSlot(), "_spear");
            if (holdingSpear && slotBeforeSpear >= 0) {
                inv.setSelectedSlot(slotBeforeSpear);
                slotBeforeSpear = -1;
            } else {
                int before = inv.getSelectedSlot();
                if (select(client, "_spear") && before != inv.getSelectedSlot()) slotBeforeSpear = before;
            }
        }
        spearWasDown = down;
    }

    private static boolean matches(PlayerInventory inv, int slot, String suffix) {
        if (inv.getStack(slot).isEmpty()) return false;
        return Registries.ITEM.getId(inv.getStack(slot).getItem()).getPath().endsWith(suffix);
    }

    private static boolean select(MinecraftClient client, String suffix) {
        PlayerInventory inv = client.player.getInventory();
        for (int slot = 0; slot < 9; slot++) {
            if (matches(inv, slot, suffix)) {
                inv.setSelectedSlot(slot);
                return true;
            }
        }
        return false;
    }

    private void sprint(MinecraftClient client) {
        if (config.toggleSprint && client.options.forwardKey.isPressed()) {
            client.options.sprintKey.setPressed(true);
            sprintForced = true;
        } else if (sprintForced) {
            client.options.sprintKey.setPressed(false);
            sprintForced = false;
        }
    }

    private void zoom(MinecraftClient client) {
        boolean want = zoomKey.isPressed() && client.currentScreen == null && client.player != null;
        if (want && fovBeforeZoom == null) {
            fovBeforeZoom = client.options.getFov().getValue();
            client.options.getFov().setValue(30);
        } else if (!want && fovBeforeZoom != null) {
            client.options.getFov().setValue(fovBeforeZoom);
            fovBeforeZoom = null;
        }
    }

    /** Client-only night vision. An infinite duration marks the one we added. */
    private void fullbright(MinecraftClient client) {
        StatusEffectInstance current = client.player.getStatusEffect(StatusEffects.NIGHT_VISION);
        if (config.fullbright && current == null) {
            client.player.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.NIGHT_VISION, StatusEffectInstance.INFINITE, 0, false, false, false));
        } else if (!config.fullbright && current != null && current.isInfinite()) {
            client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }
}
