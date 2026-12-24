package com.omni.marketplace.client.gui.view;

import com.omni.marketplace.catalog.CategoryDef;
import com.omni.marketplace.client.gui.MarketTheme;
import com.omni.marketplace.client.screen.MarketplaceScreen;
import com.omni.marketplace.registry.ModRegistry;
import com.omni.marketplace.util.LicenseHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class SellTabView {

    private int hoveredSlotIndex = -1;

    private record Layout(int gridStartX, int gridStartY, int hotbarY, int slotSize, int inspectorX, int inspectorY, int inspectorW, int inspectorH, boolean sideBySide) {}

    private Layout computeLayout(MarketplaceScreen host) {
        int slotSize = 22;
        int bagW = 9 * slotSize; // 198px
        int bagH = (4 * slotSize) + 18;
        boolean sideBySide = host.contentW >= 430;

        int gridStartX;
        int gridStartY;
        int inspectorX;
        int inspectorY;
        int inspectorW;
        int inspectorH;

        if (sideBySide) {
            int gap = 14;
            int totalW = bagW + 12 + gap + 190;
            int originX = host.contentX + Math.max(8, (host.contentW - totalW) / 2);
            gridStartX = originX + 6;
            gridStartY = host.contentY + 34;
            inspectorX = gridStartX + bagW + 6 + gap;
            inspectorY = gridStartY - 6;
            inspectorW = Math.max(160, (host.contentX + host.contentW - 8) - inspectorX);
            inspectorH = bagH;
        } else {
            gridStartX = host.contentX + (host.contentW - bagW) / 2;
            gridStartY = host.contentY + 34;
            inspectorX = host.contentX + 8;
            inspectorY = gridStartY + bagH + 4;
            inspectorW = host.contentW - 16;
            inspectorH = Math.max(40, (host.contentY + host.contentH) - inspectorY - 4);
        }

        int hotbarY = gridStartY + (3 * slotSize) + 6;
        return new Layout(gridStartX, gridStartY, hotbarY, slotSize, inspectorX, inspectorY, inspectorW, inspectorH, sideBySide);
    }

    public void render(MarketplaceScreen host, GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        boolean licensed = LicenseHelper.hasLicense(mc.player);
        graphics.drawString(font, Component.literal(MarketTheme.trimText(font, "❖ §6MERCHANT'S INVENTORY BAG — SELECT GOOD TO LIST", host.contentW - 24)),
                host.contentX + 12, host.contentY + 6, MarketTheme.TEXT_TITLE, false);

        if (!licensed) {
            graphics.drawString(font, Component.literal(MarketTheme.trimText(font,
                    "§cMerchant License required to sell. Visit the Grand Merchant Master (576 Emeralds).", host.contentW - 24)),
                    host.contentX + 12, host.contentY + 18, MarketTheme.TEXT_ERROR, false);
        } else {
            graphics.drawString(font, Component.literal(MarketTheme.trimText(font,
                    "§7Click any tradeable item to configure price, instant-sell to bids, or place a listing.", host.contentW - 24)),
                    host.contentX + 12, host.contentY + 18, MarketTheme.TEXT_SECONDARY, false);
        }

        Layout l = computeLayout(host);
        int bagW = 9 * l.slotSize;
        int bagH = (4 * l.slotSize) + 8;
        MarketTheme.drawMedievalCard(graphics, l.gridStartX - 6, l.gridStartY - 6, bagW + 12, bagH + 12, MarketTheme.SLOT_BG);

        Inventory inv = mc.player.getInventory();
        this.hoveredSlotIndex = -1;
        ItemStack hoveredStack = ItemStack.EMPTY;

        // Main inventory 9..35
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int slotIndex = 9 + (row * 9) + col;
                int x = l.gridStartX + (col * l.slotSize);
                int y = l.gridStartY + (row * l.slotSize);
                ItemStack s = renderBagSlot(host, graphics, font, inv, slotIndex, x, y, l.slotSize, mouseX, mouseY);
                if (!s.isEmpty()) hoveredStack = s;
            }
        }

        // Hotbar divider
        graphics.fill(l.gridStartX - 2, l.hotbarY - 3, l.gridStartX + bagW + 2, l.hotbarY - 2, MarketTheme.PANEL_BORDER_GOLD);

        // Hotbar 0..8
        for (int col = 0; col < 9; col++) {
            int x = l.gridStartX + (col * l.slotSize);
            ItemStack s = renderBagSlot(host, graphics, font, inv, col, x, l.hotbarY, l.slotSize, mouseX, mouseY);
            if (!s.isEmpty()) hoveredStack = s;
        }

        // Right/Bottom Inspector Panel
        renderInspector(graphics, font, inv, l, hoveredStack, licensed);
    }

    private ItemStack renderBagSlot(MarketplaceScreen host, GuiGraphics graphics, Font font, Inventory inv,
                                    int slotIndex, int x, int y, int slotSize, int mouseX, int mouseY) {
        boolean hovered = MarketTheme.isInside(mouseX, mouseY, x, y, slotSize - 2, slotSize - 2);
        boolean selected = (host.getSelectedInventorySlot() == slotIndex);

        MarketTheme.drawItemSlot(graphics, x, y, slotSize - 2, hovered, selected);

        ItemStack stack = inv.getItem(slotIndex);
        if (!stack.isEmpty()) {
            graphics.renderItem(stack, x + 2, y + 2);
            graphics.renderItemDecorations(font, stack, x + 2, y + 2);

            boolean isLicense = stack.is(ModRegistry.MERCHANTS_LICENSE.get());
            boolean isEmerald = CategoryDef.isEmeraldCurrency(stack.getItem());
            if (isLicense || isEmerald) {
                graphics.fill(x + 1, y + 1, x + slotSize - 3, y + slotSize - 3, 0x552A0808);
                graphics.renderOutline(x, y, slotSize - 2, slotSize - 2, isLicense ? 0xFFFF4444 : 0xFF55FF55);
            } else if (stack.isDamaged()) {
                graphics.fill(x + slotSize - 5, y + 2, x + slotSize - 3, y + 4, 0xFFFFAA00);
            }

            if (hovered) {
                this.hoveredSlotIndex = slotIndex;
                host.setHoveredTooltip(stack);
                return stack;
            }
        } else if (hovered) {
            this.hoveredSlotIndex = slotIndex;
        }
        return ItemStack.EMPTY;
    }

    private void renderInspector(GuiGraphics graphics, Font font, Inventory inv, Layout l, ItemStack hoveredStack, boolean licensed) {
        MarketTheme.drawMedievalCard(graphics, l.inspectorX, l.inspectorY, l.inspectorW, l.inspectorH, 0xD0121116);
        int x = l.inspectorX + 8;
        int y = l.inspectorY + 7;
        int maxW = l.inspectorW - 16;

        graphics.drawString(font, Component.literal("❖ §6BAG INSPECTOR"), x, y, MarketTheme.TEXT_GOLD, false);
        y += 14;

        if (!hoveredStack.isEmpty()) {
            graphics.fill(x, y, x + 20, y + 20, MarketTheme.SLOT_BORDER);
            graphics.fill(x + 1, y + 1, x + 19, y + 19, MarketTheme.SLOT_BG);
            graphics.renderItem(hoveredStack, x + 2, y + 2);

            String name = hoveredStack.getHoverName().getString();
            graphics.drawString(font, Component.literal(MarketTheme.trimText(font, name, maxW - 26)), x + 25, y + 2, MarketTheme.TEXT_GOLD, false);

            int totalInBag = countMatching(inv, hoveredStack);
            graphics.drawString(font, Component.literal("§7Total in bag: §e" + totalInBag), x + 25, y + 12, MarketTheme.TEXT_SECONDARY, false);
            y += 26;

            if (hoveredStack.is(ModRegistry.MERCHANTS_LICENSE.get())) {
                graphics.drawString(font, Component.literal(MarketTheme.trimText(font, "§cSoulbound Deed", maxW)), x, y, MarketTheme.TEXT_ERROR, false);
                y += 11;
                graphics.drawString(font, Component.literal(MarketTheme.trimText(font, "§7Cannot be sold on market.", maxW)), x, y, MarketTheme.TEXT_MUTED, false);
            } else if (CategoryDef.isEmeraldCurrency(hoveredStack.getItem())) {
                graphics.drawString(font, Component.literal(MarketTheme.trimText(font, "§aOfficial Guild Currency", maxW)), x, y, MarketTheme.TEXT_SUCCESS, false);
                y += 11;
                graphics.drawString(font, Component.literal(MarketTheme.trimText(font, "§7Use Coin Exchange tab.", maxW)), x, y, MarketTheme.TEXT_MUTED, false);
            } else if (hoveredStack.isDamaged()) {
                graphics.drawString(font, Component.literal(MarketTheme.trimText(font, "§e⚠ Damaged Gear", maxW)), x, y, 0xFFFFAA00, false);
                y += 11;
                graphics.drawString(font, Component.literal(MarketTheme.trimText(font, "§7Custom Sell Listing only.", maxW)), x, y, MarketTheme.TEXT_SECONDARY, false);
            } else if (!licensed) {
                graphics.drawString(font, Component.literal(MarketTheme.trimText(font, "§cLicense Required to Sell", maxW)), x, y, MarketTheme.TEXT_ERROR, false);
            } else {
                graphics.drawString(font, Component.literal(MarketTheme.trimText(font, "§a▶ Click slot to sell / list", maxW)), x, y, MarketTheme.TEXT_SUCCESS, false);
            }
        } else {
            graphics.drawString(font, Component.literal(MarketTheme.trimText(font, "§7Hover any item in your bag", maxW)), x, y, MarketTheme.TEXT_SECONDARY, false);
            y += 11;
            graphics.drawString(font, Component.literal(MarketTheme.trimText(font, "§7to preview stack count.", maxW)), x, y, MarketTheme.TEXT_MUTED, false);
            y += 18;
            graphics.drawString(font, Component.literal(licensed ? "§a✔ Merchant License Active" : "§c✖ Unlicensed"),
                    x, y, licensed ? MarketTheme.TEXT_SUCCESS : MarketTheme.TEXT_ERROR, false);
            if (l.sideBySide && y + 24 < l.inspectorY + l.inspectorH) {
                y += 13;
                graphics.drawString(font, Component.literal(MarketTheme.trimText(font, "§8• Red frame: Soulbound", maxW)), x, y, MarketTheme.TEXT_MUTED, false);
                y += 10;
                graphics.drawString(font, Component.literal(MarketTheme.trimText(font, "§8• Green frame: Currency", maxW)), x, y, MarketTheme.TEXT_MUTED, false);
            }
        }
    }

    private int countMatching(Inventory inv, ItemStack template) {
        int total = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, template)) {
                total += s.getCount();
            }
        }
        return total;
    }

    public boolean mouseClicked(MarketplaceScreen host, double mouseX, double mouseY, int button) {
        if (button != 0) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;

        Layout l = computeLayout(host);
        Inventory inv = mc.player.getInventory();

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int slotIndex = 9 + (row * 9) + col;
                int x = l.gridStartX + (col * l.slotSize);
                int y = l.gridStartY + (row * l.slotSize);
                if (MarketTheme.isInside(mouseX, mouseY, x, y, l.slotSize - 2, l.slotSize - 2)) {
                    return handleSlotClick(host, mc, inv, slotIndex);
                }
            }
        }

        for (int col = 0; col < 9; col++) {
            int x = l.gridStartX + (col * l.slotSize);
            if (MarketTheme.isInside(mouseX, mouseY, x, l.hotbarY, l.slotSize - 2, l.slotSize - 2)) {
                return handleSlotClick(host, mc, inv, col);
            }
        }
        return false;
    }

    private boolean handleSlotClick(MarketplaceScreen host, Minecraft mc, Inventory inv, int slotIndex) {
        ItemStack stack = inv.getItem(slotIndex);
        if (stack.isEmpty()) return false;

        if (stack.is(ModRegistry.MERCHANTS_LICENSE.get())) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1.0F));
            host.showNotification(false, "The Imperial Merchant License is soulbound and cannot be sold!");
            return true;
        }
        if (CategoryDef.isEmeraldCurrency(stack.getItem())) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1.0F));
            host.showNotification(false, "Emeralds are currency! Use the Coin Exchange tab instead.");
            return true;
        }

        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        host.openTradeDialogForInventory(stack, slotIndex);
        return true;
    }
}
