package com.omni.marketplace.client.gui.view;

import com.omni.marketplace.catalog.CategoryDef;
import com.omni.marketplace.catalog.PriceEngine;
import com.omni.marketplace.client.FavoritesClientState;
import com.omni.marketplace.client.gui.MarketTheme;
import com.omni.marketplace.client.screen.MarketplaceScreen;
import com.omni.marketplace.network.MarketPackets.CatalogEntry;
import com.omni.marketplace.network.MarketPackets.CreateBuyOrderC2S;
import com.omni.marketplace.network.MarketPackets.CreateListingC2S;
import com.omni.marketplace.network.MarketPackets.InstantBuyC2S;
import com.omni.marketplace.network.MarketPackets.InstantSellC2S;
import com.omni.marketplace.network.MarketPackets.ItemAnalytics;
import com.omni.marketplace.network.MarketPackets.OrderEntry;
import com.omni.marketplace.network.MarketPackets.ToggleFavoriteC2S;
import com.omni.marketplace.util.CurrencyUtils;
import com.omni.marketplace.util.ItemSerializer;
import com.omni.marketplace.util.LicenseHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class TradeModal {

    public enum HoldAction {
        NONE,
        PLUS_PRICE,
        MINUS_PRICE
    }

    private HoldAction activeHold = HoldAction.NONE;
    private long holdStartTime = 0L;
    private long lastHoldStepTime = 0L;

    public void resetHold() {
        this.activeHold = HoldAction.NONE;
    }

    private record Layout(
            int x, int y, int w, int h,
            int closeX, int closeY,
            int starX, int starY,
            int statsY,
            int bookY, int bookH, int bookRows, boolean showBook,
            int modeY, int modeBtnW,
            int instantY,
            int qtyY, int qtyMinusX, int qtyBoxX, int qtyPlusX, int p1X, int p16X, int p64X, int pMaxX,
            int presetY, int presetBtnW,
            int priceY, int goldX, int silverX, int copperX,
            int btnMinus1sX, int btnMinus5cX, int btnPlus5cX, int btnPlus1sX,
            int feeY, int feeH,
            int footerY, int backW, int submitX, int submitW
    ) {}

    private Layout computeLayout(int screenW, int screenH) {
        int w = Math.min(436, Math.max(310, screenW - 16));
        int h = Math.min(312, Math.max(222, screenH - 12));
        int x = Math.max(4, (screenW - w) / 2);
        int y = Math.max(4, (screenH - h) / 2);

        boolean showBook = h >= 268;
        int bookRows = h >= 298 ? 3 : 2;
        int bookH = showBook ? (14 + bookRows * 13 + 3) : 0;

        int closeX = x + w - 18;
        int closeY = y + 5;
        int starX = closeX - 16;
        int starY = y + 5;
        int statsY = y + 42;
        int bookY = statsY + 18;

        int modeY = showBook ? (bookY + bookH + 4) : (statsY + 20);
        int modeBtnW = (w - 22) / 2;
        int instantY = modeY + 19;
        int qtyY = instantY + 19;

        int qtyMinusX = x + 36;
        int qtyBoxX = qtyMinusX + 15;
        int qtyPlusX = qtyBoxX + 32;
        int p1X = qtyPlusX + 17;
        int p16X = p1X + 18;
        int p64X = p16X + 22;
        int pMaxX = p64X + 22;

        int presetY = qtyY + 18;
        int presetBtnW = Math.min(72, (w - 66) / 3);

        int priceY = presetY + 16;
        int goldX = x + 42;
        int silverX = goldX + 48;
        int copperX = silverX + 44;

        int rightEnd = x + w - 8;
        int btnPlus1sX = rightEnd - 28;
        int btnPlus5cX = btnPlus1sX - 33;
        int btnMinus5cX = btnPlus5cX - 33;
        int btnMinus1sX = btnMinus5cX - 29;

        int footerY = y + h - 22;
        int feeY = priceY + 18;
        int feeH = Math.max(24, footerY - feeY - 4);

        int backW = 68;
        int submitX = x + 12 + backW;
        int submitW = w - 20 - backW;

        return new Layout(
                x, y, w, h,
                closeX, closeY,
                starX, starY,
                statsY,
                bookY, bookH, bookRows, showBook,
                modeY, modeBtnW,
                instantY,
                qtyY, qtyMinusX, qtyBoxX, qtyPlusX, p1X, p16X, p64X, pMaxX,
                presetY, presetBtnW,
                priceY, goldX, silverX, copperX,
                btnMinus1sX, btnMinus5cX, btnPlus5cX, btnPlus1sX,
                feeY, feeH,
                footerY, backW, submitX, submitW
        );
    }

    public void updateHoldRepeat(MarketplaceScreen host, double mouseX, double mouseY) {
        if (this.activeHold == HoldAction.NONE) return;

        long window = Minecraft.getInstance().getWindow().getWindow();
        if (GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) != GLFW.GLFW_PRESS) {
            this.activeHold = HoldAction.NONE;
            return;
        }

        Layout l = computeLayout(host.width, host.height);
        if (this.activeHold == HoldAction.MINUS_PRICE) {
            if (!MarketTheme.isInside(mouseX, mouseY, l.btnMinus5cX, l.priceY + 1, 31, 14)) {
                this.activeHold = HoldAction.NONE;
                return;
            }
        } else if (this.activeHold == HoldAction.PLUS_PRICE) {
            if (!MarketTheme.isInside(mouseX, mouseY, l.btnPlus5cX, l.priceY + 1, 31, 14)) {
                this.activeHold = HoldAction.NONE;
                return;
            }
        }

        long now = System.currentTimeMillis();
        long heldDuration = now - this.holdStartTime;
        if (heldDuration >= 3000L) {
            long stepInterval = 100L;
            if (this.lastHoldStepTime < this.holdStartTime + 3000L) {
                this.lastHoldStepTime = this.holdStartTime + 3000L;
            }
            long elapsed = now - this.lastHoldStepTime;
            if (elapsed >= stepInterval) {
                long steps = elapsed / stepInterval;
                long delta = steps * 5L;
                this.lastHoldStepTime += steps * stepInterval;
                host.adjustPriceByCopper(this.activeHold == HoldAction.PLUS_PRICE ? delta : -delta);
            }
        }
    }

    private record InstantPreview(int fillableQty, long totalCopper, boolean hasOrders) {}

    private InstantPreview computeInstantBuyPreview(MarketplaceScreen host, String playerName, int wantedQty) {
        List<OrderEntry> asks = host.getCurrentAsks();
        if (!asks.isEmpty()) {
            int rem = wantedQty;
            int filled = 0;
            long total = 0L;
            boolean anyForeign = false;
            for (OrderEntry ask : asks) {
                if (ask.ownerName() != null && ask.ownerName().equalsIgnoreCase(playerName)) continue;
                anyForeign = true;
                int take = Math.min(rem, ask.quantity());
                total += ask.unitPrice() * (long) take;
                filled += take;
                rem -= take;
                if (rem <= 0) break;
            }
            if (anyForeign) {
                return new InstantPreview(filled, total, true);
            }
        }
        CatalogEntry entry = host.getSelectedCatalogEntry();
        if (entry != null && entry.lowestSell() > 0 && asks.isEmpty()) {
            int avail = Math.min(wantedQty, Math.max(1, entry.supply()));
            return new InstantPreview(avail, entry.lowestSell() * (long) avail, true);
        }
        return new InstantPreview(0, 0L, false);
    }

    private InstantPreview computeInstantSellPreview(MarketplaceScreen host, String playerName, int wantedQty) {
        List<OrderEntry> bids = host.getCurrentBids();
        if (!bids.isEmpty()) {
            int rem = wantedQty;
            int filled = 0;
            long totalNet = 0L;
            boolean anyForeign = false;
            for (OrderEntry bid : bids) {
                if (bid.ownerName() != null && bid.ownerName().equalsIgnoreCase(playerName)) continue;
                anyForeign = true;
                int take = Math.min(rem, bid.quantity());
                long gross = bid.unitPrice() * (long) take;
                long fee = CurrencyUtils.calculateExchangeFee(bid.unitPrice(), take);
                totalNet += Math.max(0L, gross - fee);
                filled += take;
                rem -= take;
                if (rem <= 0) break;
            }
            if (anyForeign) {
                return new InstantPreview(filled, totalNet, true);
            }
        }
        CatalogEntry entry = host.getSelectedCatalogEntry();
        if (entry != null && entry.highestBuy() > 0 && bids.isEmpty()) {
            int avail = Math.min(wantedQty, Math.max(1, entry.demand()));
            return new InstantPreview(avail, PriceEngine.calculateRealProfit(entry.highestBuy(), avail, true), true);
        }
        return new InstantPreview(0, 0L, false);
    }

    private String getSelectedItemId(MarketplaceScreen host) {
        if (host.getSelectedCatalogEntry() != null) return host.getSelectedCatalogEntry().itemId();
        if (!host.getSelectedStack().isEmpty()) return BuiltInRegistries.ITEM.getKey(host.getSelectedStack().getItem()).toString();
        return "";
    }

    private int countInBag(Minecraft mc, String itemId, ItemStack preferredStack) {
        if (mc.player == null || itemId.isEmpty()) return 0;
        Inventory inv = mc.player.getInventory();
        int total = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.isEmpty()) continue;
            if (!preferredStack.isEmpty() && hostUsesSpecificStack(preferredStack)) {
                if (ItemStack.isSameItemSameComponents(s, preferredStack)) total += s.getCount();
            } else if (BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(itemId)) {
                total += s.getCount();
            }
        }
        return total;
    }

    private boolean hostUsesSpecificStack(ItemStack stack) {
        return stack.isDamaged() || !stack.getComponentsPatch().isEmpty();
    }

    private ItemStack findBagSample(Minecraft mc, MarketplaceScreen host, String itemId) {
        if (mc.player == null) return ItemStack.EMPTY;
        int slot = host.getSelectedInventorySlot();
        if (slot >= 0 && slot < mc.player.getInventory().getContainerSize()) {
            ItemStack s = mc.player.getInventory().getItem(slot);
            if (!s.isEmpty()) return s;
        }
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
            ItemStack s = mc.player.getInventory().getItem(i);
            if (!s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(itemId)) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    public void render(MarketplaceScreen host, GuiGraphics graphics, Font font, int mouseX, int mouseY, float partialTicks) {
        Minecraft mc = Minecraft.getInstance();
        Layout l = computeLayout(host.width, host.height);
        String itemId = getSelectedItemId(host);
        String playerName = mc.player != null ? mc.player.getScoreboardName() : "";

        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 300.0F);

        // Backdrop scrim & Frame
        graphics.fill(0, 0, host.width, host.height, 0x90000000);
        MarketTheme.drawMedievalFrame(graphics, l.x, l.y, l.w, l.h);

        // Header
        String titleText = host.isTradeIsBuy() ? "❖ §6PLACE BUY ORDER / BUY" : "❖ §6CREATE SELL LISTING / SELL";
        graphics.drawString(font, Component.literal(MarketTheme.trimText(font, titleText, l.w - 50)), l.x + 10, l.y + 7, MarketTheme.TEXT_TITLE, false);

        // Watchlist star toggle
        boolean isFav = FavoritesClientState.isFavorite(itemId);
        boolean starHov = MarketTheme.isInside(mouseX, mouseY, l.starX, l.starY, 13, 13);
        graphics.fill(l.starX, l.starY, l.starX + 13, l.starY + 13, starHov ? MarketTheme.BTN_DEFAULT_HOVER : MarketTheme.SLOT_BG);
        graphics.drawCenteredString(font, Component.literal(isFav ? "§6★" : "§7☆"), l.starX + 6, l.starY + 2, isFav ? MarketTheme.TEXT_GOLD : MarketTheme.TEXT_SECONDARY);
        if (starHov) host.setHoveredTooltip(Component.literal(isFav ? "§cRemove from Watchlist" : "§6★ Add to Watchlist"));

        // Close button
        boolean closeHov = MarketTheme.isInside(mouseX, mouseY, l.closeX, l.closeY, 13, 13);
        graphics.fill(l.closeX, l.closeY, l.closeX + 13, l.closeY + 13, closeHov ? MarketTheme.BTN_DANGER_HOVER : MarketTheme.SLOT_BG);
        graphics.drawCenteredString(font, Component.literal("✕"), l.closeX + 6, l.closeY + 2, closeHov ? 0xFFFFFF : MarketTheme.TEXT_SECONDARY);

        // Selected item header
        int iconX = l.x + 10;
        int iconY = l.y + 20;
        MarketTheme.drawItemSlot(graphics, iconX - 1, iconY - 1, 20, false, false);
        if (!host.getSelectedStack().isEmpty()) {
            graphics.renderItem(host.getSelectedStack(), iconX + 1, iconY + 1);
            if (MarketTheme.isInside(mouseX, mouseY, iconX, iconY, 18, 18)) {
                host.setHoveredTooltip(host.getSelectedStack());
            }
        }

        String itemName = !host.getSelectedStack().isEmpty() ? host.getSelectedStack().getHoverName().getString() : itemId;
        graphics.drawString(font, Component.literal("§6" + MarketTheme.trimText(font, itemName, l.w - 50)), l.x + 35, l.y + 20, MarketTheme.TEXT_GOLD, false);

        // Live Best Ask / Bid from order book (falling back to catalog)
        long lowestAsk = !host.getCurrentAsks().isEmpty() ? host.getCurrentAsks().get(0).unitPrice()
                : (host.getSelectedCatalogEntry() != null ? host.getSelectedCatalogEntry().lowestSell() : 0L);
        long highestBid = !host.getCurrentBids().isEmpty() ? host.getCurrentBids().get(0).unitPrice()
                : (host.getSelectedCatalogEntry() != null ? host.getSelectedCatalogEntry().highestBuy() : 0L);
        Item itemObj = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(itemId));
        long suggested = PriceEngine.computeSuggestedPrice(lowestAsk, highestBid, itemObj);

        String askStr = lowestAsk > 0 ? CurrencyUtils.format(lowestAsk) : "§8None";
        String bidStr = highestBid > 0 ? CurrencyUtils.format(highestBid) : "§8None";
        String sugStr = suggested > 0 ? CurrencyUtils.format(suggested) : "§8None";
        String statusStr = "§7Ask: " + askStr + "  §7|  Bid: " + bidStr + "  §7|  Sugg: " + sugStr;
        graphics.drawString(font, Component.literal(MarketTheme.trimText(font, statusStr, l.w - 48)), l.x + 35, l.y + 31, MarketTheme.TEXT_PRIMARY, false);

        // 24h Analytics Ribbon
        int statsW = l.w - 16;
        graphics.fill(l.x + 8, l.statsY, l.x + 8 + statsW, l.statsY + 14, MarketTheme.PANEL_HEADER_BG);
        graphics.fill(l.x + 8, l.statsY, l.x + 8 + statsW, l.statsY + 1, 0x45D4AF37);
        graphics.fill(l.x + 8, l.statsY + 13, l.x + 8 + statsW, l.statsY + 14, 0x45D4AF37);

        String volStr = "0";
        String rangeStr = "§8--";
        String lastStr = "§8--";
        ItemAnalytics analytics = host.getCurrentAnalytics();
        if (analytics != null && analytics.itemId().equals(itemId)) {
            if (analytics.volume24h() > 0) {
                volStr = String.format("%,d", analytics.volume24h());
                rangeStr = CurrencyUtils.format(analytics.minPrice24h()) + "§7-" + CurrencyUtils.format(analytics.maxPrice24h());
            }
            if (analytics.lastTradedPrice() > 0) {
                lastStr = CurrencyUtils.format(analytics.lastTradedPrice());
            }
        }
        String analyticsLine = String.format("§724h Vol: §e%s  §7|  Range: %s  §7|  Last: %s", volStr, rangeStr, lastStr);
        graphics.drawCenteredString(font, Component.literal(MarketTheme.trimText(font, analyticsLine, statsW - 8)), l.x + l.w / 2, l.statsY + 3, MarketTheme.TEXT_PRIMARY);

        // Order Book Depth Mini-Tables
        if (l.showBook) {
            renderOrderBookSection(host, graphics, font, mc, l, mouseX, mouseY);
        }

        // Mode Tabs (Buy vs Sell)
        int bagCount = countInBag(mc, itemId, host.getSelectedStack());
        boolean buyHov = MarketTheme.isInside(mouseX, mouseY, l.x + 8, l.modeY, l.modeBtnW, 16);
        boolean sellHov = MarketTheme.isInside(mouseX, mouseY, l.x + 14 + l.modeBtnW, l.modeY, l.modeBtnW, 16);
        MarketTheme.drawBevelButton(graphics, font, l.x + 8, l.modeY, l.modeBtnW, 16,
                "Buy (Bid) • Purse",
                host.isTradeIsBuy() ? MarketTheme.BTN_PRIMARY : MarketTheme.BTN_DEFAULT,
                MarketTheme.BTN_PRIMARY_HOVER,
                host.isTradeIsBuy() ? MarketTheme.PANEL_CORNER_GOLD : MarketTheme.BTN_DEFAULT_BORDER,
                host.isTradeIsBuy() ? MarketTheme.TEXT_GOLD : MarketTheme.TEXT_SECONDARY,
                buyHov, true);
        MarketTheme.drawBevelButton(graphics, font, l.x + 14 + l.modeBtnW, l.modeY, l.modeBtnW, 16,
                String.format("Sell (Ask) • Bag: %d", bagCount),
                !host.isTradeIsBuy() ? MarketTheme.BTN_ACCENT : MarketTheme.BTN_DEFAULT,
                MarketTheme.BTN_ACCENT_HOVER,
                !host.isTradeIsBuy() ? MarketTheme.PANEL_CORNER_GOLD : MarketTheme.BTN_DEFAULT_BORDER,
                !host.isTradeIsBuy() ? MarketTheme.TEXT_GOLD : MarketTheme.TEXT_SECONDARY,
                sellHov, true);

        // Instant Trade Bar (Exact Multi-Tier Calculation from Order Book!)
        int instBtnW = l.w - 16;
        boolean licensed = LicenseHelper.hasLicense(mc.player);
        ItemStack bagSample = findBagSample(mc, host, itemId);
        if (host.isTradeIsBuy()) {
            InstantPreview prev = computeInstantBuyPreview(host, playerName, host.getTradeQuantity());
            boolean canAfford = prev.hasOrders && prev.fillableQty > 0 && host.getPlayerBalance() >= prev.totalCopper;
            boolean hov = prev.hasOrders && prev.fillableQty > 0 && MarketTheme.isInside(mouseX, mouseY, l.x + 8, l.instantY, instBtnW, 16);
            String label = !prev.hasOrders
                    ? "Instant Buy Unavailable (No Sellers)"
                    : (prev.fillableQty < host.getTradeQuantity()
                    ? String.format("⚡ Instant Buy %d/%d avail for %s", prev.fillableQty, host.getTradeQuantity(), CurrencyUtils.format(prev.totalCopper))
                    : String.format("⚡ Instant Buy %d for %s", prev.fillableQty, CurrencyUtils.format(prev.totalCopper)));
            if (prev.hasOrders && prev.fillableQty > 0 && !canAfford) {
                label = "Insufficient Purse (" + CurrencyUtils.format(prev.totalCopper) + ")";
            }
            MarketTheme.drawBevelButton(graphics, font, l.x + 8, l.instantY, instBtnW, 16,
                    label, MarketTheme.BTN_PRIMARY, MarketTheme.BTN_PRIMARY_HOVER, MarketTheme.PANEL_BORDER_GOLD,
                    0xFFFFFFFF, hov, canAfford);
        } else {
            InstantPreview prev = computeInstantSellPreview(host, playerName, host.getTradeQuantity());
            boolean hasItems = bagCount >= 1;
            boolean undamaged = bagSample.isEmpty() || !bagSample.isDamaged();
            boolean canInstantSell = licensed && hasItems && undamaged && prev.hasOrders && prev.fillableQty > 0;
            boolean hov = canInstantSell && MarketTheme.isInside(mouseX, mouseY, l.x + 8, l.instantY, instBtnW, 16);

            String label;
            if (!licensed) label = "Instant Sell Locked (License Required)";
            else if (!hasItems) label = "Instant Sell Unavailable (None in Bag)";
            else if (!undamaged) label = "Damaged Gear: Use Custom Sell Listing Below";
            else if (!prev.hasOrders) label = "Instant Sell Unavailable (No Buyers)";
            else {
                int sellQty = Math.min(bagCount, prev.fillableQty);
                InstantPreview exactPrev = computeInstantSellPreview(host, playerName, sellQty);
                label = String.format("⚡ Instant Sell %d for Net %s", exactPrev.fillableQty, CurrencyUtils.format(exactPrev.totalCopper));
            }
            MarketTheme.drawBevelButton(graphics, font, l.x + 8, l.instantY, instBtnW, 16,
                    label, MarketTheme.BTN_PRIMARY, MarketTheme.BTN_PRIMARY_HOVER, MarketTheme.PANEL_BORDER_GOLD,
                    0xFFFFFFFF, hov, canInstantSell);
        }

        // Quantity Row
        graphics.drawString(font, Component.literal("Qty:"), l.x + 10, l.qtyY + 3, MarketTheme.TEXT_SECONDARY, false);
        MarketTheme.drawBevelButton(graphics, font, l.qtyMinusX, l.qtyY + 1, 13, 14, "-",
                MarketTheme.BTN_DEFAULT, MarketTheme.BTN_DEFAULT_HOVER, MarketTheme.SLOT_BORDER, 0xFFFFFF,
                MarketTheme.isInside(mouseX, mouseY, l.qtyMinusX, l.qtyY + 1, 13, 14), host.getTradeQuantity() > 1);

        EditBox qtyBox = host.getQtyBox();
        if (qtyBox != null) {
            qtyBox.setX(l.qtyBoxX);
            qtyBox.setY(l.qtyY + 1);
            qtyBox.setWidth(30);
            qtyBox.setHeight(14);
            qtyBox.render(graphics, mouseX, mouseY, partialTicks);
        }

        MarketTheme.drawBevelButton(graphics, font, l.qtyPlusX, l.qtyY + 1, 13, 14, "+",
                MarketTheme.BTN_DEFAULT, MarketTheme.BTN_DEFAULT_HOVER, MarketTheme.SLOT_BORDER, 0xFFFFFF,
                MarketTheme.isInside(mouseX, mouseY, l.qtyPlusX, l.qtyY + 1, 13, 14), true);

        MarketTheme.drawPill(graphics, font, l.p1X, l.qtyY + 1, 16, 14, "1", host.getTradeQuantity() == 1, MarketTheme.isInside(mouseX, mouseY, l.p1X, l.qtyY + 1, 16, 14));
        MarketTheme.drawPill(graphics, font, l.p16X, l.qtyY + 1, 20, 14, "16", host.getTradeQuantity() == 16, MarketTheme.isInside(mouseX, mouseY, l.p16X, l.qtyY + 1, 20, 14));
        MarketTheme.drawPill(graphics, font, l.p64X, l.qtyY + 1, 20, 14, "64", host.getTradeQuantity() == 64, MarketTheme.isInside(mouseX, mouseY, l.p64X, l.qtyY + 1, 20, 14));
        MarketTheme.drawBevelButton(graphics, font, l.pMaxX, l.qtyY + 1, 30, 14, "Max",
                MarketTheme.BTN_ACCENT, MarketTheme.BTN_ACCENT_HOVER, MarketTheme.PANEL_BORDER_GOLD, 0xFFFFFF,
                MarketTheme.isInside(mouseX, mouseY, l.pMaxX, l.qtyY + 1, 30, 14), true);

        // Price Presets Row
        graphics.drawString(font, Component.literal("Presets:"), l.x + 10, l.presetY + 2, MarketTheme.TEXT_MUTED, false);
        int pX1 = l.x + 54;
        int pX2 = pX1 + l.presetBtnW + 4;
        int pX3 = pX2 + l.presetBtnW + 4;

        MarketTheme.drawBevelButton(graphics, font, pX1, l.presetY, l.presetBtnW, 13, "Suggested",
                MarketTheme.SLOT_BG, MarketTheme.BTN_ACCENT_HOVER, MarketTheme.SLOT_BORDER, MarketTheme.TEXT_GOLD,
                MarketTheme.isInside(mouseX, mouseY, pX1, l.presetY, l.presetBtnW, 13), suggested > 0);
        boolean canMatch = host.isTradeIsBuy() ? highestBid > 0 : lowestAsk > 0;
        MarketTheme.drawBevelButton(graphics, font, pX2, l.presetY, l.presetBtnW, 13, host.isTradeIsBuy() ? "Match Bid" : "Match Ask",
                MarketTheme.SLOT_BG, MarketTheme.BTN_ACCENT_HOVER, MarketTheme.SLOT_BORDER, MarketTheme.TEXT_PRIMARY,
                MarketTheme.isInside(mouseX, mouseY, pX2, l.presetY, l.presetBtnW, 13), canMatch);
        boolean canBeat = host.isTradeIsBuy() ? highestBid > 0 : lowestAsk > 1;
        MarketTheme.drawBevelButton(graphics, font, pX3, l.presetY, l.presetBtnW, 13, host.isTradeIsBuy() ? "+1c Over" : "-1c Under",
                MarketTheme.SLOT_BG, MarketTheme.BTN_PRIMARY_HOVER, MarketTheme.SLOT_BORDER, MarketTheme.TEXT_SUCCESS,
                MarketTheme.isInside(mouseX, mouseY, pX3, l.presetY, l.presetBtnW, 13), canBeat);

        // Unit Price Row
        graphics.drawString(font, Component.literal("Price:"), l.x + 10, l.priceY + 3, MarketTheme.TEXT_SECONDARY, false);
        renderBox(host.getGoldBox(), graphics, l.goldX, l.priceY + 1, 30, mouseX, mouseY, partialTicks);
        graphics.drawString(font, Component.literal("§6g"), l.goldX + 33, l.priceY + 4, MarketTheme.TEXT_GOLD, false);
        renderBox(host.getSilverBox(), graphics, l.silverX, l.priceY + 1, 26, mouseX, mouseY, partialTicks);
        graphics.drawString(font, Component.literal("§fs"), l.silverX + 29, l.priceY + 4, MarketTheme.TEXT_SILVER, false);
        renderBox(host.getCopperBox(), graphics, l.copperX, l.priceY + 1, 26, mouseX, mouseY, partialTicks);
        graphics.drawString(font, Component.literal("§cc"), l.copperX + 29, l.priceY + 4, MarketTheme.TEXT_COPPER, false);

        // Fine & Coarse Price Buttons (-1s, -5c, +5c, +1s)
        boolean hM1s = MarketTheme.isInside(mouseX, mouseY, l.btnMinus1sX, l.priceY + 1, 27, 14);
        MarketTheme.drawBevelButton(graphics, font, l.btnMinus1sX, l.priceY + 1, 27, 14, "-1s",
                MarketTheme.SLOT_BG, MarketTheme.BTN_DANGER_HOVER, MarketTheme.SLOT_BORDER, MarketTheme.TEXT_ERROR, hM1s, host.getTradeUnitPrice() > 1);

        boolean isHoldingMinus = this.activeHold == HoldAction.MINUS_PRICE;
        long minusHeld = isHoldingMinus ? (System.currentTimeMillis() - this.holdStartTime) : 0L;
        String minusLabel = (isHoldingMinus && minusHeld >= 3000L) ? "§c-50/s" : "-5c";
        boolean hM5c = MarketTheme.isInside(mouseX, mouseY, l.btnMinus5cX, l.priceY + 1, 31, 14);
        MarketTheme.drawBevelButton(graphics, font, l.btnMinus5cX, l.priceY + 1, 31, 14, minusLabel,
                isHoldingMinus ? MarketTheme.BTN_DANGER : MarketTheme.SLOT_BG, MarketTheme.BTN_DANGER_HOVER, MarketTheme.PANEL_BORDER_GOLD,
                0xFFFFFF, hM5c, true);
        if (isHoldingMinus && minusHeld < 3000L) {
            int progW = (int) (29 * (minusHeld / 3000.0));
            graphics.fill(l.btnMinus5cX + 1, l.priceY + 13, l.btnMinus5cX + 1 + progW, l.priceY + 14, 0xFFFF5555);
        }
        if (hM5c) host.setHoveredTooltip(Component.literal("§c-5 Copper §7(Hold 3s: -50c/sec)"));

        boolean isHoldingPlus = this.activeHold == HoldAction.PLUS_PRICE;
        long plusHeld = isHoldingPlus ? (System.currentTimeMillis() - this.holdStartTime) : 0L;
        String plusLabel = (isHoldingPlus && plusHeld >= 3000L) ? "§a+50/s" : "+5c";
        boolean hP5c = MarketTheme.isInside(mouseX, mouseY, l.btnPlus5cX, l.priceY + 1, 31, 14);
        MarketTheme.drawBevelButton(graphics, font, l.btnPlus5cX, l.priceY + 1, 31, 14, plusLabel,
                isHoldingPlus ? MarketTheme.BTN_ACCENT : MarketTheme.SLOT_BG, MarketTheme.BTN_ACCENT_HOVER, MarketTheme.PANEL_BORDER_GOLD,
                0xFFFFFF, hP5c, true);
        if (isHoldingPlus && plusHeld < 3000L) {
            int progW = (int) (29 * (plusHeld / 3000.0));
            graphics.fill(l.btnPlus5cX + 1, l.priceY + 13, l.btnPlus5cX + 1 + progW, l.priceY + 14, 0xFF55FF55);
        }
        if (hP5c) host.setHoveredTooltip(Component.literal("§a+5 Copper §7(Hold 3s: +50c/sec)"));

        boolean hP1s = MarketTheme.isInside(mouseX, mouseY, l.btnPlus1sX, l.priceY + 1, 27, 14);
        MarketTheme.drawBevelButton(graphics, font, l.btnPlus1sX, l.priceY + 1, 27, 14, "+1s",
                MarketTheme.SLOT_BG, MarketTheme.BTN_PRIMARY_HOVER, MarketTheme.SLOT_BORDER, MarketTheme.TEXT_SUCCESS, hP1s, true);

        // Fee / Escrow Summary & Inline Validation
        int cardW = l.w - 16;
        MarketTheme.drawMedievalCard(graphics, l.x + 8, l.feeY, cardW, l.feeH, 0xFF17151C);
        String validationErr = validateCustomSubmit(host, mc, itemId, bagCount, licensed);

        if (!host.isTradeIsBuy()) {
            long gross = host.getTradeUnitPrice() * (long) host.getTradeQuantity();
            long listingFee = CurrencyUtils.calculateListingFee(host.getTradeUnitPrice(), host.getTradeQuantity());
            long exchangeFee = CurrencyUtils.calculateExchangeFee(host.getTradeUnitPrice(), host.getTradeQuantity());
            long realNet = PriceEngine.calculateRealProfit(host.getTradeUnitPrice(), host.getTradeQuantity(), false);

            graphics.drawString(font, Component.literal(MarketTheme.trimText(font,
                    "Gross: " + CurrencyUtils.format(gross) + "  §7|  5% List: §c-" + CurrencyUtils.format(listingFee) + "  §7|  10% Exch: §c-" + CurrencyUtils.format(exchangeFee),
                    cardW - 10)), l.x + 13, l.feeY + 4, MarketTheme.TEXT_PRIMARY, false);
            if (validationErr != null) {
                graphics.drawString(font, Component.literal(MarketTheme.trimText(font, "§c⚠ " + validationErr, cardW - 10)),
                        l.x + 13, l.feeY + 16, MarketTheme.TEXT_ERROR, false);
            } else {
                graphics.drawString(font, Component.literal("✦ Net Profit (after 15%): §a" + CurrencyUtils.format(realNet)),
                        l.x + 13, l.feeY + 16, MarketTheme.TEXT_SUCCESS, false);
            }
        } else {
            long totalEscrow = host.getTradeUnitPrice() * (long) host.getTradeQuantity();
            graphics.drawString(font, Component.literal("Total Escrow Cost: §e" + CurrencyUtils.format(totalEscrow) + "  §7(Purse: " + CurrencyUtils.format(host.getPlayerBalance()) + "§7)"),
                    l.x + 13, l.feeY + 4, MarketTheme.TEXT_GOLD, false);
            if (validationErr != null) {
                graphics.drawString(font, Component.literal(MarketTheme.trimText(font, "§c⚠ " + validationErr, cardW - 10)),
                        l.x + 13, l.feeY + 16, MarketTheme.TEXT_ERROR, false);
            } else {
                graphics.drawString(font, Component.literal("§7Matches cheaper asks automatically; difference refunded."),
                        l.x + 13, l.feeY + 16, MarketTheme.TEXT_MUTED, false);
            }
        }

        // Bottom Footer Buttons
        boolean backHov = MarketTheme.isInside(mouseX, mouseY, l.x + 8, l.footerY, l.backW, 18);
        MarketTheme.drawBevelButton(graphics, font, l.x + 8, l.footerY, l.backW, 18,
                "◀ Back", MarketTheme.BTN_DEFAULT, MarketTheme.BTN_DEFAULT_HOVER, MarketTheme.PANEL_BORDER,
                MarketTheme.TEXT_PRIMARY, backHov, true);

        boolean canSubmit = (validationErr == null);
        boolean submitHov = canSubmit && MarketTheme.isInside(mouseX, mouseY, l.submitX, l.footerY, l.submitW, 18);
        String submitText = host.isTradeIsBuy() ? "Place Buy Order" : "Place Sell Listing";
        MarketTheme.drawBevelButton(graphics, font, l.submitX, l.footerY, l.submitW, 18,
                submitText,
                host.isTradeIsBuy() ? MarketTheme.BTN_PRIMARY : MarketTheme.BTN_ACCENT,
                host.isTradeIsBuy() ? MarketTheme.BTN_PRIMARY_HOVER : MarketTheme.BTN_ACCENT_HOVER,
                MarketTheme.PANEL_BORDER_GOLD, 0xFFFFFFFF, submitHov, canSubmit);

        graphics.pose().popPose();
    }

    private void renderOrderBookSection(MarketplaceScreen host, GuiGraphics graphics, Font font, Minecraft mc, Layout l, int mouseX, int mouseY) {
        int halfW = (l.w - 20) / 2;
        int leftX = l.x + 8;
        int rightX = leftX + halfW + 4;

        // Asks (Sellers)
        MarketTheme.drawMedievalCard(graphics, leftX, l.bookY, halfW, l.bookH, MarketTheme.SLOT_BG);
        graphics.drawString(font, Component.literal("§6Top Sellers (Asks)"), leftX + 5, l.bookY + 3, MarketTheme.TEXT_GOLD, false);
        List<OrderEntry> asks = host.getCurrentAsks();
        if (asks.isEmpty()) {
            graphics.drawCenteredString(font, Component.literal("§8No active sellers"), leftX + halfW / 2, l.bookY + 18, MarketTheme.TEXT_MUTED);
        } else {
            for (int i = 0; i < Math.min(l.bookRows, asks.size()); i++) {
                OrderEntry ask = asks.get(i);
                int ry = l.bookY + 14 + (i * 13);
                boolean hov = MarketTheme.isInside(mouseX, mouseY, leftX + 2, ry, halfW - 4, 12);
                if (hov) graphics.fill(leftX + 2, ry, leftX + halfW - 2, ry + 12, MarketTheme.ROW_HOVER);

                String line = String.format("§a×%d §f%s", ask.quantity(), CurrencyUtils.format(ask.unitPrice()));
                graphics.drawString(font, Component.literal(MarketTheme.trimText(font, line, halfW - 36)), leftX + 4, ry + 2, MarketTheme.TEXT_PRIMARY, false);

                boolean buyChipHov = MarketTheme.isInside(mouseX, mouseY, leftX + halfW - 28, ry + 1, 24, 10);
                MarketTheme.drawBevelButton(graphics, font, leftX + halfW - 28, ry + 1, 24, 10, "Buy",
                        MarketTheme.BTN_PRIMARY, MarketTheme.BTN_PRIMARY_HOVER, MarketTheme.PANEL_BORDER_GOLD, 0xFFFFFFFF, buyChipHov, true);

                if (hov && !buyChipHov && mc.level != null) {
                    ItemStack st = ItemSerializer.deserialize(ask.itemNbt(), ask.itemId(), 1, mc.level.registryAccess());
                    if (!st.isEmpty()) host.setHoveredTooltip(st);
                } else if (buyChipHov) {
                    host.setHoveredTooltip(Component.literal("§aInstant buy up to " + host.getTradeQuantity() + " from §e" + ask.ownerName()));
                }
            }
        }

        // Bids (Buyers)
        MarketTheme.drawMedievalCard(graphics, rightX, l.bookY, halfW, l.bookH, MarketTheme.SLOT_BG);
        graphics.drawString(font, Component.literal("§aTop Buyers (Bids)"), rightX + 5, l.bookY + 3, MarketTheme.TEXT_SUCCESS, false);
        List<OrderEntry> bids = host.getCurrentBids();
        if (bids.isEmpty()) {
            graphics.drawCenteredString(font, Component.literal("§8No active buyers"), rightX + halfW / 2, l.bookY + 18, MarketTheme.TEXT_MUTED);
        } else {
            for (int i = 0; i < Math.min(l.bookRows, bids.size()); i++) {
                OrderEntry bid = bids.get(i);
                int ry = l.bookY + 14 + (i * 13);
                boolean hov = MarketTheme.isInside(mouseX, mouseY, rightX + 2, ry, halfW - 4, 12);
                if (hov) graphics.fill(rightX + 2, ry, rightX + halfW - 2, ry + 12, MarketTheme.ROW_HOVER);

                String line = String.format("§e×%d §f%s", bid.quantity(), CurrencyUtils.format(bid.unitPrice()));
                graphics.drawString(font, Component.literal(MarketTheme.trimText(font, line, halfW - 46)), rightX + 4, ry + 2, MarketTheme.TEXT_PRIMARY, false);
                String owner = MarketTheme.trimText(font, bid.ownerName(), 36);
                graphics.drawString(font, Component.literal("§8" + owner), rightX + halfW - font.width(owner) - 4, ry + 2, MarketTheme.TEXT_MUTED, false);

                if (hov) {
                    host.setHoveredTooltip(Component.literal("§eClick to match bid price: " + CurrencyUtils.format(bid.unitPrice())));
                }
            }
        }
    }

    private void renderBox(EditBox box, GuiGraphics graphics, int x, int y, int w, int mouseX, int mouseY, float partialTicks) {
        if (box == null) return;
        box.setX(x);
        box.setY(y);
        box.setWidth(w);
        box.setHeight(14);
        box.render(graphics, mouseX, mouseY, partialTicks);
    }

    private String validateCustomSubmit(MarketplaceScreen host, Minecraft mc, String itemId, int bagCount, boolean licensed) {
        if (CategoryDef.isEmeraldCurrency(itemId)) {
            return "Emeralds cannot be traded on the open market.";
        }
        if (host.isTradeIsBuy()) {
            if (CategoryDef.isSpecialItem(itemId) && host.getCurrentAsks().isEmpty() && host.getCurrentBids().isEmpty()
                    && host.getSelectedCatalogEntry() != null && host.getSelectedCatalogEntry().supply() == 0 && host.getSelectedCatalogEntry().demand() == 0) {
                // Note: special items might still be discovered if previously traded; server validates authoritatively
            }
            long totalCost = host.getTradeUnitPrice() * (long) host.getTradeQuantity();
            if (host.getPlayerBalance() < totalCost) {
                return "Need " + CurrencyUtils.format(totalCost) + "§c in purse.";
            }
        } else {
            if (!licensed) {
                return "Merchant's License required to sell.";
            }
            if (bagCount < host.getTradeQuantity()) {
                return bagCount == 0 ? "You don't carry this item in your bag." : ("Only " + bagCount + " matching item(s) in bag.");
            }
        }
        return null;
    }

    public boolean mouseClicked(MarketplaceScreen host, Font font, double mouseX, double mouseY, int button) {
        Minecraft mc = Minecraft.getInstance();
        Layout l = computeLayout(host.width, host.height);
        String itemId = getSelectedItemId(host);
        String playerName = mc.player != null ? mc.player.getScoreboardName() : "";

        // Star toggle
        if (MarketTheme.isInside(mouseX, mouseY, l.starX, l.starY, 13, 13)) {
            if (!itemId.isEmpty()) {
                PacketDistributor.sendToServer(new ToggleFavoriteC2S(itemId));
                FavoritesClientState.toggleFavorite(itemId);
                playClick();
            }
            return true;
        }

        // Close or Back
        if (MarketTheme.isInside(mouseX, mouseY, l.closeX, l.closeY, 13, 13)
                || MarketTheme.isInside(mouseX, mouseY, l.x + 8, l.footerY, l.backW, 18)) {
            host.closeTradeDialog();
            return true;
        }

        // Order book clicks
        if (l.showBook && button == 0) {
            int halfW = (l.w - 20) / 2;
            int leftX = l.x + 8;
            int rightX = leftX + halfW + 4;

            List<OrderEntry> asks = host.getCurrentAsks();
            for (int i = 0; i < Math.min(l.bookRows, asks.size()); i++) {
                OrderEntry ask = asks.get(i);
                int ry = l.bookY + 14 + (i * 13);
                if (MarketTheme.isInside(mouseX, mouseY, leftX + halfW - 28, ry + 1, 24, 10)) {
                    playClick();
                    PacketDistributor.sendToServer(new InstantBuyC2S(itemId, ask.id(), host.getTradeQuantity()));
                    return true;
                }
                if (MarketTheme.isInside(mouseX, mouseY, leftX + 2, ry, halfW - 4, 12)) {
                    playClick();
                    host.setBoxesFromPrice(ask.unitPrice());
                    return true;
                }
            }

            List<OrderEntry> bids = host.getCurrentBids();
            for (int i = 0; i < Math.min(l.bookRows, bids.size()); i++) {
                OrderEntry bid = bids.get(i);
                int ry = l.bookY + 14 + (i * 13);
                if (MarketTheme.isInside(mouseX, mouseY, rightX + 2, ry, halfW - 4, 12)) {
                    playClick();
                    host.setBoxesFromPrice(bid.unitPrice());
                    return true;
                }
            }
        }

        // Buy / Sell mode tabs
        if (MarketTheme.isInside(mouseX, mouseY, l.x + 8, l.modeY, l.modeBtnW, 16)) {
            host.setTradeIsBuy(true);
            playClick();
            return true;
        }
        if (MarketTheme.isInside(mouseX, mouseY, l.x + 14 + l.modeBtnW, l.modeY, l.modeBtnW, 16)) {
            host.setTradeIsBuy(false);
            playClick();
            return true;
        }

        // Instant Action Button
        int instBtnW = l.w - 16;
        int bagCount = countInBag(mc, itemId, host.getSelectedStack());
        boolean licensed = LicenseHelper.hasLicense(mc.player);
        ItemStack bagSample = findBagSample(mc, host, itemId);
        if (MarketTheme.isInside(mouseX, mouseY, l.x + 8, l.instantY, instBtnW, 16)) {
            if (host.isTradeIsBuy()) {
                InstantPreview prev = computeInstantBuyPreview(host, playerName, host.getTradeQuantity());
                if (prev.hasOrders && prev.fillableQty > 0 && host.getPlayerBalance() >= prev.totalCopper) {
                    playClick();
                    PacketDistributor.sendToServer(new InstantBuyC2S(itemId, 0L, host.getTradeQuantity()));
                    host.closeTradeDialog();
                } else {
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1.0F));
                }
            } else {
                InstantPreview prev = computeInstantSellPreview(host, playerName, host.getTradeQuantity());
                boolean undamaged = bagSample.isEmpty() || !bagSample.isDamaged();
                if (licensed && bagCount > 0 && undamaged && prev.hasOrders && prev.fillableQty > 0) {
                    int slot = host.resolveInventorySlot(itemId);
                    if (slot >= 0) {
                        playClick();
                        int qty = Math.min(host.getTradeQuantity(), bagCount);
                        PacketDistributor.sendToServer(new InstantSellC2S(0L, qty, slot));
                        host.closeTradeDialog();
                    }
                } else {
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1.0F));
                }
            }
            return true;
        }

        // Quantity - / + & presets
        if (MarketTheme.isInside(mouseX, mouseY, l.qtyMinusX, l.qtyY + 1, 13, 14)) {
            host.setTradeQuantity(Math.max(1, host.getTradeQuantity() - 1));
            playClick();
            return true;
        }
        if (MarketTheme.isInside(mouseX, mouseY, l.qtyPlusX, l.qtyY + 1, 13, 14)) {
            host.setTradeQuantity(host.getTradeQuantity() + 1);
            playClick();
            return true;
        }
        if (MarketTheme.isInside(mouseX, mouseY, l.p1X, l.qtyY + 1, 16, 14)) { host.setTradeQuantity(1); playClick(); return true; }
        if (MarketTheme.isInside(mouseX, mouseY, l.p16X, l.qtyY + 1, 20, 14)) { host.setTradeQuantity(16); playClick(); return true; }
        if (MarketTheme.isInside(mouseX, mouseY, l.p64X, l.qtyY + 1, 20, 14)) { host.setTradeQuantity(64); playClick(); return true; }
        if (MarketTheme.isInside(mouseX, mouseY, l.pMaxX, l.qtyY + 1, 30, 14)) {
            if (!host.isTradeIsBuy()) {
                host.setTradeQuantity(Math.max(1, bagCount));
            } else {
                long price = Math.max(1L, host.getTradeUnitPrice());
                int maxAffordable = (int) Math.max(1L, Math.min(64L, host.getPlayerBalance() / price));
                host.setTradeQuantity(maxAffordable);
            }
            playClick();
            return true;
        }

        // Price presets
        long lowestAsk = !host.getCurrentAsks().isEmpty() ? host.getCurrentAsks().get(0).unitPrice()
                : (host.getSelectedCatalogEntry() != null ? host.getSelectedCatalogEntry().lowestSell() : 0L);
        long highestBid = !host.getCurrentBids().isEmpty() ? host.getCurrentBids().get(0).unitPrice()
                : (host.getSelectedCatalogEntry() != null ? host.getSelectedCatalogEntry().highestBuy() : 0L);
        Item itemObj = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(itemId));
        long suggested = PriceEngine.computeSuggestedPrice(lowestAsk, highestBid, itemObj);

        int pX1 = l.x + 54;
        int pX2 = pX1 + l.presetBtnW + 4;
        int pX3 = pX2 + l.presetBtnW + 4;
        if (MarketTheme.isInside(mouseX, mouseY, pX1, l.presetY, l.presetBtnW, 13)) {
            if (suggested > 0) { host.setBoxesFromPrice(suggested); playClick(); }
            return true;
        }
        if (MarketTheme.isInside(mouseX, mouseY, pX2, l.presetY, l.presetBtnW, 13)) {
            long match = host.isTradeIsBuy() ? highestBid : lowestAsk;
            if (match > 0) { host.setBoxesFromPrice(match); playClick(); }
            return true;
        }
        if (MarketTheme.isInside(mouseX, mouseY, pX3, l.presetY, l.presetBtnW, 13)) {
            if (host.isTradeIsBuy() && highestBid > 0) { host.setBoxesFromPrice(highestBid + 1); playClick(); }
            else if (!host.isTradeIsBuy() && lowestAsk > 1) { host.setBoxesFromPrice(lowestAsk - 1); playClick(); }
            return true;
        }

        // Price step buttons (-1s, -5c, +5c, +1s)
        if (button == 0 && MarketTheme.isInside(mouseX, mouseY, l.btnMinus1sX, l.priceY + 1, 27, 14)) {
            host.adjustPriceByCopper(-100L);
            playClick();
            host.setDialogFocus(null);
            return true;
        }
        if (button == 0 && MarketTheme.isInside(mouseX, mouseY, l.btnMinus5cX, l.priceY + 1, 31, 14)) {
            host.adjustPriceByCopper(-5L);
            this.activeHold = HoldAction.MINUS_PRICE;
            this.holdStartTime = System.currentTimeMillis();
            this.lastHoldStepTime = this.holdStartTime;
            playClick();
            host.setDialogFocus(null);
            return true;
        }
        if (button == 0 && MarketTheme.isInside(mouseX, mouseY, l.btnPlus5cX, l.priceY + 1, 31, 14)) {
            host.adjustPriceByCopper(5L);
            this.activeHold = HoldAction.PLUS_PRICE;
            this.holdStartTime = System.currentTimeMillis();
            this.lastHoldStepTime = this.holdStartTime;
            playClick();
            host.setDialogFocus(null);
            return true;
        }
        if (button == 0 && MarketTheme.isInside(mouseX, mouseY, l.btnPlus1sX, l.priceY + 1, 27, 14)) {
            host.adjustPriceByCopper(100L);
            playClick();
            host.setDialogFocus(null);
            return true;
        }

        // Edit Boxes
        if (host.getQtyBox() != null && host.getQtyBox().mouseClicked(mouseX, mouseY, button)) {
            host.setDialogFocus(host.getQtyBox());
            return true;
        }
        if (host.getGoldBox() != null && host.getGoldBox().mouseClicked(mouseX, mouseY, button)) {
            host.setDialogFocus(host.getGoldBox());
            return true;
        }
        if (host.getSilverBox() != null && host.getSilverBox().mouseClicked(mouseX, mouseY, button)) {
            host.setDialogFocus(host.getSilverBox());
            return true;
        }
        if (host.getCopperBox() != null && host.getCopperBox().mouseClicked(mouseX, mouseY, button)) {
            host.setDialogFocus(host.getCopperBox());
            return true;
        }

        // Submit Custom Order
        if (MarketTheme.isInside(mouseX, mouseY, l.submitX, l.footerY, l.submitW, 18)) {
            String validationErr = validateCustomSubmit(host, mc, itemId, bagCount, licensed);
            if (validationErr != null) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1.0F));
                host.showNotification(false, validationErr);
                return true;
            }
            submitCustomOrder(host, mc, itemId);
            return true;
        }

        // Outside modal closes it
        if (!MarketTheme.isInside(mouseX, mouseY, l.x, l.y, l.w, l.h)) {
            host.closeTradeDialog();
            return true;
        }

        host.setDialogFocus(null);
        return true;
    }

    public boolean submitCustomOrder(MarketplaceScreen host, Minecraft mc, String itemId) {
        host.updatePriceFromBoxes();
        int bagCount = countInBag(mc, itemId, host.getSelectedStack());
        boolean licensed = LicenseHelper.hasLicense(mc.player);
        String validationErr = validateCustomSubmit(host, mc, itemId, bagCount, licensed);
        if (validationErr != null) {
            host.showNotification(false, validationErr);
            return false;
        }

        if (host.isTradeIsBuy()) {
            String itemNbt = host.getSelectedCatalogEntry() != null
                    ? host.getSelectedCatalogEntry().sampleNbt()
                    : (mc.level != null ? ItemSerializer.serialize(host.getSelectedStack(), mc.level.registryAccess()) : "");
            PacketDistributor.sendToServer(new CreateBuyOrderC2S(itemId, itemNbt, host.getTradeQuantity(), host.getTradeUnitPrice()));
            playClick();
            host.closeTradeDialog();
            return true;
        } else {
            int slot = host.resolveInventorySlot(itemId);
            if (slot >= 0) {
                PacketDistributor.sendToServer(new CreateListingC2S(slot, host.getTradeQuantity(), host.getTradeUnitPrice()));
                playClick();
                host.closeTradeDialog();
                return true;
            }
            host.showNotification(false, "Item not found in your inventory!");
            return false;
        }
    }

    private static void playClick() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }
}
