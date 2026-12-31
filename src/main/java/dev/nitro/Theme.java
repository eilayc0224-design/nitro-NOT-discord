package dev.nitro;

import java.awt.Color;

public final class Theme {
    public static final String[] NAMES = {"Cyan", "Pink", "Lime", "Orange", "Purple", "Red"};
    private static final int[] COLORS = {
            0xFF22D3EE, 0xFFF472B6, 0xFFA3E635, 0xFFFB923C, 0xFFA78BFA, 0xFFF87171};

    public static int accent(int offset) {
        Config c = NitroClient.config;
        if (c.rainbow) {
            float hue = ((System.currentTimeMillis() + offset * 90L) % 4000L) / 4000f;
            return 0xFF000000 | Color.HSBtoRGB(hue, 0.65f, 1f);
        }
        return COLORS[Math.floorMod(c.accent, COLORS.length)];
    }
}
