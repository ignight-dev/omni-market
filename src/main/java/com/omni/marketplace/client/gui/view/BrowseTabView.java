package com.omni.marketplace.client.gui.view;

import com.omni.marketplace.catalog.CategoryDef;
import com.omni.marketplace.catalog.CategoryDef.MainCategory;
import com.omni.marketplace.catalog.CategoryDef.SubCategory;
import com.omni.marketplace.client.FavoritesClientState;
import com.omni.marketplace.client.gui.MarketTheme;
import com.omni.marketplace.client.gui.widget.CategoryRail;
import com.omni.marketplace.client.screen.MarketplaceScreen;
import com.omni.marketplace.network.MarketPackets.CatalogEntry;
import com.omni.marketplace.network.MarketPackets.ToggleFavoriteC2S;
import com.omni.marketplace.util.CurrencyUtils;
import com.omni.marketplace.util.ItemSerializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class BrowseTabView {

    public enum SortMode {
        ACTIVITY("activity", "Activity"),
        ASK_ASC("ask_asc", "Ask ↑"),
        ASK_DESC("ask_desc", "Ask ↓"),
        BID_DESC("bid_desc", "Bid ↓"),
        SUPPLY_DESC("supply_desc", "Supply"),
        NAME_ASC("name_asc", "A-Z");

        public final String id;
        public final String label;

        SortMode(String id, String label) {
            this.id = id;
            this.label = label;
        }

        public SortMode next() {
            SortMode[] vals = values();
            return vals[(this.ordinal() + 1) % vals.length];
        }
    }

    private record Layout(
            int leftX, int leftW,
            int searchX, int searchY, int searchW, int clearBtnX, boolean hasClear,
            int activeToggleX, int activeToggleW, int sortBtnX, int sortBtnW, int filterRowY,
            int pillStartY, int tableX, int tableY, int tableW, int tableH,
            int visibleRows, int pagY,
            int askX, int bidX, int supplyX, int tradeBtnX, int tradeBtnW, boolean showSupplyCol
    ) {}

    private Layout computeLayout(MarketplaceScreen host, Font font) {
        int leftX = host.contentX + 32;
        int leftW = host.contentW - 36;

        int filterRowY = host.contentY + 2;
        int sortBtnW = leftW >= 420 ? 74 : 62;
        int activeToggleW = leftW >= 420 ? 68 : 54;
        int sortBtnX = leftX + leftW - sortBtnW;
        int activeToggleX = sortBtnX - activeToggleW - 3;
        int searchX = leftX;
        int searchW = Math.max(80, activeToggleX - searchX - 4);
        EditBox searchBox = host.getSearchBox();
        boolean hasClear = searchBox != null && !searchBox.getValue().isEmpty();
        int clearBtnX = searchX + searchW - 13;

        int pillX = leftX;
        int pillY = host.contentY + 19;
        int pillRowH = 15;
        List<SubCategory> subs = CategoryDef.getSubCategories(host.getCurrentMainCategory());
        for (SubCategory sub : subs) {
            int btnW = font.width(sub.displayName) + 8;
            if (pillX + btnW > leftX + leftW && pillX > leftX) {
                pillX = leftX;
                pillY += pillRowH;
            }
            pillX += btnW + 2;
        }

        int tableY = pillY + pillRowH + 2;
        int tableH = Math.max(60, host.contentH - (tableY - host.contentY) - 16);
        int visibleRows = Math.max(1, (tableH - 20) / 22);
        int pagY = tableY + tableH + 2;

        boolean showSupplyCol = leftW >= 430;
        int tradeBtnW = leftW >= 420 ? 48 : 42;
        int tradeBtnX = leftX + leftW - tradeBtnW - 6;
        int supplyX = showSupplyCol ? (tradeBtnX - 56) : tradeBtnX;
        int bidX = (showSupplyCol ? supplyX : tradeBtnX) - 70;
        int askX = bidX - 72;

        return new Layout(
                leftX, leftW,
                searchX, filterRowY, searchW, clearBtnX, hasClear,
                activeToggleX, activeToggleW, sortBtnX, sortBtnW, filterRowY,
                host.contentY + 19, leftX, tableY, leftX + leftW - leftX, tableH,
                visibleRows, pagY, askX, bidX, supplyX, tradeBtnX, tradeBtnW, showSupplyCol
        );
    }

    public void render(MarketplaceScreen host, GuiGraphics graphics, Font font, int mouseX, int mouseY, float partialTicks) {
        CategoryRail rail = host.getCategoryRail();
        if (rail != null) {
            rail.render(graphics, mouseX, mouseY);
        }

        Layout l = computeLayout(host, font);

        // 1. Search Box + Clear [X] + Active Only + Sort
        graphics.fill(l.searchX - 1, l.searchY - 1, l.searchX + l.searchW + 1, l.searchY + 15, MarketTheme.PANEL_BORDER);
        graphics.fill(l.searchX, l.searchY, l.searchX + l.searchW, l.searchY + 14, MarketTheme.SLOT_BG);
        EditBox searchBox = host.getSearchBox();
        if (searchBox != null) {
            searchBox.setX(l.searchX);
            searchBox.setY(l.searchY);
            searchBox.setWidth(l.hasClear ? l.searchW - 14 : l.searchW);
            searchBox.render(graphics, mouseX, mouseY, partialTicks);
        }

        if (l.hasClear) {
            boolean clrHov = MarketTheme.isInside(mouseX, mouseY, l.clearBtnX, l.searchY + 1, 12, 12);
            graphics.drawCenteredString(font, Component.literal("✕"), l.clearBtnX + 6, l.searchY + 3, clrHov ? 0xFFFFFFFF : MarketTheme.TEXT_MUTED);
            if (clrHov) {
                host.setHoveredTooltip(Component.literal("§7Clear search"));
            }
        }

        boolean actHov = MarketTheme.isInside(mouseX, mouseY, l.activeToggleX, l.filterRowY, l.activeToggleW, 14);
        String activeLabel = host.isActiveOnlyFilter() ? "● Active" : "○ All Goods";
        MarketTheme.drawPill(graphics, font, l.activeToggleX, l.filterRowY, l.activeToggleW, 14, activeLabel, host.isActiveOnlyFilter(), actHov);
        if (actHov) {
            host.setHoveredTooltip(Component.literal(host.isActiveOnlyFilter()
                    ? "§aShowing only items with active market orders\n§7Click to show all catalog items"
                    : "§7Showing full item catalog\n§aClick to filter to active orders only"));
        }

        boolean sortHov = MarketTheme.isInside(mouseX, mouseY, l.sortBtnX, l.filterRowY, l.sortBtnW, 14);
        MarketTheme.drawBevelButton(graphics, font, l.sortBtnX, l.filterRowY, l.sortBtnW, 14,
                "⇅ " + host.getSortMode().label,
                MarketTheme.BTN_DEFAULT, MarketTheme.BTN_DEFAULT_HOVER, MarketTheme.BTN_DEFAULT_BORDER,
                MarketTheme.TEXT_GOLD, sortHov, true);
        if (sortHov) {
            host.setHoveredTooltip(Component.literal("§6Sort: §f" + host.getSortMode().label + "\n§7Click to cycle sort order"));
        }

        // 2. Sub-Category Pills
        int pillX = l.leftX;
        int pillY = l.pillStartY;
        int pillRowH = 15;
        List<SubCategory> subs = CategoryDef.getSubCategories(host.getCurrentMainCategory());
        for (SubCategory sub : subs) {
            int btnW = font.width(sub.displayName) + 8;
            if (pillX + btnW > l.leftX + l.leftW && pillX > l.leftX) {
                pillX = l.leftX;
                pillY += pillRowH;
            }
            boolean isSubActive = (sub == host.getCurrentSubCategory());
            boolean isSubHov = MarketTheme.isInside(mouseX, mouseY, pillX, pillY, btnW, 13);
            MarketTheme.drawPill(graphics, font, pillX, pillY, btnW, 13, sub.displayName, isSubActive, isSubHov);
            pillX += btnW + 2;
        }

        // 3. Catalog Table Frame & Header
        MarketTheme.drawMedievalCard(graphics, l.tableX, l.tableY, l.tableW, l.tableH, MarketTheme.SLOT_BG);
        graphics.fill(l.tableX + 1, l.tableY + 1, l.tableX + l.tableW - 1, l.tableY + 16, MarketTheme.PANEL_HEADER_BG);
        graphics.fill(l.tableX + 1, l.tableY + 16, l.tableX + l.tableW - 1, l.tableY + 17, MarketTheme.PANEL_BORDER_GOLD);

        graphics.drawString(font, Component.literal("★"), l.tableX + 24, l.tableY + 4, MarketTheme.TEXT_GOLD, false);
        graphics.drawString(font, Component.literal("Item"), l.tableX + 38, l.tableY + 4, MarketTheme.TEXT_GOLD, false);
        graphics.drawString(font, Component.literal("Ask"), l.askX, l.tableY + 4, MarketTheme.TEXT_GOLD, false);
        graphics.drawString(font, Component.literal("Bid"), l.bidX, l.tableY + 4, MarketTheme.TEXT_GOLD, false);
        if (l.showSupplyCol) {
            graphics.drawString(font, Component.literal("Sup/Dem"), l.supplyX, l.tableY + 4, MarketTheme.TEXT_GOLD, false);
        }
        graphics.drawString(font, Component.literal("Trade"), l.tradeBtnX + 8, l.tableY + 4, MarketTheme.TEXT_GOLD, false);

        // 4. Rows
        List<CatalogEntry> entries = host.getCatalogEntries();
        int maxOffset = Math.max(0, entries.size() - l.visibleRows);
        int scrollOffset = Math.min(host.getCatalogScrollOffset(), maxOffset);
        host.setCatalogScrollOffset(scrollOffset);

        int rowY = l.tableY + 18;
        Minecraft mc = Minecraft.getInstance();

        for (int i = 0; i < l.visibleRows; i++) {
            int index = scrollOffset + i;
            if (index >= entries.size()) break;
            CatalogEntry entry = entries.get(index);
            int currentY = rowY + (i * 22);

            boolean isHovered = MarketTheme.isInside(mouseX, mouseY, l.tableX + 1, currentY, l.tableW - 7, 21);
            boolean isSelected = host.getSelectedCatalogEntry() != null && host.getSelectedCatalogEntry().itemId().equals(entry.itemId());

            int rowBg = isSelected ? 0x38D4AF37 : (isHovered ? MarketTheme.ROW_HOVER : (i % 2 == 0 ? MarketTheme.ROW_EVEN : MarketTheme.ROW_ODD));
            graphics.fill(l.tableX + 1, currentY, l.tableX + l.tableW - 5, currentY + 21, rowBg);

            if (isSelected) {
                graphics.fill(l.tableX + 1, currentY, l.tableX + 3, currentY + 21, MarketTheme.PANEL_CORNER_GOLD);
            } else if (isHovered) {
                graphics.fill(l.tableX + 1, currentY, l.tableX + 2, currentY + 21, MarketTheme.PANEL_BORDER_GOLD);
            }

            // Item Slot
            int slotX = l.tableX + 3;
            int slotY = currentY + 2;
            graphics.fill(slotX, slotY, slotX + 18, slotY + 18, MarketTheme.SLOT_BORDER);
            graphics.fill(slotX + 1, slotY + 1, slotX + 17, slotY + 17, 0xFF0A090D);

            ItemStack stack = mc.level != null
                    ? ItemSerializer.deserialize(entry.sampleNbt(), entry.itemId(), 1, mc.level.registryAccess())
                    : ItemStack.EMPTY;
            if (!stack.isEmpty()) {
                graphics.renderItem(stack, slotX + 1, slotY + 1);
                if (MarketTheme.isInside(mouseX, mouseY, slotX, slotY, 18, 18)) {
                    host.setHoveredTooltip(stack);
                }
            }

            // Watchlist Star
            int starX = l.tableX + 23;
            int starY = currentY + 3;
            boolean isFav = FavoritesClientState.isFavorite(entry.itemId());
            boolean isStarHovered = MarketTheme.isInside(mouseX, mouseY, starX, starY, 12, 16);
            String starIcon = isFav ? "§6★" : (isStarHovered ? "§e☆" : "§8☆");
            graphics.drawString(font, Component.literal(starIcon), starX + 1, currentY + 7, isFav ? MarketTheme.TEXT_GOLD : MarketTheme.TEXT_MUTED, false);
            if (isStarHovered) {
                host.setHoveredTooltip(Component.literal(isFav ? "§cRemove from Watchlist" : "§6★ Add to Watchlist"));
            }

            // Name
            String displayName = stack.isEmpty() ? entry.itemId() : stack.getHoverName().getString();
            int maxNameW = Math.max(24, l.askX - (l.tableX + 38) - 6);
            graphics.drawString(font, Component.literal(MarketTheme.trimText(font, displayName, maxNameW)),
                    l.tableX + 38, currentY + 7, isSelected ? MarketTheme.TEXT_GOLD : MarketTheme.TEXT_PRIMARY, false);

            // Ask / Bid
            String sellText = entry.lowestSell() > 0 ? CurrencyUtils.format(entry.lowestSell()) : "§8--";
            String buyText = entry.highestBuy() > 0 ? CurrencyUtils.format(entry.highestBuy()) : "§8--";
            graphics.drawString(font, Component.literal(MarketTheme.trimText(font, sellText, 68)), l.askX, currentY + 7, MarketTheme.TEXT_PRIMARY, false);
            graphics.drawString(font, Component.literal(MarketTheme.trimText(font, buyText, 66)), l.bidX, currentY + 7, MarketTheme.TEXT_PRIMARY, false);

            // Supply / Demand
            if (l.showSupplyCol) {
                String supStr = entry.supply() > 0 ? "§a" + MarketTheme.formatCompact(entry.supply()) : "§80";
                String demStr = entry.demand() > 0 ? "§e" + MarketTheme.formatCompact(entry.demand()) : "§80";
                graphics.drawString(font, Component.literal(supStr + "§7/" + demStr), l.supplyX, currentY + 7, MarketTheme.TEXT_SECONDARY, false);
                if (MarketTheme.isInside(mouseX, mouseY, l.supplyX - 2, currentY, 52, 21)) {
                    host.setHoveredTooltip(Component.literal(String.format("§aSupply: %,d units\n§eDemand: %,d units", entry.supply(), entry.demand())));
                }
            }

            // Trade Button
            int tradeBtnY = currentY + 2;
            boolean btnHov = MarketTheme.isInside(mouseX, mouseY, l.tradeBtnX, tradeBtnY, l.tradeBtnW, 17);
            MarketTheme.drawBevelButton(graphics, font, l.tradeBtnX, tradeBtnY, l.tradeBtnW, 17,
                    "Trade", MarketTheme.BTN_PRIMARY, MarketTheme.BTN_PRIMARY_HOVER, MarketTheme.PANEL_BORDER_GOLD,
                    0xFFFFFFFF, btnHov, true);
        }

        // Scrollbar
        MarketTheme.drawScrollbar(graphics, l.tableX + l.tableW - 4, l.tableY + 18, l.tableH - 20, l.visibleRows, entries.size(), scrollOffset);

        // Empty State
        if (entries.isEmpty()) {
            int cardH = 54;
            int cardW = Math.min(300, l.tableW - 32);
            int cardX = l.tableX + (l.tableW - cardW) / 2;
            int cardY = l.tableY + (l.tableH - cardH) / 2;
            MarketTheme.drawMedievalCard(graphics, cardX, cardY, cardW, cardH, 0xD017151B);

            if (host.getCurrentMainCategory() == MainCategory.FAVORITES) {
                graphics.drawCenteredString(font, Component.literal("§6★ WATCHLIST IS EMPTY ★"), cardX + cardW / 2, cardY + 12, MarketTheme.TEXT_GOLD);
                graphics.drawCenteredString(font, Component.literal("§7Click §6☆ §7next to any item to track it here."), cardX + cardW / 2, cardY + 28, MarketTheme.TEXT_SECONDARY);
            } else {
                graphics.drawCenteredString(font, Component.literal("§eNo matching goods found"), cardX + cardW / 2, cardY + 10, MarketTheme.TEXT_GOLD);
                graphics.drawCenteredString(font, Component.literal("§7Try clearing filters or toggling 'All Goods'."), cardX + cardW / 2, cardY + 24, MarketTheme.TEXT_SECONDARY);
                boolean resetHov = MarketTheme.isInside(mouseX, mouseY, cardX + cardW / 2 - 48, cardY + 36, 96, 13);
                MarketTheme.drawBevelButton(graphics, font, cardX + cardW / 2 - 48, cardY + 36, 96, 13,
                        "Reset Filters", MarketTheme.BTN_DEFAULT, MarketTheme.BTN_DEFAULT_HOVER, MarketTheme.PANEL_BORDER_GOLD,
                        MarketTheme.TEXT_GOLD, resetHov, true);
            }
        }

        // 5. Pagination Bar
        graphics.fill(l.tableX, l.pagY, l.tableX + l.tableW, l.pagY + 14, MarketTheme.PANEL_HEADER_BG);
        graphics.fill(l.tableX, l.pagY, l.tableX + l.tableW, l.pagY + 1, MarketTheme.PANEL_BORDER);

        int page = host.getCatalogPage();
        int totalMatches = host.getCatalogTotalMatches();
        int totalPages = Math.max(1, (totalMatches + 49) / 50);

        boolean canPrev = page > 0;
        boolean prevHov = canPrev && MarketTheme.isInside(mouseX, mouseY, l.tableX + 2, l.pagY + 1, 44, 12);
        MarketTheme.drawBevelButton(graphics, font, l.tableX + 2, l.pagY + 1, 44, 12,
                "◀ Prev", MarketTheme.BTN_DEFAULT, MarketTheme.BTN_DEFAULT_HOVER, MarketTheme.BTN_DEFAULT_BORDER,
                MarketTheme.TEXT_GOLD, prevHov, canPrev);

        String pageStr = String.format("§6Page %d / %d §7(%,d items)", page + 1, totalPages, totalMatches);
        graphics.drawCenteredString(font, Component.literal(pageStr), l.tableX + (l.tableW / 2), l.pagY + 3, MarketTheme.TEXT_PRIMARY);

        boolean canNext = (page + 1) < totalPages;
        boolean nextHov = canNext && MarketTheme.isInside(mouseX, mouseY, l.tableX + l.tableW - 46, l.pagY + 1, 44, 12);
        MarketTheme.drawBevelButton(graphics, font, l.tableX + l.tableW - 46, l.pagY + 1, 44, 12,
                "Next ▶", MarketTheme.BTN_DEFAULT, MarketTheme.BTN_DEFAULT_HOVER, MarketTheme.BTN_DEFAULT_BORDER,
                MarketTheme.TEXT_GOLD, nextHov, canNext);
    }

    public boolean mouseScrolled(MarketplaceScreen host, Font font, double mouseX, double mouseY, double scrollY) {
        Layout l = computeLayout(host, font);
        if (MarketTheme.isInside(mouseX, mouseY, l.tableX, l.tableY, l.tableW, l.tableH)) {
            int maxOffset = Math.max(0, host.getCatalogEntries().size() - l.visibleRows);
            int curr = host.getCatalogScrollOffset();
            if (scrollY > 0) host.setCatalogScrollOffset(Math.max(0, curr - 1));
            else if (scrollY < 0) host.setCatalogScrollOffset(Math.min(maxOffset, curr + 1));
            return true;
        }
        return false;
    }

    public boolean mouseClicked(MarketplaceScreen host, Font font, double mouseX, double mouseY, int button) {
        if (button != 0) return false;
        CategoryRail rail = host.getCategoryRail();
        if (rail != null && rail.mouseClicked(mouseX, mouseY, button)) return true;

        Layout l = computeLayout(host, font);

        if (l.hasClear && MarketTheme.isInside(mouseX, mouseY, l.clearBtnX, l.searchY + 1, 12, 12)) {
            EditBox searchBox = host.getSearchBox();
            if (searchBox != null) {
                searchBox.setValue("");
                host.setCatalogPage(0);
                host.setCatalogScrollOffset(0);
                host.refreshCatalog();
            }
            return true;
        }

        EditBox searchBox = host.getSearchBox();
        if (searchBox != null && MarketTheme.isInside(mouseX, mouseY, l.searchX, l.searchY, l.searchW, 14)) {
            searchBox.setFocused(true);
            host.setFocused(searchBox);
            return searchBox.mouseClicked(mouseX, mouseY, button);
        } else if (searchBox != null) {
            searchBox.setFocused(false);
        }

        if (MarketTheme.isInside(mouseX, mouseY, l.activeToggleX, l.filterRowY, l.activeToggleW, 14)) {
            host.setActiveOnlyFilter(!host.isActiveOnlyFilter());
            host.setCatalogPage(0);
            host.setCatalogScrollOffset(0);
            host.refreshCatalog();
            playClick();
            return true;
        }

        if (MarketTheme.isInside(mouseX, mouseY, l.sortBtnX, l.filterRowY, l.sortBtnW, 14)) {
            host.setSortMode(host.getSortMode().next());
            host.setCatalogPage(0);
            host.setCatalogScrollOffset(0);
            host.refreshCatalog();
            playClick();
            return true;
        }

        // Sub-categories
        int pillX = l.leftX;
        int pillY = l.pillStartY;
        int pillRowH = 15;
        List<SubCategory> subs = CategoryDef.getSubCategories(host.getCurrentMainCategory());
        for (SubCategory sub : subs) {
            int btnW = font.width(sub.displayName) + 8;
            if (pillX + btnW > l.leftX + l.leftW && pillX > l.leftX) {
                pillX = l.leftX;
                pillY += pillRowH;
            }
            if (MarketTheme.isInside(mouseX, mouseY, pillX, pillY, btnW, 13)) {
                host.setCurrentSubCategory(sub);
                host.setCatalogPage(0);
                host.setCatalogScrollOffset(0);
                host.refreshCatalog();
                playClick();
                return true;
            }
            pillX += btnW + 2;
        }

        // Pagination
        int page = host.getCatalogPage();
        int totalPages = Math.max(1, (host.getCatalogTotalMatches() + 49) / 50);
        if (page > 0 && MarketTheme.isInside(mouseX, mouseY, l.tableX + 2, l.pagY + 1, 44, 12)) {
            host.setCatalogPage(page - 1);
            host.setCatalogScrollOffset(0);
            host.refreshCatalog();
            playClick();
            return true;
        }
        if ((page + 1) < totalPages && MarketTheme.isInside(mouseX, mouseY, l.tableX + l.tableW - 46, l.pagY + 1, 44, 12)) {
            host.setCatalogPage(page + 1);
            host.setCatalogScrollOffset(0);
            host.refreshCatalog();
            playClick();
            return true;
        }

        // Empty state reset filters button
        List<CatalogEntry> entries = host.getCatalogEntries();
        if (entries.isEmpty() && host.getCurrentMainCategory() != MainCategory.FAVORITES) {
            int cardH = 54;
            int cardW = Math.min(300, l.tableW - 32);
            int cardX = l.tableX + (l.tableW - cardW) / 2;
            int cardY = l.tableY + (l.tableH - cardH) / 2;
            if (MarketTheme.isInside(mouseX, mouseY, cardX + cardW / 2 - 48, cardY + 36, 96, 13)) {
                if (searchBox != null) searchBox.setValue("");
                host.setActiveOnlyFilter(false);
                host.setCurrentMainCategory(MainCategory.ALL);
                host.setCurrentSubCategory(SubCategory.ALL);
                if (rail != null) rail.setActiveCategory(MainCategory.ALL);
                host.setCatalogPage(0);
                host.setCatalogScrollOffset(0);
                host.refreshCatalog();
                playClick();
                return true;
            }
        }

        // Rows
        int rowY = l.tableY + 18;
        int scrollOffset = host.getCatalogScrollOffset();
        for (int i = 0; i < l.visibleRows; i++) {
            int index = scrollOffset + i;
            if (index >= entries.size()) break;
            CatalogEntry entry = entries.get(index);
            int currentY = rowY + (i * 22);

            int starX = l.tableX + 23;
            int starY = currentY + 3;
            if (MarketTheme.isInside(mouseX, mouseY, starX, starY, 13, 16)) {
                PacketDistributor.sendToServer(new ToggleFavoriteC2S(entry.itemId()));
                FavoritesClientState.toggleFavorite(entry.itemId());
                playClick();
                if (host.getCurrentMainCategory() == MainCategory.FAVORITES) {
                    host.refreshCatalog();
                }
                return true;
            }

            if (MarketTheme.isInside(mouseX, mouseY, l.tableX, currentY, l.tableW - 6, 21)) {
                playClick();
                host.openTradeDialogForCatalog(entry);
                return true;
            }
        }

        return false;
    }

    private static void playClick() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }
}
