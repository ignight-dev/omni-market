package com.omni.marketplace.client.gui.view;

import com.omni.marketplace.client.gui.MarketTheme;
import com.omni.marketplace.client.screen.MarketplaceScreen;
import com.omni.marketplace.network.MarketPackets.CurrencyExchangeC2S;
import com.omni.marketplace.util.CurrencyUtils;
import com.omni.marketplace.util.EmeraldHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

public class ExchangeTabView {

    private record Layout(int boxW, int boxH, int leftX, int rightX, int boxY) {}

    private Layout computeLayout(MarketplaceScreen host) {
        int availableW = host.contentW - 16;
        int boxW = Math.min(240, Math.max(150, (availableW - 10) / 2));
        int boxH = Math.max(124, Math.min(136, host.contentH - 66));
        int leftX = host.contentX + (host.contentW / 2) - boxW - 5;
        int rightX = host.contentX + (host.contentW / 2) + 5;
        int boxY = host.contentY + 58;
        return new Layout(boxW, boxH, leftX, rightX, boxY);
    }

    public void render(MarketplaceScreen host, GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        int pocket = mc.player != null ? EmeraldHelper.getPocketEmeralds(mc.player) : 0;
        int bag = mc.player != null ? (EmeraldHelper.getRawEmeralds(mc.player) + EmeraldHelper.getEmeraldBlockItems(mc.player) * 9) : 0;
        int totalEmeralds = pocket + bag;
        long purse = host.getPlayerBalance();

        graphics.drawString(font, Component.literal("❖ §6ROYAL COIN & EMERALD EXCHANGE MINT"),
                host.contentX + 12, host.contentY + 6, MarketTheme.TEXT_TITLE, false);
        graphics.drawString(font, Component.literal("§7Convert emeralds to market coins at fixed imperial rates (0% fee)."),
                host.contentX + 12, host.contentY + 18, MarketTheme.TEXT_SECONDARY, false);

        // Live Balance & Rate Strip
        int stripX = host.contentX + 10;
        int stripY = host.contentY + 31;
        int stripW = host.contentW - 20;
        MarketTheme.drawMedievalCard(graphics, stripX, stripY, stripW, 22, MarketTheme.PANEL_HEADER_BG);

        String balText = String.format("§7Purse: %s   §7|   §7Pocket: §a%d§7/999   §7|   §7Bag: §b%d   §8(1 ❇ = 1s)",
                CurrencyUtils.format(purse), pocket, bag);
        graphics.drawCenteredString(font, Component.literal(MarketTheme.trimText(font, balText, stripW - 12)),
                stripX + stripW / 2, stripY + 7, MarketTheme.TEXT_PRIMARY);

        Layout l = computeLayout(host);

        // Deposit Card
        MarketTheme.drawMedievalCard(graphics, l.leftX, l.boxY, l.boxW, l.boxH, MarketTheme.SLOT_BG);
        graphics.drawCenteredString(font, Component.literal("DEPOSIT EMERALDS → PURSE"), l.leftX + l.boxW / 2, l.boxY + 8, MarketTheme.TEXT_SUCCESS);

        drawActionBtn(graphics, font, l.leftX + 10, l.boxY + 24, l.boxW - 20, 20,
                "Deposit 1 Emerald (+1s)", MarketTheme.BTN_PRIMARY, MarketTheme.BTN_PRIMARY_HOVER,
                mouseX, mouseY, totalEmeralds >= 1);
        drawActionBtn(graphics, font, l.leftX + 10, l.boxY + 48, l.boxW - 20, 20,
                "Deposit 1 Block (+9s)", MarketTheme.BTN_PRIMARY, MarketTheme.BTN_PRIMARY_HOVER,
                mouseX, mouseY, totalEmeralds >= 9);
        drawActionBtn(graphics, font, l.leftX + 10, l.boxY + 72, l.boxW - 20, 20,
                "Deposit 64 Emeralds (+64s)", MarketTheme.BTN_ACCENT, MarketTheme.BTN_ACCENT_HOVER,
                mouseX, mouseY, totalEmeralds >= 64);

        String depAllLabel = totalEmeralds > 0
                ? String.format("Deposit All %d (+%s)", totalEmeralds, CurrencyUtils.format(totalEmeralds * 100L).replaceAll("§[0-9a-fk-or]", ""))
                : "Deposit All (None)";
        drawActionBtn(graphics, font, l.leftX + 10, l.boxY + 96, l.boxW - 20, 20,
                depAllLabel, MarketTheme.BTN_ACCENT, MarketTheme.BTN_ACCENT_HOVER,
                mouseX, mouseY, totalEmeralds > 0);

        // Withdraw Card
        MarketTheme.drawMedievalCard(graphics, l.rightX, l.boxY, l.boxW, l.boxH, MarketTheme.SLOT_BG);
        graphics.drawCenteredString(font, Component.literal("WITHDRAW PURSE → EMERALDS"), l.rightX + l.boxW / 2, l.boxY + 8, MarketTheme.TEXT_GOLD);

        int space = EmeraldHelper.MAX_EMERALD_CAPACITY - pocket;
        int affordable = (int) Math.min(space, purse / CurrencyUtils.COPPER_PER_EMERALD);

        drawActionBtn(graphics, font, l.rightX + 10, l.boxY + 24, l.boxW - 20, 20,
                "Withdraw 1 Emerald (-1s)", MarketTheme.BTN_DANGER, MarketTheme.BTN_DANGER_HOVER,
                mouseX, mouseY, space >= 1 && purse >= 100L);
        drawActionBtn(graphics, font, l.rightX + 10, l.boxY + 48, l.boxW - 20, 20,
                "Withdraw 1 Block (-9s)", MarketTheme.BTN_DANGER, MarketTheme.BTN_DANGER_HOVER,
                mouseX, mouseY, space >= 9 && purse >= 900L);
        drawActionBtn(graphics, font, l.rightX + 10, l.boxY + 72, l.boxW - 20, 20,
                "Withdraw 64 Emeralds (-64s)", MarketTheme.BTN_DANGER, MarketTheme.BTN_DANGER_HOVER,
                mouseX, mouseY, space >= 64 && purse >= 6400L);

        String fillLabel = space <= 0
                ? "Pocket Full (999/999)"
                : (affordable > 0 ? String.format("Fill Pocket (+%d ❇)", affordable) : "Fill Pocket (Need 1s+)");
        drawActionBtn(graphics, font, l.rightX + 10, l.boxY + 96, l.boxW - 20, 20,
                fillLabel, MarketTheme.BTN_ACCENT, MarketTheme.BTN_ACCENT_HOVER,
                mouseX, mouseY, affordable > 0);
    }

    private void drawActionBtn(GuiGraphics graphics, Font font, int x, int y, int w, int h,
                               String label, int bg, int hoverBg, int mouseX, int mouseY, boolean enabled) {
        boolean hov = enabled && MarketTheme.isInside(mouseX, mouseY, x, y, w, h);
        MarketTheme.drawBevelButton(graphics, font, x, y, w, h, label, bg, hoverBg, MarketTheme.PANEL_BORDER_GOLD, 0xFFFFFFFF, hov, enabled);
    }

    public boolean mouseClicked(MarketplaceScreen host, double mouseX, double mouseY, int button) {
        if (button != 0) return false;
        Minecraft mc = Minecraft.getInstance();
        int pocket = mc.player != null ? EmeraldHelper.getPocketEmeralds(mc.player) : 0;
        int bag = mc.player != null ? (EmeraldHelper.getRawEmeralds(mc.player) + EmeraldHelper.getEmeraldBlockItems(mc.player) * 9) : 0;
        int totalEmeralds = pocket + bag;
        long purse = host.getPlayerBalance();
        int space = EmeraldHelper.MAX_EMERALD_CAPACITY - pocket;

        Layout l = computeLayout(host);

        if (MarketTheme.isInside(mouseX, mouseY, l.leftX + 10, l.boxY + 24, l.boxW - 20, 20)) {
            return trigger(totalEmeralds >= 1, 0);
        }
        if (MarketTheme.isInside(mouseX, mouseY, l.leftX + 10, l.boxY + 48, l.boxW - 20, 20)) {
            return trigger(totalEmeralds >= 9, 1);
        }
        if (MarketTheme.isInside(mouseX, mouseY, l.leftX + 10, l.boxY + 72, l.boxW - 20, 20)) {
            return trigger(totalEmeralds >= 64, 5);
        }
        if (MarketTheme.isInside(mouseX, mouseY, l.leftX + 10, l.boxY + 96, l.boxW - 20, 20)) {
            return trigger(totalEmeralds > 0, 4);
        }

        if (MarketTheme.isInside(mouseX, mouseY, l.rightX + 10, l.boxY + 24, l.boxW - 20, 20)) {
            return trigger(space >= 1 && purse >= 100L, 2);
        }
        if (MarketTheme.isInside(mouseX, mouseY, l.rightX + 10, l.boxY + 48, l.boxW - 20, 20)) {
            return trigger(space >= 9 && purse >= 900L, 3);
        }
        if (MarketTheme.isInside(mouseX, mouseY, l.rightX + 10, l.boxY + 72, l.boxW - 20, 20)) {
            return trigger(space >= 64 && purse >= 6400L, 6);
        }
        if (MarketTheme.isInside(mouseX, mouseY, l.rightX + 10, l.boxY + 96, l.boxW - 20, 20)) {
            int affordable = (int) Math.min(space, purse / CurrencyUtils.COPPER_PER_EMERALD);
            return trigger(affordable > 0, 7);
        }
        return false;
    }

    private boolean trigger(boolean allowed, int action) {
        Minecraft mc = Minecraft.getInstance();
        if (allowed) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            PacketDistributor.sendToServer(new CurrencyExchangeC2S(action));
        } else {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1.0F));
        }
        return true;
    }
}
