package com.omni.marketplace.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class MarketTheme {
    // Backdrop
    public static final int BACKDROP = 0xC80B0A0E; // Atmospheric deep medieval dusk

    // Main Panel (Weathered Dark Wrought Iron & Slate)
    public static final int PANEL_BG = 0xFF141318; // Slate / hammered ironplate
    public static final int PANEL_BORDER = 0xFF2E261E; // Wrought iron outer border
    public static final int PANEL_BORDER_GOLD = 0xFF9C7A30; // Burnished antique gold rim
    public static final int PANEL_CORNER_GOLD = 0xFFD4AF37; // Bright medieval gold corner brackets/rivets
    public static final int PANEL_SHADOW = 0x90000000;
    public static final int PANEL_HEADER_BG = 0xFF1D1B23; // Slightly raised header plate
    public static final int PANEL_HIGHLIGHT = 0x26F4D06F; // Warm candlelight top specular glow

    // Tabs
    public static final int TAB_SELECTED = 0xFF27211A; // Dark bronze plate
    public static final int TAB_SELECTED_BORDER = 0xFFD4AF37; // Bright gold border
    public static final int TAB_INACTIVE = 0xFF17161B; // Cold forged iron
    public static final int TAB_INACTIVE_BORDER = 0xFF352E24; // Weathered iron border
    public static final int TAB_HOVER = 0xFF352B1E; // Torchlight warm amber hover
    public static final int TAB_ACTIVE_BAR = 0xFFE5C158; // Antique gold active underline

    // Custom Buttons (Guild Seals & Ironplates)
    public static final int BTN_DEFAULT = 0xFF24201B; // Wrought iron
    public static final int BTN_DEFAULT_BORDER = 0xFF4D4232; // Tarnished brass
    public static final int BTN_DEFAULT_HOVER = 0xFF352D23;

    public static final int BTN_PRIMARY = 0xFF1B5028; // Medieval Emerald Seal
    public static final int BTN_PRIMARY_BORDER = 0xFF399A50;
    public static final int BTN_PRIMARY_HOVER = 0xFF256D37;

    public static final int BTN_ACCENT = 0xFF784612; // Burnished Dragon Amber
    public static final int BTN_ACCENT_BORDER = 0xFFC47D29;
    public static final int BTN_ACCENT_HOVER = 0xFF985B19;

    public static final int BTN_DANGER = 0xFF661A1A; // Royal Wax Seal Crimson
    public static final int BTN_DANGER_BORDER = 0xFFA82C2C;
    public static final int BTN_DANGER_HOVER = 0xFF862424;

    public static final int BTN_DISABLED = 0xFF151418;
    public static final int BTN_DISABLED_BORDER = 0xFF2A272E;

    // Slots, Tables & Insets (Recessed Dark Leather & Carved Stone)
    public static final int SLOT_BG = 0xFF0E0D12; // Deep recessed bed
    public static final int SLOT_BORDER = 0xFF2D271F; // Iron slot border
    public static final int SLOT_HOVER = 0x2ED4AF37; // Warm golden candlelight glow
    public static final int SLOT_SELECTED = 0xFFD4AF37; // Bright gold rim

    public static final int ROW_EVEN = 0x07FFFFFF;
    public static final int ROW_ODD = 0x0EFFFFFF;
    public static final int ROW_HOVER = 0x24D4AF37; // Torchlight amber row hover

    // Typography & Color Codes (Tuned for high readability on dark slate)
    public static final int TEXT_TITLE = 0xFFF7EAD0; // Warm Antique Ivory
    public static final int TEXT_PRIMARY = 0xFFE6DEC9; // Crisp Light Vellum
    public static final int TEXT_SECONDARY = 0xFFB8AEA0; // Readable Weathered Bronze
    public static final int TEXT_MUTED = 0xFF8C8274; // Warm Muted Parchment
    public static final int TEXT_GOLD = 0xFFFFD700; // Bright Gold
    public static final int TEXT_SILVER = 0xFFD8DEE9; // Polished Silver
    public static final int TEXT_COPPER = 0xFFE08B4F; // Burnished Copper
    public static final int TEXT_SUCCESS = 0xFF66E680; // Emerald Success
    public static final int TEXT_ERROR = 0xFFFF6B6B; // Crimson Alert

    // =========================================================================
    // Medieval Procedural Graphic Helpers
    // =========================================================================

    public static void drawMedievalFrame(GuiGraphics gfx, int x, int y, int w, int h) {
        gfx.fill(x + 4, y + 4, x + w + 4, y + h + 4, PANEL_SHADOW);
        gfx.fill(x, y, x + w, y + h, PANEL_BG);

        // Outer dark iron border (1px)
        gfx.fill(x, y, x + w, y + 1, PANEL_BORDER);
        gfx.fill(x, y + h - 1, x + w, y + h, PANEL_BORDER);
        gfx.fill(x, y, x + 1, y + h, PANEL_BORDER);
        gfx.fill(x + w - 1, y, x + w, y + h, PANEL_BORDER);

        // Inner antique gold rim (1px inset)
        gfx.fill(x + 1, y + 1, x + w - 1, y + 2, PANEL_BORDER_GOLD);
        gfx.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, PANEL_BORDER_GOLD);
        gfx.fill(x + 1, y + 1, x + 2, y + h - 1, PANEL_BORDER_GOLD);
        gfx.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, PANEL_BORDER_GOLD);

        // Top warm candlelight highlight
        gfx.fill(x + 2, y + 2, x + w - 2, y + 3, PANEL_HIGHLIGHT);

        drawCornerAccents(gfx, x, y, w, h, PANEL_CORNER_GOLD);
    }

    public static void drawMedievalCard(GuiGraphics gfx, int x, int y, int w, int h, int bg) {
        gfx.fill(x, y, x + w, y + h, bg);

        gfx.fill(x, y, x + w, y + 1, PANEL_BORDER);
        gfx.fill(x, y + h - 1, x + w, y + h, PANEL_BORDER);
        gfx.fill(x, y, x + 1, y + h, PANEL_BORDER);
        gfx.fill(x + w - 1, y, x + w, y + h, PANEL_BORDER);

        gfx.fill(x + 1, y + 1, x + w - 1, y + 2, 0x18FFFFFF);
        drawCornerRivets(gfx, x, y, w, h, PANEL_BORDER_GOLD);
    }

    public static void drawCornerAccents(GuiGraphics gfx, int x, int y, int w, int h, int color) {
        gfx.fill(x, y, x + 5, y + 2, color);
        gfx.fill(x, y, x + 2, y + 5, color);
        gfx.fill(x + w - 5, y, x + w, y + 2, color);
        gfx.fill(x + w - 2, y, x + w, y + 5, color);
        gfx.fill(x, y + h - 2, x + 5, y + h, color);
        gfx.fill(x, y + h - 5, x + 2, y + h, color);
        gfx.fill(x + w - 5, y + h - 2, x + w, y + h, color);
        gfx.fill(x + w - 2, y + h - 5, x + w, y + h, color);

        drawCornerRivets(gfx, x + 2, y + 2, w - 4, h - 4, 0xFFE5C158);
    }

    public static void drawCornerRivets(GuiGraphics gfx, int x, int y, int w, int h, int color) {
        if (w < 8 || h < 8) return;
        gfx.fill(x + 2, y + 2, x + 4, y + 4, color);
        gfx.fill(x + w - 4, y + 2, x + w - 2, y + 4, color);
        gfx.fill(x + 2, y + h - 4, x + 4, y + h - 2, color);
        gfx.fill(x + w - 4, y + h - 4, x + w - 2, y + h - 2, color);
    }

    public static void drawMedievalDivider(GuiGraphics gfx, int x, int y, int w) {
        int half = w / 2;
        if (w > 16) {
            gfx.fill(x, y, x + half - 6, y + 1, 0x35D4AF37);
            gfx.fill(x + half + 6, y, x + w, y + 1, 0x35D4AF37);
        }
        gfx.fill(x + half - 2, y - 1, x + half + 2, y + 2, PANEL_CORNER_GOLD);
    }

    public static void drawBevelButton(GuiGraphics gfx, Font font, int x, int y, int w, int h,
                                       String label, int normalBg, int hoverBg, int border,
                                       int textColor, boolean hovered, boolean enabled) {
        int bg = !enabled ? BTN_DISABLED : (hovered ? hoverBg : normalBg);
        int bdr = !enabled ? BTN_DISABLED_BORDER : (hovered ? PANEL_CORNER_GOLD : border);
        int txt = !enabled ? 0xFF645D53 : textColor;

        gfx.fill(x, y, x + w, y + h, bdr);
        gfx.fill(x + 1, y + 1, x + w - 1, y + h - 1, bg);
        if (enabled) {
            gfx.fill(x + 1, y + 1, x + w - 1, y + 2, hovered ? 0x45F4D06F : 0x20FFFFFF);
            gfx.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 0x40000000);
        }

        String trimmed = trimText(font, label, Math.max(8, w - 6));
        int textY = y + (h - 8) / 2;
        gfx.drawCenteredString(font, Component.literal(trimmed), x + w / 2, textY, txt);
    }

    public static void drawPill(GuiGraphics gfx, Font font, int x, int y, int w, int h,
                                String label, boolean active, boolean hovered) {
        int bg = active ? BTN_ACCENT : (hovered ? BTN_ACCENT_HOVER : SLOT_BG);
        int border = active ? PANEL_CORNER_GOLD : (hovered ? PANEL_BORDER_GOLD : SLOT_BORDER);
        gfx.fill(x, y, x + w, y + h, border);
        gfx.fill(x + 1, y + 1, x + w - 1, y + h - 1, bg);
        if (active) {
            gfx.fill(x + 2, y + h - 2, x + w - 2, y + h - 1, TAB_ACTIVE_BAR);
        }
        int color = active ? TEXT_GOLD : (hovered ? 0xFFFFFFFF : TEXT_SECONDARY);
        gfx.drawCenteredString(font, Component.literal(label), x + (w / 2), y + (h - 8) / 2, color);
    }

    public static void drawItemSlot(GuiGraphics gfx, int x, int y, int size, boolean hovered, boolean selected) {
        int border = selected ? SLOT_SELECTED : (hovered ? PANEL_BORDER_GOLD : SLOT_BORDER);
        int bg = selected ? 0x40D4AF37 : (hovered ? SLOT_HOVER : SLOT_BG);
        gfx.fill(x, y, x + size, y + size, border);
        gfx.fill(x + 1, y + 1, x + size - 1, y + size - 1, bg);
    }

    public static void drawScrollbar(GuiGraphics gfx, int x, int y, int trackH, int visibleRows, int totalRows, int scrollOffset) {
        if (totalRows <= visibleRows || trackH <= 0) return;
        int maxOffset = Math.max(1, totalRows - visibleRows);
        int thumbH = Math.max(12, (trackH * visibleRows) / totalRows);
        int thumbY = y + ((trackH - thumbH) * Math.min(scrollOffset, maxOffset)) / maxOffset;

        gfx.fill(x, y, x + 3, y + trackH, 0x552E261E);
        gfx.fill(x, thumbY, x + 3, thumbY + thumbH, PANEL_CORNER_GOLD);
        gfx.fill(x, thumbY, x + 3, thumbY + 1, 0x80FFFFFF);
    }

    public static boolean isInside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    public static String trimText(Font font, String text, int maxWidth) {
        if (text == null) return "";
        if (maxWidth <= 4) return "";
        if (font.width(text) <= maxWidth) return text;
        int ellipsisW = font.width("…");
        if (maxWidth <= ellipsisW) return "";
        return font.plainSubstrByWidth(text, maxWidth - ellipsisW) + "…";
    }

    public static String formatCompact(int n) {
        if (n >= 1_000_000) return String.format("%.1fM", n / 1_000_000.0);
        if (n >= 10_000) return String.format("%.1fk", n / 1_000.0);
        if (n >= 1_000) return String.format("%,d", n);
        return String.valueOf(n);
    }
}
