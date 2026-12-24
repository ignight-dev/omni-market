package com.omni.marketplace.client.screen;

import com.omni.marketplace.client.gui.MarketTheme;
import com.omni.marketplace.network.MarketPackets.BuyMasterOfferC2S;
import com.omni.marketplace.registry.ModRegistry;
import com.omni.marketplace.util.EmeraldHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

public class MerchantMasterScreen extends Screen {

    private int pocketEmeralds;
    private int bagEmeralds;
    private int vaultEmeralds;
    private boolean hasLicense;
    private int bankRows;

    private ItemStack hoveredTooltipStack = ItemStack.EMPTY;
    private Component hoveredTooltip = null;

    private static final ItemStack LICENSE_STACK = new ItemStack(ModRegistry.MERCHANTS_LICENSE.get());
    private static final ItemStack BOOK_STACK = new ItemStack(ModRegistry.MARKETPLACE_TRANSCEIVER.get());
    private static final ItemStack CHEST_STACK = new ItemStack(Items.CHEST);
    private static final ItemStack EMERALD_STACK = new ItemStack(Items.EMERALD);

    public MerchantMasterScreen(int pocketEmeralds, int bagEmeralds, int vaultEmeralds, boolean hasLicense, int bankRows) {
        super(Component.literal("Grand Merchant Master"));
        this.pocketEmeralds = pocketEmeralds;
        this.bagEmeralds = bagEmeralds;
        this.vaultEmeralds = vaultEmeralds;
        this.hasLicense = hasLicense;
        this.bankRows = bankRows;
    }

    public void updateData(int pocketEmeralds, int bagEmeralds, int vaultEmeralds, boolean hasLicense, int bankRows) {
        this.pocketEmeralds = pocketEmeralds;
        this.bagEmeralds = bagEmeralds;
        this.vaultEmeralds = vaultEmeralds;
        this.hasLicense = hasLicense;
        this.bankRows = bankRows;
    }

    public void updateEmeralds(int pocketEmeralds, int vaultEmeralds) {
        this.pocketEmeralds = pocketEmeralds;
        this.vaultEmeralds = vaultEmeralds;
    }

    public static int getUpgradePrice(int currentRows) {
        return switch (currentRows) {
            case 2 -> 300;
            case 3 -> 500;
            case 4 -> 700;
            case 5 -> 999;
            default -> -1;
        };
    }

    private int getSpendableEmeralds() {
        return pocketEmeralds + bagEmeralds;
    }

    private boolean playerHoldsUnconsumedDeed() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
            if (mc.player.getInventory().getItem(i).is(ModRegistry.MERCHANTS_LICENSE.get())) {
                return true;
            }
        }
        return false;
    }

    private int getPanelW() { return Math.min(500, Math.max(320, this.width - 24)); }
    private int getPanelH() { return Math.min(280, Math.max(216, this.height - 16)); }
    private int getPanelX() { return (this.width - getPanelW()) / 2; }
    private int getPanelY() { return (this.height - getPanelH()) / 2; }
    private int cardX() { return getPanelX() + 12; }
    private int cardW() { return getPanelW() - 24; }
    private int cardGap() {
        int avail = getPanelH() - 82;
        return (avail >= 166) ? 6 : ((avail >= 145) ? 4 : 2);
    }
    private int cardH() {
        int avail = getPanelH() - 82;
        return Math.max(42, (avail - (cardGap() * 2)) / 3);
    }
    private int card1Y() { return getPanelY() + 52; }
    private int card2Y() { return card1Y() + cardH() + cardGap(); }
    private int card3Y() { return card2Y() + cardH() + cardGap(); }
    private int getBtnW() { return Math.min(112, Math.max(88, cardW() / 4)); }
    private int getBtnH() { return Math.min(26, Math.max(20, cardH() - 24)); }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fillGradient(0, 0, this.width, this.height, 0x99000000, 0xBB000000);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        this.hoveredTooltipStack = ItemStack.EMPTY;
        this.hoveredTooltip = null;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            this.pocketEmeralds = EmeraldHelper.getPocketEmeralds(mc.player);
            this.bagEmeralds = EmeraldHelper.getRawEmeralds(mc.player) + (EmeraldHelper.getEmeraldBlockItems(mc.player) * 9);
            this.vaultEmeralds = EmeraldHelper.getVaultEmeralds(mc.player);
        }

        int panelX = getPanelX();
        int panelY = getPanelY();
        int panelW = getPanelW();
        int panelH = getPanelH();

        MarketTheme.drawMedievalFrame(graphics, panelX, panelY, panelW, panelH);

        // Header bar
        graphics.fill(panelX + 2, panelY + 2, panelX + panelW - 2, panelY + 25, MarketTheme.PANEL_HEADER_BG);
        graphics.hLine(panelX + 2, panelX + panelW - 3, panelY + 25, MarketTheme.PANEL_BORDER_GOLD);
        graphics.drawCenteredString(font, "❖ §6GRAND IMPERIAL MERCHANT MASTER", panelX + panelW / 2, panelY + 6, MarketTheme.TEXT_GOLD);
        graphics.drawCenteredString(font, "§7Royal Charter Registry & Mercantile Overseer", panelX + panelW / 2, panelY + 15, MarketTheme.TEXT_SECONDARY);

        // Funds & Charter Bar
        int barX = panelX + 12;
        int barY = panelY + 28;
        int barW = panelW - 24;
        int barH = 20;

        MarketTheme.drawMedievalCard(graphics, barX, barY, barW, barH, MarketTheme.SLOT_BG);
        graphics.renderItem(EMERALD_STACK, barX + 3, barY + 2);

        int spendable = getSpendableEmeralds();
        String fundsText = String.format("§7Spendable: §a%,d §f❇%s", spendable,
                vaultEmeralds > 0 ? String.format("  §8(Vault: %,d)", vaultEmeralds) : "");
        String licText = hasLicense ? "§a✔ LICENSED MERCHANT" : (playerHoldsUnconsumedDeed() ? "§e★ DEED IN BAG" : "§c✖ UNLICENSED");
        int licW = font.width(licText);
        graphics.drawString(font, MarketTheme.trimText(font, fundsText, barW - licW - 34), barX + 22, barY + 6, 0xFFFFFF, false);
        graphics.drawString(font, licText, barX + barW - licW - 8, barY + 6, hasLicense ? MarketTheme.TEXT_SUCCESS : MarketTheme.TEXT_ERROR, false);

        if (MarketTheme.isInside(mouseX, mouseY, barX, barY, barW, barH)) {
            this.hoveredTooltip = Component.literal(String.format(
                    "§6Emerald Wealth Breakdown\n§7Pocket Pouch: §a%,d §7/ 999\n§7Inventory Bag: §b%,d\n§7Bank Vault Reserve: §e%,d §8(Withdraw at Banker)",
                    pocketEmeralds, bagEmeralds, vaultEmeralds));
        }

        // Offer 1: Imperial Merchant License
        renderOfferCard(graphics, mouseX, mouseY,
                cardX(), card1Y(), cardW(), cardH(),
                LICENSE_STACK,
                "§6❖ Imperial Merchant License",
                "§7Permanent royal charter to sell goods.",
                "§7Unlocks selling & Trading Post dispatch.",
                "§ePrice: §a576 Emeralds §7(64 Blocks)",
                1);

        // Offer 2: Trader's Dispatch Book
        renderOfferCard(graphics, mouseX, mouseY,
                cardX(), card2Y(), cardW(), cardH(),
                BOOK_STACK,
                "§6❖ Trader's Dispatch Book",
                "§7Summon an express Trading Post Merchant",
                "§7anywhere in the wild for 10 minutes.",
                "§ePrice: §a200 Emeralds §7(22 Blocks + 2)",
                2);

        // Offer 3: Imperial Vault Expansion
        int upgradePrice = getUpgradePrice(bankRows);
        String priceStr = bankRows >= 6 ? "§a✔ Maximum Vault Capacity (54 Slots)"
                : String.format("§ePrice: §a%d Emeralds §7(%d Blocks%s)",
                        upgradePrice, upgradePrice / 9, upgradePrice % 9 == 0 ? "" : " + " + (upgradePrice % 9));
        String desc2Str = String.format("§7Current Vault: §e%d / 54 Slots §8(%d/6 Rows)", bankRows * 9, bankRows);

        renderOfferCard(graphics, mouseX, mouseY,
                cardX(), card3Y(), cardW(), cardH(),
                CHEST_STACK,
                "§6❖ Imperial Vault Expansion",
                "§7Permanently adds +1 row (9 slots) to Bank Vault.",
                desc2Str,
                priceStr,
                3);

        // Close Button
        int closeW = 96;
        int closeH = 18;
        int closeX = panelX + (panelW - closeW) / 2;
        int closeY = panelY + panelH - 22;
        boolean closeHov = MarketTheme.isInside(mouseX, mouseY, closeX, closeY, closeW, closeH);
        MarketTheme.drawBevelButton(graphics, font, closeX, closeY, closeW, closeH, "Close",
                MarketTheme.BTN_DEFAULT, MarketTheme.BTN_DEFAULT_HOVER, MarketTheme.PANEL_BORDER,
                MarketTheme.TEXT_PRIMARY, closeHov, true);

        if (!this.hoveredTooltipStack.isEmpty()) {
            graphics.renderTooltip(font, this.hoveredTooltipStack, mouseX, mouseY);
        } else if (this.hoveredTooltip != null) {
            graphics.renderTooltip(font, this.hoveredTooltip, mouseX, mouseY);
        }
    }

    private void renderOfferCard(GuiGraphics graphics, int mouseX, int mouseY,
                                 int x, int y, int width, int height,
                                 ItemStack item, String title, String desc1, String desc2, String price, int offerId) {
        MarketTheme.drawMedievalCard(graphics, x, y, width, height, 0x30000000);

        int iconBoxW = 36;
        int iconBoxH = 36;
        int iconBoxX = x + 6;
        int iconBoxY = y + (height - iconBoxH) / 2;

        MarketTheme.drawMedievalCard(graphics, iconBoxX, iconBoxY, iconBoxW, iconBoxH, MarketTheme.SLOT_BG);
        graphics.renderOutline(iconBoxX, iconBoxY, iconBoxW, iconBoxH, MarketTheme.PANEL_BORDER_GOLD);
        graphics.renderItem(item, iconBoxX + 10, iconBoxY + 10);

        if (MarketTheme.isInside(mouseX, mouseY, iconBoxX, iconBoxY, iconBoxW, iconBoxH)) {
            this.hoveredTooltipStack = item;
        }

        int btnW = getBtnW();
        int btnH = getBtnH();
        int btnX = x + width - btnW - 8;
        int btnY = y + (height - btnH) / 2;

        int textX = x + 48;
        int maxTextW = btnX - textX - 8;
        int lineGap = (height >= 54) ? 11 : 10;
        int startY = (height >= 54) ? (y + 5) : (y + 3);

        graphics.drawString(font, MarketTheme.trimText(font, title, maxTextW), textX, startY, MarketTheme.TEXT_GOLD, false);
        graphics.drawString(font, MarketTheme.trimText(font, desc1, maxTextW), textX, startY + lineGap, MarketTheme.TEXT_SECONDARY, false);
        graphics.drawString(font, MarketTheme.trimText(font, desc2, maxTextW), textX, startY + lineGap * 2, MarketTheme.TEXT_MUTED, false);
        graphics.drawString(font, MarketTheme.trimText(font, price, maxTextW), textX, startY + lineGap * 3, MarketTheme.TEXT_PRIMARY, false);

        boolean btnHov = MarketTheme.isInside(mouseX, mouseY, btnX, btnY, btnW, btnH);
        int spendable = getSpendableEmeralds();

        if (offerId == 1) {
            if (hasLicense) {
                MarketTheme.drawBevelButton(graphics, font, btnX, btnY, btnW, btnH, "✔ Active Charter",
                        0xFF142418, 0xFF142418, 0xFF2E7D32, MarketTheme.TEXT_SUCCESS, false, false);
            } else if (playerHoldsUnconsumedDeed()) {
                MarketTheme.drawBevelButton(graphics, font, btnX, btnY, btnW, btnH, "✦ Activate Deed",
                        MarketTheme.BTN_ACCENT, MarketTheme.BTN_ACCENT_HOVER, MarketTheme.PANEL_CORNER_GOLD,
                        0xFFFFFFFF, btnHov, true);
            } else if (spendable >= 576) {
                MarketTheme.drawBevelButton(graphics, font, btnX, btnY, btnW, btnH, "Purchase (576)",
                        MarketTheme.BTN_PRIMARY, MarketTheme.BTN_PRIMARY_HOVER, MarketTheme.PANEL_BORDER_GOLD,
                        MarketTheme.TEXT_GOLD, btnHov, true);
            } else {
                MarketTheme.drawBevelButton(graphics, font, btnX, btnY, btnW, btnH, "Need 576 ❇",
                        MarketTheme.BTN_DISABLED, MarketTheme.BTN_DISABLED, MarketTheme.BTN_DISABLED_BORDER,
                        MarketTheme.TEXT_ERROR, false, false);
            }
        } else if (offerId == 2) {
            boolean canBuy = spendable >= 200;
            MarketTheme.drawBevelButton(graphics, font, btnX, btnY, btnW, btnH,
                    canBuy ? "Purchase (200)" : "Need 200 ❇",
                    canBuy ? MarketTheme.BTN_ACCENT : MarketTheme.BTN_DISABLED,
                    MarketTheme.BTN_ACCENT_HOVER,
                    canBuy ? MarketTheme.PANEL_BORDER_GOLD : MarketTheme.BTN_DISABLED_BORDER,
                    canBuy ? 0xFFFFFFFF : MarketTheme.TEXT_ERROR, btnHov && canBuy, canBuy);
        } else if (offerId == 3) {
            int upgradeCost = getUpgradePrice(bankRows);
            if (bankRows >= 6) {
                MarketTheme.drawBevelButton(graphics, font, btnX, btnY, btnW, btnH, "✔ Max (54 Slots)",
                        0xFF142418, 0xFF142418, 0xFF2E7D32, MarketTheme.TEXT_SUCCESS, false, false);
            } else {
                boolean canBuy = spendable >= upgradeCost;
                MarketTheme.drawBevelButton(graphics, font, btnX, btnY, btnW, btnH,
                        canBuy ? "Expand Vault" : String.format("Need %d ❇", upgradeCost),
                        canBuy ? MarketTheme.BTN_PRIMARY : MarketTheme.BTN_DISABLED,
                        MarketTheme.BTN_PRIMARY_HOVER,
                        canBuy ? MarketTheme.PANEL_BORDER_GOLD : MarketTheme.BTN_DISABLED_BORDER,
                        canBuy ? MarketTheme.TEXT_GOLD : MarketTheme.TEXT_ERROR, btnHov && canBuy, canBuy);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int btnW = getBtnW();
            int btnH = getBtnH();
            int spendable = getSpendableEmeralds();

            // Offer 1
            int b1X = cardX() + cardW() - btnW - 8;
            int b1Y = card1Y() + (cardH() - btnH) / 2;
            if (MarketTheme.isInside(mouseX, mouseY, b1X, b1Y, btnW, btnH)) {
                if (hasLicense) {
                    return true;
                } else if (playerHoldsUnconsumedDeed()) {
                    playClickSound();
                    PacketDistributor.sendToServer(new BuyMasterOfferC2S(4));
                    return true;
                } else if (spendable >= 576) {
                    playClickSound();
                    PacketDistributor.sendToServer(new BuyMasterOfferC2S(1));
                    return true;
                } else {
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1.0F));
                    return true;
                }
            }

            // Offer 2
            int b2X = cardX() + cardW() - btnW - 8;
            int b2Y = card2Y() + (cardH() - btnH) / 2;
            if (MarketTheme.isInside(mouseX, mouseY, b2X, b2Y, btnW, btnH)) {
                if (spendable >= 200) {
                    playClickSound();
                    PacketDistributor.sendToServer(new BuyMasterOfferC2S(2));
                } else {
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1.0F));
                }
                return true;
            }

            // Offer 3
            int b3X = cardX() + cardW() - btnW - 8;
            int b3Y = card3Y() + (cardH() - btnH) / 2;
            if (MarketTheme.isInside(mouseX, mouseY, b3X, b3Y, btnW, btnH)) {
                int upgradeCost = getUpgradePrice(bankRows);
                if (bankRows < 6 && spendable >= upgradeCost) {
                    playClickSound();
                    PacketDistributor.sendToServer(new BuyMasterOfferC2S(3));
                } else if (bankRows < 6) {
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1.0F));
                }
                return true;
            }

            // Close
            int closeW = 96;
            int closeH = 18;
            int closeX = getPanelX() + (getPanelW() - closeW) / 2;
            int closeY = getPanelY() + getPanelH() - 22;
            if (MarketTheme.isInside(mouseX, mouseY, closeX, closeY, closeW, closeH)) {
                playClickSound();
                this.onClose();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void playClickSound() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
