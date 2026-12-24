package com.omni.marketplace.client.screen;

import com.omni.marketplace.catalog.CategoryDef.MainCategory;
import com.omni.marketplace.catalog.CategoryDef.SubCategory;
import com.omni.marketplace.catalog.PriceEngine;
import com.omni.marketplace.client.FavoritesClientState;
import com.omni.marketplace.client.gui.MarketTheme;
import com.omni.marketplace.client.gui.view.BrowseTabView;
import com.omni.marketplace.client.gui.view.ExchangeTabView;
import com.omni.marketplace.client.gui.view.LedgersTabView;
import com.omni.marketplace.client.gui.view.SellTabView;
import com.omni.marketplace.client.gui.view.TradeModal;
import com.omni.marketplace.client.gui.widget.CategoryRail;
import com.omni.marketplace.client.gui.widget.CustomButton;
import com.omni.marketplace.client.gui.widget.CustomTabButton;
import com.omni.marketplace.network.MarketPackets.*;
import com.omni.marketplace.util.CurrencyUtils;
import com.omni.marketplace.util.CurrencyUtils.CurrencyBreakdown;
import com.omni.marketplace.util.ItemSerializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class MarketplaceScreen extends Screen {

    public enum Tab {
        BROWSE("⚔ Market Catalog", "⚔ Catalog"),
        SELL("✦ Merchant's Bag", "✦ Bag"),
        TRANSACTIONS("❖ Guild Ledgers", "❖ Ledgers"),
        EXCHANGE("⚖ Coin Exchange", "⚖ Coins");

        public final String label;
        public final String shortLabel;

        Tab(String label, String shortLabel) {
            this.label = label;
            this.shortLabel = shortLabel;
        }
    }

    private Tab currentTab = Tab.BROWSE;
    private MainCategory currentMainCategory = MainCategory.ALL;
    private SubCategory currentSubCategory = SubCategory.ALL;
    private BrowseTabView.SortMode sortMode = BrowseTabView.SortMode.ACTIVITY;
    private boolean activeOnlyFilter = false;

    // Account & Market Data
    private long playerBalance = 0L;
    private int vaultItemCount = 0;
    private long vaultCoins = 0L;

    private final List<CatalogEntry> catalogEntries = new ArrayList<>();
    private int catalogTotalMatches = 0;
    private final List<OrderEntry> playerListings = new ArrayList<>();
    private final List<OrderEntry> playerBuyOrders = new ArrayList<>();
    private final List<VaultEntry> vaultItems = new ArrayList<>();
    private final List<TradeHistoryEntry> tradeHistory = new ArrayList<>();
    private final List<OrderEntry> currentAsks = new ArrayList<>();
    private final List<OrderEntry> currentBids = new ArrayList<>();
    private ItemAnalytics currentAnalytics = null;

    // Selected Item & Trade Dialog State
    private CatalogEntry selectedCatalogEntry = null;
    private ItemStack selectedStack = ItemStack.EMPTY;
    private int selectedInventorySlot = -1;
    private boolean showTradeDialog = false;
    private boolean tradeIsBuy = true;
    private int tradeQuantity = 1;
    private long tradeUnitPrice = 100L;

    // Scrolling & Pagination
    private int catalogScrollOffset = 0;
    private int catalogPage = 0;
    private int transactionsListingScroll = 0;
    private int transactionsOrderScroll = 0;

    // Search Debounce
    private boolean pendingSearchRefresh = false;
    private long lastSearchEditTime = 0L;

    // In-GUI Toast Notification
    private String toastMessage = null;
    private boolean toastSuccess = true;
    private long toastExpireTime = 0L;

    // Hover Tooltips
    private ItemStack hoveredTooltipStack = ItemStack.EMPTY;
    private Component hoveredTooltipText = null;

    // Widgets & Sub-Views
    private final List<CustomTabButton> tabButtons = new ArrayList<>();
    private CustomButton takeAllVaultBtn;
    private EditBox searchBox;
    private EditBox qtyBox;
    private EditBox goldBox;
    private EditBox silverBox;
    private EditBox copperBox;
    private CategoryRail categoryRail;

    private final BrowseTabView browseView = new BrowseTabView();
    private final SellTabView sellView = new SellTabView();
    private final LedgersTabView ledgersView = new LedgersTabView();
    private final ExchangeTabView exchangeView = new ExchangeTabView();
    private final TradeModal tradeModal = new TradeModal();

    // Shared Layout Coordinates
    public int panelX, panelY, panelW, panelH;
    public int contentX, contentY, contentW, contentH;

    public MarketplaceScreen() {
        super(Component.literal("Global Trading Post"));
    }

    @Override
    protected void init() {
        super.init();
        this.clearWidgets();
        this.tabButtons.clear();

        this.panelW = Math.min(700, Math.max(340, this.width - 16));
        if (this.panelW > this.width) this.panelW = Math.max(200, this.width - 8);
        this.panelH = Math.min(430, Math.max(220, this.height - 16));
        if (this.panelH > this.height) this.panelH = Math.max(160, this.height - 8);
        this.panelX = Math.max(4, (this.width - this.panelW) / 2);
        this.panelY = Math.max(4, (this.height - this.panelH) / 2);

        this.contentX = this.panelX + 6;
        this.contentY = this.panelY + 52;
        this.contentW = this.panelW - 12;
        this.contentH = this.panelH - 58;

        this.takeAllVaultBtn = addRenderableWidget(new CustomButton(
                this.panelX + this.panelW - 84,
                this.panelY + 5,
                78,
                18,
                Component.literal("Claim All"),
                btn -> PacketDistributor.sendToServer(new ClaimVaultC2S())
        ).withColors(MarketTheme.BTN_ACCENT, MarketTheme.BTN_ACCENT_HOVER, 0xFFFFFFFF)
         .withBorder(MarketTheme.PANEL_BORDER_GOLD));

        int tabY = this.panelY + 28;
        int tabW = (this.panelW - 12) / Tab.values().length;
        int currentTabX = this.panelX + 6;
        for (Tab tab : Tab.values()) {
            int actualW = tabW - 2;
            String label = (actualW < 92) ? tab.shortLabel : tab.label;
            CustomTabButton tabBtn = addRenderableWidget(new CustomTabButton(
                    currentTabX, tabY, actualW, 20,
                    Component.literal(label),
                    tab == this.currentTab,
                    btn -> switchTab(tab)
            ));
            this.tabButtons.add(tabBtn);
            currentTabX += tabW;
        }

        this.categoryRail = new CategoryRail(this.contentX, this.contentY + 2, 28, this.contentH - 4, this.font, cat -> {
            this.currentMainCategory = cat;
            this.currentSubCategory = SubCategory.ALL;
            this.catalogPage = 0;
            this.catalogScrollOffset = 0;
            refreshCatalog();
        });
        this.categoryRail.setActiveCategory(this.currentMainCategory);

        String prevSearch = this.searchBox != null ? this.searchBox.getValue() : "";
        this.searchBox = new EditBox(this.font, this.contentX + 32, this.contentY + 2, 200, 14, Component.literal("Search"));
        this.searchBox.setHint(Component.translatable("gui.omni_marketplace.search_placeholder"));
        this.searchBox.setValue(prevSearch);
        this.searchBox.setResponder(text -> {
            this.pendingSearchRefresh = true;
            this.lastSearchEditTime = System.currentTimeMillis();
        });
        addWidget(this.searchBox);

        this.qtyBox = new EditBox(this.font, 0, 0, 30, 14, Component.literal("Qty"));
        this.qtyBox.setValue(String.valueOf(this.tradeQuantity));
        this.qtyBox.setFilter(s -> s.matches("\\d*"));
        this.qtyBox.setMaxLength(4);
        this.qtyBox.setResponder(val -> {
            try { this.tradeQuantity = Math.max(1, Integer.parseInt(val.trim())); } catch (Exception ignored) {}
        });
        addWidget(this.qtyBox);

        CurrencyBreakdown b = CurrencyUtils.breakdown(this.tradeUnitPrice);

        this.goldBox = new EditBox(this.font, 0, 0, 30, 14, Component.literal("Gold"));
        this.goldBox.setValue(String.valueOf(b.gold()));
        this.goldBox.setFilter(s -> s.matches("\\d*"));
        this.goldBox.setMaxLength(6);
        this.goldBox.setResponder(val -> updatePriceFromBoxes());
        addWidget(this.goldBox);

        this.silverBox = new EditBox(this.font, 0, 0, 26, 14, Component.literal("Silver"));
        this.silverBox.setValue(String.valueOf(b.silver()));
        this.silverBox.setFilter(s -> s.matches("\\d*"));
        this.silverBox.setMaxLength(2);
        this.silverBox.setResponder(val -> updatePriceFromBoxes());
        addWidget(this.silverBox);

        this.copperBox = new EditBox(this.font, 0, 0, 26, 14, Component.literal("Copper"));
        this.copperBox.setValue(String.valueOf(b.copper()));
        this.copperBox.setFilter(s -> s.matches("\\d*"));
        this.copperBox.setMaxLength(2);
        this.copperBox.setResponder(val -> updatePriceFromBoxes());
        addWidget(this.copperBox);

        updateWidgetVisibility();
        refreshCatalog();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.pendingSearchRefresh && (System.currentTimeMillis() - this.lastSearchEditTime >= 180L)) {
            this.pendingSearchRefresh = false;
            this.catalogPage = 0;
            this.catalogScrollOffset = 0;
            refreshCatalog();
        }
    }

    public void setDialogFocus(EditBox target) {
        if (this.qtyBox != null) this.qtyBox.setFocused(this.qtyBox == target);
        if (this.goldBox != null) this.goldBox.setFocused(this.goldBox == target);
        if (this.silverBox != null) this.silverBox.setFocused(this.silverBox == target);
        if (this.copperBox != null) this.copperBox.setFocused(this.copperBox == target);
        if (this.searchBox != null) this.searchBox.setFocused(false);
        this.setFocused(target);
    }

    private void updateWidgetVisibility() {
        boolean inDialog = this.showTradeDialog;
        if (this.searchBox != null) this.searchBox.setVisible(!inDialog && this.currentTab == Tab.BROWSE);
        if (this.qtyBox != null) this.qtyBox.setVisible(inDialog);
        if (this.goldBox != null) this.goldBox.setVisible(inDialog);
        if (this.silverBox != null) this.silverBox.setVisible(inDialog);
        if (this.copperBox != null) this.copperBox.setVisible(inDialog);
        for (CustomTabButton btn : this.tabButtons) {
            btn.visible = !inDialog;
        }
        if (this.takeAllVaultBtn != null) {
            this.takeAllVaultBtn.visible = !inDialog;
        }
    }

    public void updatePriceFromBoxes() {
        try {
            long g = (goldBox != null && !goldBox.getValue().trim().isEmpty()) ? Math.max(0, Long.parseLong(goldBox.getValue().trim())) : 0L;
            long s = (silverBox != null && !silverBox.getValue().trim().isEmpty()) ? Math.max(0, Long.parseLong(silverBox.getValue().trim())) : 0L;
            long c = (copperBox != null && !copperBox.getValue().trim().isEmpty()) ? Math.max(0, Long.parseLong(copperBox.getValue().trim())) : 0L;
            this.tradeUnitPrice = Math.max(1L, CurrencyUtils.toCopper(g, s, c));
        } catch (Exception ignored) {}
    }

    public void adjustPriceByCopper(long delta) {
        updatePriceFromBoxes();
        setBoxesFromPrice(Math.max(1L, this.tradeUnitPrice + delta));
    }

    public void setBoxesFromPrice(long copperPrice) {
        this.tradeUnitPrice = Math.max(1L, copperPrice);
        CurrencyBreakdown b = CurrencyUtils.breakdown(this.tradeUnitPrice);
        if (this.goldBox != null) this.goldBox.setValue(String.valueOf(b.gold()));
        if (this.silverBox != null) this.silverBox.setValue(String.valueOf(b.silver()));
        if (this.copperBox != null) this.copperBox.setValue(String.valueOf(b.copper()));
    }

    private void switchTab(Tab tab) {
        this.currentTab = tab;
        this.showTradeDialog = false;
        this.tradeModal.resetHold();
        updateWidgetVisibility();
        for (int i = 0; i < Tab.values().length && i < this.tabButtons.size(); i++) {
            this.tabButtons.get(i).setSelected(Tab.values()[i] == tab);
        }
        if (tab == Tab.TRANSACTIONS) {
            PacketDistributor.sendToServer(new RequestTransactionsC2S());
        } else if (tab == Tab.BROWSE) {
            refreshCatalog();
        }
    }

    public void showNotification(boolean success, String message) {
        this.toastSuccess = success;
        this.toastMessage = message;
        this.toastExpireTime = System.currentTimeMillis() + 4200L;
    }

    public void updateAccount(long balance, int vaultCount, long vaultCoins) {
        this.playerBalance = balance;
        this.vaultItemCount = vaultCount;
        this.vaultCoins = vaultCoins;
    }

    public void updateOrderBook(String itemId, List<OrderEntry> asks, List<OrderEntry> bids, ItemAnalytics analytics) {
        this.currentAsks.clear();
        this.currentAsks.addAll(asks);
        this.currentBids.clear();
        this.currentBids.addAll(bids);
        this.currentAnalytics = analytics;

        // If trade modal is open for this item and user opened from bag where catalog stats were absent, refine initial suggested price
        if (this.showTradeDialog && this.selectedCatalogEntry != null && this.selectedCatalogEntry.itemId().equals(itemId)) {
            long lowestAsk = !asks.isEmpty() ? asks.get(0).unitPrice() : this.selectedCatalogEntry.lowestSell();
            long highestBid = !bids.isEmpty() ? bids.get(0).unitPrice() : this.selectedCatalogEntry.highestBuy();
            int supply = asks.stream().mapToInt(OrderEntry::quantity).sum();
            int demand = bids.stream().mapToInt(OrderEntry::quantity).sum();
            this.selectedCatalogEntry = new CatalogEntry(itemId, this.selectedCatalogEntry.sampleNbt(), lowestAsk, highestBid,
                    this.selectedCatalogEntry.suggestedPrice(), supply, demand);
        }
    }

    public void updateFavorites(List<String> favs) {
        FavoritesClientState.setFavorites(favs);
        if (this.currentMainCategory == MainCategory.FAVORITES) {
            refreshCatalog();
        }
    }

    public void updateCatalog(List<CatalogEntry> entries, int totalMatches, int page) {
        this.catalogEntries.clear();
        this.catalogEntries.addAll(entries);
        this.catalogTotalMatches = totalMatches;
        this.catalogPage = page;
        if (this.selectedCatalogEntry == null && !this.catalogEntries.isEmpty()) {
            this.selectedCatalogEntry = this.catalogEntries.get(0);
        } else if (this.selectedCatalogEntry != null) {
            for (CatalogEntry e : entries) {
                if (e.itemId().equals(this.selectedCatalogEntry.itemId())) {
                    this.selectedCatalogEntry = e;
                    break;
                }
            }
        }
    }

    public void updateTransactions(List<OrderEntry> listings, List<OrderEntry> buyOrders,
                                   List<VaultEntry> vault, List<TradeHistoryEntry> history) {
        this.playerListings.clear();
        this.playerListings.addAll(listings);
        this.playerBuyOrders.clear();
        this.playerBuyOrders.addAll(buyOrders);
        this.vaultItems.clear();
        this.vaultItems.addAll(vault);
        this.tradeHistory.clear();
        this.tradeHistory.addAll(history);
    }

    public void refreshCatalog() {
        String query = searchBox != null ? searchBox.getValue() : "";
        PacketDistributor.sendToServer(new RequestCatalogC2S(
                query, this.currentMainCategory.name(), this.currentSubCategory.name(),
                this.catalogPage, this.sortMode.id, this.activeOnlyFilter
        ));
    }

    public void openTradeDialogForCatalog(CatalogEntry entry) {
        Minecraft mc = Minecraft.getInstance();
        this.tradeModal.resetHold();
        this.selectedCatalogEntry = entry;
        this.selectedInventorySlot = -1;
        this.selectedStack = mc.level != null
                ? ItemSerializer.deserialize(entry.sampleNbt(), entry.itemId(), 1, mc.level.registryAccess())
                : ItemStack.EMPTY;
        setTradeQuantity(1);
        long targetPrice = entry.lowestSell() > 0 ? entry.lowestSell() : (entry.highestBuy() > 0 ? entry.highestBuy() : entry.suggestedPrice());
        if (targetPrice <= 0) targetPrice = 100L;
        setBoxesFromPrice(targetPrice);
        this.currentAsks.clear();
        this.currentBids.clear();
        this.currentAnalytics = null;
        PacketDistributor.sendToServer(new RequestItemDetailsC2S(entry.itemId()));
        this.tradeIsBuy = true;
        this.showTradeDialog = true;
        setDialogFocus(null);
        updateWidgetVisibility();
    }

    public void openTradeDialogForInventory(ItemStack stack, int slotIndex) {
        Minecraft mc = Minecraft.getInstance();
        this.tradeModal.resetHold();
        this.selectedStack = stack.copy();
        this.selectedInventorySlot = slotIndex;
        ResourceLocation loc = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String itemId = loc.toString();

        CatalogEntry matched = null;
        for (CatalogEntry e : this.catalogEntries) {
            if (e.itemId().equals(itemId)) {
                matched = e;
                break;
            }
        }
        if (matched != null) {
            this.selectedCatalogEntry = matched;
        } else {
            long baseline = PriceEngine.getBaselinePrice(stack.getItem());
            String nbt = mc.level != null ? ItemSerializer.serialize(stack, mc.level.registryAccess()) : "";
            this.selectedCatalogEntry = new CatalogEntry(itemId, nbt, 0, 0, baseline, 0, 0);
        }

        setTradeQuantity(stack.getCount());
        long targetPrice = this.selectedCatalogEntry.highestBuy() > 0
                ? this.selectedCatalogEntry.highestBuy()
                : (this.selectedCatalogEntry.lowestSell() > 0 ? this.selectedCatalogEntry.lowestSell() : this.selectedCatalogEntry.suggestedPrice());
        if (targetPrice <= 0) targetPrice = 100L;
        setBoxesFromPrice(targetPrice);
        this.currentAsks.clear();
        this.currentBids.clear();
        this.currentAnalytics = null;
        PacketDistributor.sendToServer(new RequestItemDetailsC2S(itemId));
        this.tradeIsBuy = false;
        this.showTradeDialog = true;
        setDialogFocus(null);
        updateWidgetVisibility();
    }

    public void closeTradeDialog() {
        this.tradeModal.resetHold();
        this.showTradeDialog = false;
        setDialogFocus(null);
        updateWidgetVisibility();
    }

    public int resolveInventorySlot(String itemId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return -1;
        Inventory inv = mc.player.getInventory();
        if (this.selectedInventorySlot >= 0 && this.selectedInventorySlot < inv.getContainerSize()) {
            ItemStack s = inv.getItem(this.selectedInventorySlot);
            if (!s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(itemId)) {
                return this.selectedInventorySlot;
            }
        }
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(itemId)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        graphics.fillGradient(0, 0, this.width, this.height, MarketTheme.BACKDROP, 0xDC100B12);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(graphics, mouseX, mouseY, partialTicks);
        this.hoveredTooltipStack = ItemStack.EMPTY;
        this.hoveredTooltipText = null;

        if (this.showTradeDialog) {
            this.tradeModal.updateHoldRepeat(this, mouseX, mouseY);
            this.tradeModal.render(this, graphics, this.font, mouseX, mouseY, partialTicks);
        } else {
            MarketTheme.drawMedievalFrame(graphics, this.panelX, this.panelY, this.panelW, this.panelH);
            renderHeader(graphics);

            switch (this.currentTab) {
                case BROWSE -> this.browseView.render(this, graphics, this.font, mouseX, mouseY, partialTicks);
                case SELL -> this.sellView.render(this, graphics, this.font, mouseX, mouseY);
                case TRANSACTIONS -> this.ledgersView.render(this, graphics, this.font, mouseX, mouseY);
                case EXCHANGE -> this.exchangeView.render(this, graphics, this.font, mouseX, mouseY);
            }

            super.render(graphics, mouseX, mouseY, partialTicks);

            if (this.currentTab == Tab.BROWSE && this.categoryRail != null) {
                this.categoryRail.renderTooltip(graphics, mouseX, mouseY);
            }
        }

        renderToast(graphics);

        if ((this.hoveredTooltipStack != null && !this.hoveredTooltipStack.isEmpty()) || this.hoveredTooltipText != null) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 500.0F);
            if (this.hoveredTooltipStack != null && !this.hoveredTooltipStack.isEmpty()) {
                graphics.renderTooltip(this.font, this.hoveredTooltipStack, mouseX, mouseY);
                this.hoveredTooltipStack = ItemStack.EMPTY;
            } else if (this.hoveredTooltipText != null) {
                graphics.renderTooltip(this.font, this.hoveredTooltipText, mouseX, mouseY);
                this.hoveredTooltipText = null;
            }
            graphics.pose().popPose();
        }
    }

    private void renderHeader(GuiGraphics graphics) {
        int claimBtnX = this.panelX + this.panelW - 84;
        int rightLimit = claimBtnX - 8;

        if (this.takeAllVaultBtn != null) {
            this.takeAllVaultBtn.active = (this.vaultItemCount > 0 || this.vaultCoins > 0);
        }

        if (this.panelW >= 580) {
            graphics.drawString(this.font, Component.literal("❖ §6GLOBAL TRADING POST"), this.panelX + 12, this.panelY + 10, MarketTheme.TEXT_TITLE, false);
            String walletText = "§7Purse: " + CurrencyUtils.format(this.playerBalance);
            graphics.drawString(this.font, Component.literal(walletText), this.panelX + 150, this.panelY + 10, MarketTheme.TEXT_GOLD, false);
            String vaultText = String.format("§7Vault: §e%d goods §7| %s", this.vaultItemCount, CurrencyUtils.format(this.vaultCoins));
            int vaultTextW = this.font.width(vaultText);
            int vaultTextX = Math.max(this.panelX + 280, rightLimit - vaultTextW);
            graphics.drawString(this.font, Component.literal(MarketTheme.trimText(this.font, vaultText, rightLimit - vaultTextX)),
                    vaultTextX, this.panelY + 10, MarketTheme.TEXT_PRIMARY, false);
        } else {
            graphics.drawString(this.font, Component.literal("§6TRADING POST"), this.panelX + 10, this.panelY + 6, MarketTheme.TEXT_TITLE, false);
            String walletText = "§7Purse: " + CurrencyUtils.format(this.playerBalance);
            graphics.drawString(this.font, Component.literal(walletText), this.panelX + 10, this.panelY + 16, MarketTheme.TEXT_GOLD, false);
            String vaultText = String.format("§7Vault: §e%d §7| %s", this.vaultItemCount, CurrencyUtils.format(this.vaultCoins));
            int vaultTextW = this.font.width(vaultText);
            int vaultTextX = Math.max(this.panelX + 115, rightLimit - vaultTextW);
            graphics.drawString(this.font, Component.literal(MarketTheme.trimText(this.font, vaultText, rightLimit - vaultTextX)),
                    vaultTextX, this.panelY + 16, MarketTheme.TEXT_PRIMARY, false);
        }
    }

    private void renderToast(GuiGraphics graphics) {
        if (this.toastMessage == null || System.currentTimeMillis() > this.toastExpireTime) {
            this.toastMessage = null;
            return;
        }
        int maxW = Math.min(this.panelW - 24, 420);
        String trimmed = MarketTheme.trimText(this.font, this.toastMessage, maxW - 18);
        int w = Math.max(140, this.font.width(trimmed) + 18);
        int h = 18;
        int x = (this.width - w) / 2;
        int y = Math.max(2, this.panelY - 22);
        int bg = this.toastSuccess ? 0xE8132B19 : 0xE8321111;
        int border = this.toastSuccess ? MarketTheme.BTN_PRIMARY_BORDER : MarketTheme.BTN_DANGER_BORDER;

        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 450.0F);
        graphics.fill(x, y, x + w, y + h, border);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, bg);
        graphics.drawCenteredString(this.font, Component.literal(trimmed), x + w / 2, y + 5, 0xFFFFFFFF);
        graphics.pose().popPose();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.showTradeDialog) return true;
        boolean handled = switch (this.currentTab) {
            case BROWSE -> this.browseView.mouseScrolled(this, this.font, mouseX, mouseY, scrollY);
            case TRANSACTIONS -> this.ledgersView.mouseScrolled(this, mouseX, mouseY, scrollY);
            default -> false;
        };
        return handled || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.showTradeDialog) {
            return this.tradeModal.mouseClicked(this, this.font, mouseX, mouseY, button);
        }

        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }

        boolean handled = switch (this.currentTab) {
            case BROWSE -> this.browseView.mouseClicked(this, this.font, mouseX, mouseY, button);
            case SELL -> this.sellView.mouseClicked(this, mouseX, mouseY, button);
            case TRANSACTIONS -> this.ledgersView.mouseClicked(this, this.font, mouseX, mouseY, button);
            case EXCHANGE -> this.exchangeView.mouseClicked(this, mouseX, mouseY, button);
        };
        return handled;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) this.tradeModal.resetHold();
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        this.tradeModal.resetHold();
        super.onClose();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.showTradeDialog) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                closeTradeDialog();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                String itemId = this.selectedCatalogEntry != null ? this.selectedCatalogEntry.itemId()
                        : (!this.selectedStack.isEmpty() ? BuiltInRegistries.ITEM.getKey(this.selectedStack.getItem()).toString() : "");
                this.tradeModal.submitCustomOrder(this, Minecraft.getInstance(), itemId);
                return true;
            }
            if (this.qtyBox != null && this.qtyBox.isFocused() && this.qtyBox.keyPressed(keyCode, scanCode, modifiers)) return true;
            if (this.goldBox != null && this.goldBox.isFocused() && this.goldBox.keyPressed(keyCode, scanCode, modifiers)) return true;
            if (this.silverBox != null && this.silverBox.isFocused() && this.silverBox.keyPressed(keyCode, scanCode, modifiers)) return true;
            if (this.copperBox != null && this.copperBox.isFocused() && this.copperBox.keyPressed(keyCode, scanCode, modifiers)) return true;

            if (keyCode == GLFW.GLFW_KEY_TAB) {
                if (this.qtyBox != null && this.qtyBox.isFocused()) setDialogFocus(this.goldBox);
                else if (this.goldBox != null && this.goldBox.isFocused()) setDialogFocus(this.silverBox);
                else if (this.silverBox != null && this.silverBox.isFocused()) setDialogFocus(this.copperBox);
                else if (this.copperBox != null && this.copperBox.isFocused()) setDialogFocus(this.qtyBox);
                else setDialogFocus(this.goldBox);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_KP_ADD) {
                adjustPriceByCopper(5L);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_DOWN || keyCode == GLFW.GLFW_KEY_KP_SUBTRACT) {
                adjustPriceByCopper(-5L);
                return true;
            }
            return true;
        }

        if (this.searchBox != null && this.searchBox.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                this.pendingSearchRefresh = false;
                this.catalogPage = 0;
                this.catalogScrollOffset = 0;
                refreshCatalog();
                return true;
            }
            if (this.searchBox.keyPressed(keyCode, scanCode, modifiers)) return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (this.showTradeDialog) {
            if (this.qtyBox != null && this.qtyBox.isFocused() && this.qtyBox.charTyped(codePoint, modifiers)) return true;
            if (this.goldBox != null && this.goldBox.isFocused() && this.goldBox.charTyped(codePoint, modifiers)) return true;
            if (this.silverBox != null && this.silverBox.isFocused() && this.silverBox.charTyped(codePoint, modifiers)) return true;
            if (this.copperBox != null && this.copperBox.isFocused() && this.copperBox.charTyped(codePoint, modifiers)) return true;
            return true;
        }
        if (this.searchBox != null && this.searchBox.isFocused() && this.searchBox.charTyped(codePoint, modifiers)) {
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // Accessors for Modular Views
    public MainCategory getCurrentMainCategory() { return currentMainCategory; }
    public void setCurrentMainCategory(MainCategory cat) { this.currentMainCategory = cat; }
    public SubCategory getCurrentSubCategory() { return currentSubCategory; }
    public void setCurrentSubCategory(SubCategory sub) { this.currentSubCategory = sub; }
    public BrowseTabView.SortMode getSortMode() { return sortMode; }
    public void setSortMode(BrowseTabView.SortMode mode) { this.sortMode = mode; }
    public boolean isActiveOnlyFilter() { return activeOnlyFilter; }
    public void setActiveOnlyFilter(boolean activeOnly) { this.activeOnlyFilter = activeOnly; }

    public long getPlayerBalance() { return playerBalance; }
    public int getVaultItemCount() { return vaultItemCount; }
    public long getVaultCoins() { return vaultCoins; }
    public List<CatalogEntry> getCatalogEntries() { return catalogEntries; }
    public int getCatalogTotalMatches() { return catalogTotalMatches; }
    public int getCatalogPage() { return catalogPage; }
    public void setCatalogPage(int page) { this.catalogPage = page; }
    public int getCatalogScrollOffset() { return catalogScrollOffset; }
    public void setCatalogScrollOffset(int offset) { this.catalogScrollOffset = offset; }

    public List<OrderEntry> getPlayerListings() { return playerListings; }
    public List<OrderEntry> getPlayerBuyOrders() { return playerBuyOrders; }
    public List<VaultEntry> getVaultItems() { return vaultItems; }
    public List<TradeHistoryEntry> getTradeHistory() { return tradeHistory; }
    public int getTransactionsListingScroll() { return transactionsListingScroll; }
    public void setTransactionsListingScroll(int s) { this.transactionsListingScroll = s; }
    public int getTransactionsOrderScroll() { return transactionsOrderScroll; }
    public void setTransactionsOrderScroll(int s) { this.transactionsOrderScroll = s; }

    public List<OrderEntry> getCurrentAsks() { return currentAsks; }
    public List<OrderEntry> getCurrentBids() { return currentBids; }
    public ItemAnalytics getCurrentAnalytics() { return currentAnalytics; }

    public CatalogEntry getSelectedCatalogEntry() { return selectedCatalogEntry; }
    public ItemStack getSelectedStack() { return selectedStack; }
    public int getSelectedInventorySlot() { return selectedInventorySlot; }

    public boolean isTradeIsBuy() { return tradeIsBuy; }
    public void setTradeIsBuy(boolean buy) { this.tradeIsBuy = buy; }
    public int getTradeQuantity() { return tradeQuantity; }
    public void setTradeQuantity(int qty) {
        this.tradeQuantity = Math.max(1, qty);
        if (this.qtyBox != null) this.qtyBox.setValue(String.valueOf(this.tradeQuantity));
    }
    public long getTradeUnitPrice() { return tradeUnitPrice; }

    public EditBox getSearchBox() { return searchBox; }
    public EditBox getQtyBox() { return qtyBox; }
    public EditBox getGoldBox() { return goldBox; }
    public EditBox getSilverBox() { return silverBox; }
    public EditBox getCopperBox() { return copperBox; }
    public CategoryRail getCategoryRail() { return categoryRail; }

    public void setHoveredTooltip(ItemStack stack) { this.hoveredTooltipStack = stack; }
    public void setHoveredTooltip(Component text) { this.hoveredTooltipText = text; }
}
