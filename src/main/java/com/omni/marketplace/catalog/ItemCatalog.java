package com.omni.marketplace.catalog;

import com.omni.marketplace.catalog.CategoryDef.ItemClassification;
import com.omni.marketplace.catalog.CategoryDef.MainCategory;
import com.omni.marketplace.catalog.CategoryDef.SubCategory;
import com.omni.marketplace.db.DatabaseManager;
import com.omni.marketplace.network.MarketPackets.CatalogEntry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.*;

public class ItemCatalog {

    public record SearchResult(List<CatalogEntry> entries, int totalMatches) {}

    public static List<CatalogEntry> searchItems(String query, String categoryStr, String subCategoryStr, int page, int pageSize) {
        return searchItems(null, query, categoryStr, subCategoryStr, page, pageSize);
    }

    public static List<CatalogEntry> searchItems(UUID playerUuid, String query, String categoryStr, String subCategoryStr, int page, int pageSize) {
        return searchCatalog(playerUuid, query, categoryStr, subCategoryStr, "activity", false, page, pageSize).entries();
    }

    public static SearchResult searchCatalog(UUID playerUuid, String query, String categoryStr, String subCategoryStr,
                                             String sortBy, boolean activeOnly, int page, int pageSize) {
        String cleanQuery = (query == null) ? "" : query.trim().toLowerCase();
        String cleanSort = (sortBy == null) ? "activity" : sortBy.trim().toLowerCase();

        MainCategory selectedMain = MainCategory.ALL;
        if (categoryStr != null && !categoryStr.isBlank()) {
            try {
                selectedMain = MainCategory.valueOf(categoryStr.toUpperCase());
            } catch (Exception ignored) {}
        }

        SubCategory selectedSub = SubCategory.ALL;
        if (subCategoryStr != null && !subCategoryStr.isBlank()) {
            try {
                selectedSub = SubCategory.valueOf(subCategoryStr.toUpperCase());
            } catch (Exception ignored) {}
        }

        DatabaseManager db = DatabaseManager.getInstance();
        Map<String, DatabaseManager.ItemMarketStats> statsMap = db.getAllItemMarketStats();
        Set<String> discoveredItems = db.getDiscoveredItems();
        Set<String> favorites = (selectedMain == MainCategory.FAVORITES && playerUuid != null)
                ? db.getPlayerFavorites(playerUuid) : Collections.emptySet();

        List<ItemCandidate> matched = new ArrayList<>();

        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) continue;

            ResourceLocation loc = BuiltInRegistries.ITEM.getKey(item);
            String itemId = loc.toString();

            // Strictly filter out emerald currency items
            if (CategoryDef.isEmeraldCurrency(itemId)) continue;

            ItemClassification classification = CategoryDef.classify(item);

            // If item is endgame restricted (Netherite, Boss Relics), only show if discovered/listed by a player (unless favorited)
            if (classification.isEndgameRestricted() && selectedMain != MainCategory.FAVORITES) {
                boolean hasEverBeenListed = discoveredItems.contains(itemId) || statsMap.containsKey(itemId);
                if (!hasEverBeenListed) {
                    continue;
                }
            }

            // Category filter
            if (selectedMain == MainCategory.FAVORITES) {
                if (!favorites.contains(itemId)) {
                    continue;
                }
            } else if (selectedMain != MainCategory.ALL && classification.mainCategory() != selectedMain) {
                continue;
            }

            // SubCategory filter
            if (selectedSub != SubCategory.ALL && classification.subCategory() != selectedSub) {
                continue;
            }

            DatabaseManager.ItemMarketStats stats = statsMap.get(itemId);
            long lowestSell = stats != null ? stats.lowestSell() : 0L;
            long highestBuy = stats != null ? stats.highestBuy() : 0L;
            int supply = stats != null ? stats.supply() : 0;
            int demand = stats != null ? stats.demand() : 0;

            if (activeOnly && selectedMain != MainCategory.FAVORITES && supply <= 0 && demand <= 0) {
                continue;
            }

            String displayName = item.getDescription().getString();
            if (!cleanQuery.isEmpty()) {
                String lowerName = displayName.toLowerCase();
                String path = loc.getPath().toLowerCase();
                if (!lowerName.contains(cleanQuery) && !path.contains(cleanQuery) && !itemId.contains(cleanQuery)) {
                    continue;
                }
            }

            long suggestedPrice = PriceEngine.computeSuggestedPrice(lowestSell, highestBuy, item);

            matched.add(new ItemCandidate(itemId, displayName, item, lowestSell, highestBuy, suggestedPrice, supply, demand));
        }

        matched.sort((a, b) -> switch (cleanSort) {
            case "ask_asc" -> {
                boolean aHas = a.lowestSell > 0;
                boolean bHas = b.lowestSell > 0;
                if (aHas != bHas) yield aHas ? -1 : 1;
                if (aHas && a.lowestSell != b.lowestSell) yield Long.compare(a.lowestSell, b.lowestSell);
                yield a.displayName.compareToIgnoreCase(b.displayName);
            }
            case "ask_desc" -> {
                boolean aHas = a.lowestSell > 0;
                boolean bHas = b.lowestSell > 0;
                if (aHas != bHas) yield aHas ? -1 : 1;
                if (aHas && a.lowestSell != b.lowestSell) yield Long.compare(b.lowestSell, a.lowestSell);
                yield a.displayName.compareToIgnoreCase(b.displayName);
            }
            case "bid_desc" -> {
                boolean aHas = a.highestBuy > 0;
                boolean bHas = b.highestBuy > 0;
                if (aHas != bHas) yield aHas ? -1 : 1;
                if (aHas && a.highestBuy != b.highestBuy) yield Long.compare(b.highestBuy, a.highestBuy);
                yield a.displayName.compareToIgnoreCase(b.displayName);
            }
            case "supply_desc" -> {
                if (a.supply != b.supply) yield Integer.compare(b.supply, a.supply);
                if (a.demand != b.demand) yield Integer.compare(b.demand, a.demand);
                yield a.displayName.compareToIgnoreCase(b.displayName);
            }
            case "name_asc" -> a.displayName.compareToIgnoreCase(b.displayName);
            default -> {
                int activityA = (a.supply > 0 || a.demand > 0) ? 1 : 0;
                int activityB = (b.supply > 0 || b.demand > 0) ? 1 : 0;
                if (activityA != activityB) yield Integer.compare(activityB, activityA);
                int totalVolumeA = a.supply + a.demand;
                int totalVolumeB = b.supply + b.demand;
                if (totalVolumeA != totalVolumeB) yield Integer.compare(totalVolumeB, totalVolumeA);
                yield a.itemId.compareTo(b.itemId);
            }
        });

        int totalMatches = matched.size();
        int safePageSize = Math.max(1, pageSize);
        int offset = Math.max(0, page * safePageSize);
        if (offset >= totalMatches) {
            return new SearchResult(Collections.emptyList(), totalMatches);
        }

        int toIndex = Math.min(offset + safePageSize, totalMatches);
        List<ItemCandidate> paged = matched.subList(offset, toIndex);

        List<CatalogEntry> result = new ArrayList<>(paged.size());
        for (ItemCandidate c : paged) {
            result.add(new CatalogEntry(
                    c.itemId,
                    "",
                    c.lowestSell,
                    c.highestBuy,
                    c.suggestedPrice,
                    c.supply,
                    c.demand
            ));
        }

        return new SearchResult(result, totalMatches);
    }

    private record ItemCandidate(
            String itemId,
            String displayName,
            Item item,
            long lowestSell,
            long highestBuy,
            long suggestedPrice,
            int supply,
            int demand
    ) {}
}
