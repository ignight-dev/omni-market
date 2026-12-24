package com.omni.marketplace.client.gui.view;

import com.omni.marketplace.client.gui.MarketTheme;
import com.omni.marketplace.client.screen.MarketplaceScreen;
import com.omni.marketplace.network.MarketPackets.CancelOrderC2S;
import com.omni.marketplace.network.MarketPackets.ClaimVaultC2S;
import com.omni.marketplace.network.MarketPackets.OrderEntry;
import com.omni.marketplace.network.MarketPackets.RequestTransactionsC2S;
import com.omni.marketplace.network.MarketPackets.TradeHistoryEntry;
import com.omni.marketplace.network.MarketPackets.VaultEntry;
import com.omni.marketplace.util.CurrencyUtils;
import com.omni.marketplace.util.ItemSerializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class LedgersTabView {

    public enum SubTab {
        ORDERS("Active Orders"),
        VAULT("Collection Vault"),
        HISTORY("Trade History");

        public final String label;
        SubTab(String label) { this.label = label; }
    }

    private SubTab activeSubTab = SubTab.ORDERS;
    private int vaultScroll = 0;
    private int historyScroll = 0;

    public void render(MarketplaceScreen host, GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        // Sub-navigation Pills + Refresh button
        int pillX = host.contentX + 4;
        int pillY = host.contentY + 3;
        int refBtnW = 66;
        int refBtnX = host.contentX + host.contentW - refBtnW - 4;

        for (SubTab st : SubTab.values()) {
            String label = switch (st) {
                case ORDERS -> st.label + " (" + (host.getPlayerListings().size() + host.getPlayerBuyOrders().size()) + ")";
                case VAULT -> st.label + " (" + host.getVaultItemCount() + ")";
                case HISTORY -> st.label + " (" + host.getTradeHistory().size() + ")";
            };
            int w = Math.min(130, font.width(label) + 12);
            if (pillX + w < refBtnX - 4) {
                boolean hov = MarketTheme.isInside(mouseX, mouseY, pillX, pillY, w, 15);
                MarketTheme.drawPill(graphics, font, pillX, pillY, w, 15, label, st == this.activeSubTab, hov);
                pillX += w + 4;
            }
        }

        boolean refHov = MarketTheme.isInside(mouseX, mouseY, refBtnX, pillY, refBtnW, 15);
        MarketTheme.drawBevelButton(graphics, font, refBtnX, pillY, refBtnW, 15,
                "⟳ Refresh", MarketTheme.BTN_DEFAULT, MarketTheme.BTN_DEFAULT_HOVER, MarketTheme.PANEL_BORDER_GOLD,
                MarketTheme.TEXT_GOLD, refHov, true);

        switch (this.activeSubTab) {
            case ORDERS -> renderOrdersSubTab(host, graphics, font, mouseX, mouseY);
            case VAULT -> renderVaultSubTab(host, graphics, font, mouseX, mouseY);
            case HISTORY -> renderHistorySubTab(host, graphics, font, mouseX, mouseY);
        }
    }

    private void renderOrdersSubTab(MarketplaceScreen host, GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        int halfW = (host.contentW - 12) / 2;
        int cardY = host.contentY + 34;
        int cardH = Math.max(48, host.contentH - 36);
        int maxRows = Math.max(1, (cardH - 8) / 24);
        Minecraft mc = Minecraft.getInstance();

        // Column 1: Active Sell Contracts
        List<OrderEntry> listings = host.getPlayerListings();
        long totalListedValue = listings.stream().mapToLong(e -> e.unitPrice() * (long) e.quantity()).sum();
        String col1Title = String.format("❖ SELL CONTRACTS (%d)", listings.size());
        graphics.drawString(font, Component.literal(MarketTheme.trimText(font, col1Title, halfW - 6)),
                host.contentX + 4, host.contentY + 23, MarketTheme.TEXT_GOLD, false);
        MarketTheme.drawMedievalCard(graphics, host.contentX, cardY, halfW, cardH, MarketTheme.SLOT_BG);

        int maxListScroll = Math.max(0, listings.size() - maxRows);
        host.setTransactionsListingScroll(Math.min(host.getTransactionsListingScroll(), maxListScroll));

        if (listings.isEmpty()) {
            graphics.drawCenteredString(font, Component.literal("§7No active sell listings."), host.contentX + halfW / 2, cardY + cardH / 2 - 4, MarketTheme.TEXT_MUTED);
        } else {
            int rowY = cardY + 4;
            for (int i = 0; i < maxRows; i++) {
                int idx = host.getTransactionsListingScroll() + i;
                if (idx >= listings.size()) break;
                OrderEntry entry = listings.get(idx);
                int y = rowY + (i * 24);
                renderOrderRow(host, graphics, font, mc, entry, host.contentX, y, halfW, mouseX, mouseY, false);
            }
            MarketTheme.drawScrollbar(graphics, host.contentX + halfW - 4, cardY + 4, cardH - 8, maxRows, listings.size(), host.getTransactionsListingScroll());
        }

        // Column 2: Active Buy Orders
        int col2X = host.contentX + halfW + 8;
        List<OrderEntry> orders = host.getPlayerBuyOrders();
        long totalEscrow = orders.stream().mapToLong(e -> e.unitPrice() * (long) e.quantity()).sum();
        String col2Title = String.format("❖ BUY ORDERS (%d) §7Escrow: %s", orders.size(), CurrencyUtils.format(totalEscrow));
        graphics.drawString(font, Component.literal(MarketTheme.trimText(font, col2Title, halfW - 6)),
                col2X + 4, host.contentY + 23, MarketTheme.TEXT_GOLD, false);
        MarketTheme.drawMedievalCard(graphics, col2X, cardY, halfW, cardH, MarketTheme.SLOT_BG);

        int maxOrderScroll = Math.max(0, orders.size() - maxRows);
        host.setTransactionsOrderScroll(Math.min(host.getTransactionsOrderScroll(), maxOrderScroll));

        if (orders.isEmpty()) {
            graphics.drawCenteredString(font, Component.literal("§7No active buy orders."), col2X + halfW / 2, cardY + cardH / 2 - 4, MarketTheme.TEXT_MUTED);
        } else {
            int rowY = cardY + 4;
            for (int i = 0; i < maxRows; i++) {
                int idx = host.getTransactionsOrderScroll() + i;
                if (idx >= orders.size()) break;
                OrderEntry entry = orders.get(idx);
                int y = rowY + (i * 24);
                renderOrderRow(host, graphics, font, mc, entry, col2X, y, halfW, mouseX, mouseY, true);
            }
            MarketTheme.drawScrollbar(graphics, col2X + halfW - 4, cardY + 4, cardH - 8, maxRows, orders.size(), host.getTransactionsOrderScroll());
        }

        // Show total value tooltip on Sell Contracts header if non-zero
        if (totalListedValue > 0 && MarketTheme.isInside(mouseX, mouseY, host.contentX, host.contentY + 20, halfW, 12)) {
            host.setHoveredTooltip(Component.literal("§6Total Listed Value: " + CurrencyUtils.format(totalListedValue)));
        }
    }

    private void renderOrderRow(MarketplaceScreen host, GuiGraphics graphics, Font font, Minecraft mc,
                                OrderEntry entry, int cardX, int y, int cardW, int mouseX, int mouseY, boolean isBuy) {
        ItemStack stack = mc.level != null
                ? ItemSerializer.deserialize(entry.itemNbt(), entry.itemId(), Math.min(64, entry.quantity()), mc.level.registryAccess())
                : ItemStack.EMPTY;

        boolean rowHov = MarketTheme.isInside(mouseX, mouseY, cardX + 2, y, cardW - 8, 21);
        if (rowHov) {
            graphics.fill(cardX + 2, y, cardX + cardW - 6, y + 21, MarketTheme.ROW_HOVER);
        }

        if (!stack.isEmpty()) {
            graphics.renderItem(stack, cardX + 4, y + 2);
            if (MarketTheme.isInside(mouseX, mouseY, cardX + 4, y + 2, 16, 16)) {
                host.setHoveredTooltip(stack);
            }
        }

        int btnW = 42;
        int btnX = cardX + cardW - btnW - 7;
        String priceStr = CurrencyUtils.format(entry.unitPrice());
        int priceW = font.width(priceStr);
        int priceX = btnX - 5 - priceW;

        int maxNameW = Math.max(20, priceX - (cardX + 24) - 4);
        String name = stack.isEmpty() ? entry.itemId() : stack.getHoverName().getString();
        graphics.drawString(font, Component.literal(MarketTheme.trimText(font, name + " ×" + entry.quantity(), maxNameW)),
                cardX + 24, y + 6, MarketTheme.TEXT_PRIMARY, false);
        graphics.drawString(font, Component.literal(priceStr), priceX, y + 6, MarketTheme.TEXT_GOLD, false);

        boolean cancelHov = MarketTheme.isInside(mouseX, mouseY, btnX, y + 2, btnW, 17);
        MarketTheme.drawBevelButton(graphics, font, btnX, y + 2, btnW, 17,
                "Cancel", MarketTheme.BTN_DANGER, MarketTheme.BTN_DANGER_HOVER, MarketTheme.PANEL_BORDER_GOLD,
                0xFFFFFFFF, cancelHov, true);

        if (rowHov && !cancelHov && !MarketTheme.isInside(mouseX, mouseY, cardX + 4, y + 2, 16, 16)) {
            long total = entry.unitPrice() * (long) entry.quantity();
            host.setHoveredTooltip(Component.literal(String.format(
                    "%s\n§7Qty: §e%d  §7Unit: %s\n§7Total: %s\n§8Posted: %s",
                    isBuy ? "§aBuy Order" : "§6Sell Listing",
                    entry.quantity(), priceStr, CurrencyUtils.format(total), entry.createdAt()
            )));
        }
    }

    private void renderVaultSubTab(MarketplaceScreen host, GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        int cardX = host.contentX + 4;
        int cardW = host.contentW - 8;
        int bannerY = host.contentY + 23;
        int bannerH = 26;

        MarketTheme.drawMedievalCard(graphics, cardX, bannerY, cardW, bannerH, MarketTheme.PANEL_HEADER_BG);
        String summary = String.format("§7Coins Waiting: %s   §7|   §7Items Waiting: §e%d",
                CurrencyUtils.format(host.getVaultCoins()), host.getVaultItemCount());
        graphics.drawString(font, Component.literal(MarketTheme.trimText(font, summary, cardW - 120)), cardX + 8, bannerY + 9, MarketTheme.TEXT_PRIMARY, false);

        boolean canClaim = host.getVaultItemCount() > 0 || host.getVaultCoins() > 0;
        int claimW = 96;
        int claimX = cardX + cardW - claimW - 6;
        boolean claimHov = canClaim && MarketTheme.isInside(mouseX, mouseY, claimX, bannerY + 4, claimW, 18);
        MarketTheme.drawBevelButton(graphics, font, claimX, bannerY + 4, claimW, 18,
                "Claim All", MarketTheme.BTN_PRIMARY, MarketTheme.BTN_PRIMARY_HOVER, MarketTheme.PANEL_BORDER_GOLD,
                0xFFFFFFFF, claimHov, canClaim);

        int listY = bannerY + bannerH + 4;
        int listH = Math.max(48, host.contentY + host.contentH - listY - 2);
        MarketTheme.drawMedievalCard(graphics, cardX, listY, cardW, listH, MarketTheme.SLOT_BG);

        List<VaultEntry> items = host.getVaultItems();
        int maxRows = Math.max(1, (listH - 8) / 22);
        this.vaultScroll = Math.min(this.vaultScroll, Math.max(0, items.size() - maxRows));

        if (items.isEmpty()) {
            graphics.drawCenteredString(font, Component.literal("§7Your Collection Vault has no pending item deliveries."),
                    cardX + cardW / 2, listY + listH / 2 - 4, MarketTheme.TEXT_MUTED);
        } else {
            Minecraft mc = Minecraft.getInstance();
            int rowY = listY + 4;
            for (int i = 0; i < maxRows; i++) {
                int idx = this.vaultScroll + i;
                if (idx >= items.size()) break;
                VaultEntry v = items.get(idx);
                int y = rowY + (i * 22);

                if (i % 2 == 1) {
                    graphics.fill(cardX + 2, y, cardX + cardW - 6, y + 21, MarketTheme.ROW_EVEN);
                }
                ItemStack stack = mc.level != null
                        ? ItemSerializer.deserialize(v.itemNbt(), v.itemId(), Math.min(64, v.quantity()), mc.level.registryAccess())
                        : ItemStack.EMPTY;
                if (!stack.isEmpty()) {
                    graphics.renderItem(stack, cardX + 6, y + 2);
                    if (MarketTheme.isInside(mouseX, mouseY, cardX + 6, y + 2, 16, 16)) {
                        host.setHoveredTooltip(stack);
                    }
                }
                String name = stack.isEmpty() ? v.itemId() : stack.getHoverName().getString();
                String qtyStr = "§e×" + v.quantity();
                String sourceStr = "§8[" + v.source() + "]";
                int sourceW = font.width(sourceStr);
                graphics.drawString(font, Component.literal(MarketTheme.trimText(font, name + " " + qtyStr, cardW - sourceW - 44)),
                        cardX + 28, y + 6, MarketTheme.TEXT_PRIMARY, false);
                graphics.drawString(font, Component.literal(sourceStr), cardX + cardW - sourceW - 10, y + 6, MarketTheme.TEXT_MUTED, false);
            }
            MarketTheme.drawScrollbar(graphics, cardX + cardW - 4, listY + 4, listH - 8, maxRows, items.size(), this.vaultScroll);
        }
    }

    private void renderHistorySubTab(MarketplaceScreen host, GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        int cardX = host.contentX + 4;
        int cardW = host.contentW - 8;
        int tableY = host.contentY + 23;
        int tableH = Math.max(60, host.contentY + host.contentH - tableY - 2);

        MarketTheme.drawMedievalCard(graphics, cardX, tableY, cardW, tableH, MarketTheme.SLOT_BG);
        graphics.fill(cardX + 1, tableY + 1, cardX + cardW - 1, tableY + 16, MarketTheme.PANEL_HEADER_BG);
        graphics.fill(cardX + 1, tableY + 16, cardX + cardW - 1, tableY + 17, MarketTheme.PANEL_BORDER_GOLD);

        int colTypeX = cardX + 8;
        int colItemX = cardX + 46;
        int colQtyX = cardX + cardW - 210;
        int colPriceX = cardX + cardW - 165;
        int colPartyX = cardX + cardW - 85;

        graphics.drawString(font, Component.literal("Side"), colTypeX, tableY + 4, MarketTheme.TEXT_GOLD, false);
        graphics.drawString(font, Component.literal("Item"), colItemX, tableY + 4, MarketTheme.TEXT_GOLD, false);
        if (cardW >= 420) {
            graphics.drawString(font, Component.literal("Qty"), colQtyX, tableY + 4, MarketTheme.TEXT_GOLD, false);
        }
        graphics.drawString(font, Component.literal("Unit / Total"), colPriceX, tableY + 4, MarketTheme.TEXT_GOLD, false);
        if (cardW >= 420) {
            graphics.drawString(font, Component.literal("Partner"), colPartyX, tableY + 4, MarketTheme.TEXT_GOLD, false);
        }

        List<TradeHistoryEntry> history = host.getTradeHistory();
        int maxRows = Math.max(1, (tableH - 22) / 22);
        this.historyScroll = Math.min(this.historyScroll, Math.max(0, history.size() - maxRows));

        if (history.isEmpty()) {
            graphics.drawCenteredString(font, Component.literal("§7No completed trades recorded yet."),
                    cardX + cardW / 2, tableY + tableH / 2, MarketTheme.TEXT_MUTED);
        } else {
            Minecraft mc = Minecraft.getInstance();
            int rowY = tableY + 18;
            for (int i = 0; i < maxRows; i++) {
                int idx = this.historyScroll + i;
                if (idx >= history.size()) break;
                TradeHistoryEntry h = history.get(idx);
                int y = rowY + (i * 22);

                if (i % 2 == 1) {
                    graphics.fill(cardX + 2, y, cardX + cardW - 6, y + 21, MarketTheme.ROW_EVEN);
                }

                graphics.drawString(font, Component.literal(h.isBuy() ? "§aBUY" : "§6SELL"), colTypeX, y + 6, MarketTheme.TEXT_PRIMARY, false);

                ItemStack stack = mc.level != null
                        ? ItemSerializer.deserialize("", h.itemId(), 1, mc.level.registryAccess())
                        : ItemStack.EMPTY;
                if (!stack.isEmpty()) {
                    graphics.renderItem(stack, colItemX, y + 2);
                    if (MarketTheme.isInside(mouseX, mouseY, colItemX, y + 2, 16, 16)) {
                        host.setHoveredTooltip(stack);
                    }
                }

                String name = stack.isEmpty() ? h.itemId() : stack.getHoverName().getString();
                int nameLimit = Math.max(30, (cardW >= 420 ? colQtyX : colPriceX) - (colItemX + 22) - 4);
                graphics.drawString(font, Component.literal(MarketTheme.trimText(font, name, nameLimit)), colItemX + 20, y + 6, MarketTheme.TEXT_PRIMARY, false);

                if (cardW >= 420) {
                    graphics.drawString(font, Component.literal("×" + h.quantity()), colQtyX, y + 6, MarketTheme.TEXT_SECONDARY, false);
                }
                long total = h.unitPrice() * (long) h.quantity();
                String priceStr = CurrencyUtils.format(total);
                graphics.drawString(font, Component.literal(MarketTheme.trimText(font, priceStr, 74)), colPriceX, y + 6, MarketTheme.TEXT_GOLD, false);

                if (cardW >= 420) {
                    graphics.drawString(font, Component.literal(MarketTheme.trimText(font, h.counterpartyName(), 74)), colPartyX, y + 6, MarketTheme.TEXT_SECONDARY, false);
                }

                if (MarketTheme.isInside(mouseX, mouseY, cardX + 2, y, cardW - 6, 21) && !MarketTheme.isInside(mouseX, mouseY, colItemX, y + 2, 16, 16)) {
                    host.setHoveredTooltip(Component.literal(String.format(
                            "%s §f%dx %s\n§7Unit: %s §7| Total: %s\n§7Fee: §c%s\n§7With: §e%s\n§8%s",
                            h.isBuy() ? "§aBought" : "§6Sold",
                            h.quantity(), name,
                            CurrencyUtils.format(h.unitPrice()),
                            CurrencyUtils.format(total),
                            CurrencyUtils.format(h.feeCopper()),
                            h.counterpartyName(),
                            h.timestamp()
                    )));
                }
            }
            MarketTheme.drawScrollbar(graphics, cardX + cardW - 4, tableY + 18, tableH - 20, maxRows, history.size(), this.historyScroll);
        }
    }

    public boolean mouseScrolled(MarketplaceScreen host, double mouseX, double mouseY, double scrollY) {
        if (this.activeSubTab == SubTab.ORDERS) {
            int halfW = (host.contentW - 12) / 2;
            int cardH = Math.max(48, host.contentH - 36);
            int maxRows = Math.max(1, (cardH - 8) / 24);
            if (mouseX >= host.contentX && mouseX <= host.contentX + halfW) {
                int maxOffset = Math.max(0, host.getPlayerListings().size() - maxRows);
                int curr = host.getTransactionsListingScroll();
                host.setTransactionsListingScroll(scrollY > 0 ? Math.max(0, curr - 1) : Math.min(maxOffset, curr + 1));
                return true;
            } else if (mouseX > host.contentX + halfW && mouseX <= host.contentX + (halfW * 2) + 8) {
                int maxOffset = Math.max(0, host.getPlayerBuyOrders().size() - maxRows);
                int curr = host.getTransactionsOrderScroll();
                host.setTransactionsOrderScroll(scrollY > 0 ? Math.max(0, curr - 1) : Math.min(maxOffset, curr + 1));
                return true;
            }
        } else if (this.activeSubTab == SubTab.VAULT) {
            int maxRows = Math.max(1, (host.contentH - 60) / 22);
            int maxOffset = Math.max(0, host.getVaultItems().size() - maxRows);
            this.vaultScroll = scrollY > 0 ? Math.max(0, this.vaultScroll - 1) : Math.min(maxOffset, this.vaultScroll + 1);
            return true;
        } else if (this.activeSubTab == SubTab.HISTORY) {
            int maxRows = Math.max(1, (host.contentH - 48) / 22);
            int maxOffset = Math.max(0, host.getTradeHistory().size() - maxRows);
            this.historyScroll = scrollY > 0 ? Math.max(0, this.historyScroll - 1) : Math.min(maxOffset, this.historyScroll + 1);
            return true;
        }
        return false;
    }

    public boolean mouseClicked(MarketplaceScreen host, Font font, double mouseX, double mouseY, int button) {
        if (button != 0) return false;

        int pillX = host.contentX + 4;
        int pillY = host.contentY + 3;
        int refBtnW = 66;
        int refBtnX = host.contentX + host.contentW - refBtnW - 4;

        for (SubTab st : SubTab.values()) {
            String label = switch (st) {
                case ORDERS -> st.label + " (" + (host.getPlayerListings().size() + host.getPlayerBuyOrders().size()) + ")";
                case VAULT -> st.label + " (" + host.getVaultItemCount() + ")";
                case HISTORY -> st.label + " (" + host.getTradeHistory().size() + ")";
            };
            int w = Math.min(130, font.width(label) + 12);
            if (pillX + w < refBtnX - 4) {
                if (MarketTheme.isInside(mouseX, mouseY, pillX, pillY, w, 15)) {
                    this.activeSubTab = st;
                    playClick();
                    return true;
                }
                pillX += w + 4;
            }
        }

        if (MarketTheme.isInside(mouseX, mouseY, refBtnX, pillY, refBtnW, 15)) {
            playClick();
            PacketDistributor.sendToServer(new RequestTransactionsC2S());
            return true;
        }

        if (this.activeSubTab == SubTab.ORDERS) {
            int halfW = (host.contentW - 12) / 2;
            int cardY = host.contentY + 34;
            int cardH = Math.max(48, host.contentH - 36);
            int maxRows = Math.max(1, (cardH - 8) / 24);
            int rowY = cardY + 4;

            List<OrderEntry> listings = host.getPlayerListings();
            for (int i = 0; i < maxRows; i++) {
                int idx = host.getTransactionsListingScroll() + i;
                if (idx >= listings.size()) break;
                int y = rowY + (i * 24);
                int btnX = host.contentX + halfW - 42 - 7;
                if (MarketTheme.isInside(mouseX, mouseY, btnX, y + 2, 42, 17)) {
                    playClick();
                    PacketDistributor.sendToServer(new CancelOrderC2S(false, listings.get(idx).id()));
                    return true;
                }
            }

            int col2X = host.contentX + halfW + 8;
            List<OrderEntry> orders = host.getPlayerBuyOrders();
            for (int i = 0; i < maxRows; i++) {
                int idx = host.getTransactionsOrderScroll() + i;
                if (idx >= orders.size()) break;
                int y = rowY + (i * 24);
                int btnX = col2X + halfW - 42 - 7;
                if (MarketTheme.isInside(mouseX, mouseY, btnX, y + 2, 42, 17)) {
                    playClick();
                    PacketDistributor.sendToServer(new CancelOrderC2S(true, orders.get(idx).id()));
                    return true;
                }
            }
        } else if (this.activeSubTab == SubTab.VAULT) {
            int cardX = host.contentX + 4;
            int cardW = host.contentW - 8;
            int bannerY = host.contentY + 23;
            int claimW = 96;
            int claimX = cardX + cardW - claimW - 6;
            boolean canClaim = host.getVaultItemCount() > 0 || host.getVaultCoins() > 0;
            if (canClaim && MarketTheme.isInside(mouseX, mouseY, claimX, bannerY + 4, claimW, 18)) {
                playClick();
                PacketDistributor.sendToServer(new ClaimVaultC2S());
                return true;
            }
        }

        return false;
    }

    private static void playClick() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }
}
