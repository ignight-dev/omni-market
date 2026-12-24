package com.omni.marketplace.network;

import com.omni.marketplace.catalog.CategoryDef;
import com.omni.marketplace.catalog.ItemCatalog;
import com.omni.marketplace.db.DatabaseManager;
import com.omni.marketplace.db.model.MarketModels.*;
import com.omni.marketplace.entity.MerchantMasterEntity;
import com.omni.marketplace.entity.TradingPostMerchantEntity;
import com.omni.marketplace.network.MarketPackets.*;
import com.omni.marketplace.registry.ModRegistry;
import com.omni.marketplace.util.CurrencyUtils;
import com.omni.marketplace.util.EmeraldHelper;
import com.omni.marketplace.util.ItemSerializer;
import com.omni.marketplace.util.LicenseHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public class ServerPayloadHandler {

    private static boolean hasMerchantAccess(ServerPlayer player) {
        if (player == null) return false;
        if (player.hasPermissions(2)) return true;
        return !player.level().getEntitiesOfClass(
                TradingPostMerchantEntity.class,
                player.getBoundingBox().inflate(8.0D)
        ).isEmpty();
    }

    private static boolean hasMasterAccess(ServerPlayer player) {
        if (player == null) return false;
        if (player.hasPermissions(2)) return true;
        return !player.level().getEntitiesOfClass(
                MerchantMasterEntity.class,
                player.getBoundingBox().inflate(8.0D)
        ).isEmpty();
    }

    private static void sendFeedback(ServerPlayer player, boolean success, String message) {
        PacketDistributor.sendToPlayer(player, new MarketFeedbackS2C(success, message));
        player.sendSystemMessage(Component.literal(success ? message : (message.startsWith("§") ? message : "§c" + message)));
    }

    private static int countMatchingStacks(Inventory inv, ItemStack template) {
        int total = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, template)) {
                total += s.getCount();
            }
        }
        return total;
    }

    private static void consumeMatchingStacks(ServerPlayer player, int preferredSlot, ItemStack template, int count) {
        Inventory inv = player.getInventory();
        int remaining = count;

        if (preferredSlot >= 0 && preferredSlot < inv.getContainerSize()) {
            ItemStack s = inv.getItem(preferredSlot);
            if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, template)) {
                int take = Math.min(s.getCount(), remaining);
                s.shrink(take);
                remaining -= take;
                if (s.isEmpty()) inv.setItem(preferredSlot, ItemStack.EMPTY);
            }
        }

        for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
            if (i == preferredSlot) continue;
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, template)) {
                int take = Math.min(s.getCount(), remaining);
                s.shrink(take);
                remaining -= take;
                if (s.isEmpty()) inv.setItem(i, ItemStack.EMPTY);
            }
        }
        player.containerMenu.broadcastChanges();
    }

    public static void handleRequestCatalog(RequestCatalogC2S payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!hasMerchantAccess(player)) return;
            int limit = 50;
            int safePage = Math.max(0, payload.page());
            ItemCatalog.SearchResult res = ItemCatalog.searchCatalog(
                    player.getUUID(),
                    payload.query(),
                    payload.category(),
                    payload.subCategory(),
                    payload.sortBy(),
                    payload.activeOnly(),
                    safePage,
                    limit
            );
            PacketDistributor.sendToPlayer(player, new SyncCatalogS2C(res.entries(), res.totalMatches(), safePage));
        });
    }

    public static void handleCreateListing(CreateListingC2S payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!hasMerchantAccess(player)) {
                sendFeedback(player, false, "Stand near a Trading Post Merchant to list items.");
                return;
            }
            if (!LicenseHelper.hasLicense(player)) {
                sendFeedback(player, false, "Access Denied: Merchant's License required to sell! Visit the Grand Merchant Master.");
                return;
            }
            if (payload.count() <= 0 || payload.count() > 64000 || payload.unitPrice() <= 0 || payload.unitPrice() > 1_000_000_000L) {
                sendFeedback(player, false, "Invalid price or quantity.");
                return;
            }

            int slot = payload.inventorySlot();
            if (slot < 0 || slot >= player.getInventory().getContainerSize()) return;

            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty()) {
                sendFeedback(player, false, "Item not found in inventory.");
                return;
            }

            if (CategoryDef.isEmeraldCurrency(stack.getItem())) {
                sendFeedback(player, false, "Emeralds cannot be listed on the market. Use Coin Exchange.");
                return;
            }

            if (stack.is(ModRegistry.MERCHANTS_LICENSE.get())) {
                sendFeedback(player, false, "The Imperial Merchant License is soulbound and cannot be listed!");
                return;
            }

            int availableTotal = countMatchingStacks(player.getInventory(), stack);
            if (availableTotal < payload.count()) {
                sendFeedback(player, false, "Not enough matching items in your bag (Have " + availableTotal + ").");
                return;
            }

            long listingFee = CurrencyUtils.calculateListingFee(payload.unitPrice(), payload.count());
            DatabaseManager db = DatabaseManager.getInstance();
            AccountSummary acc = db.getOrCreateAccount(player.getUUID(), player.getScoreboardName());
            if (acc.copperBalance() < listingFee) {
                sendFeedback(player, false, "Insufficient purse funds for 5% listing fee (" + CurrencyUtils.format(listingFee) + "§c).");
                return;
            }

            ItemStack template = stack.copy();
            ResourceLocation itemLoc = BuiltInRegistries.ITEM.getKey(stack.getItem());
            String itemId = itemLoc.toString();
            String itemNbt = ItemSerializer.serialize(stack, player.level().registryAccess());

            DatabaseManager.ListingResult result = db.createSellListing(
                    player.getUUID(),
                    player.getScoreboardName(),
                    itemId,
                    itemNbt,
                    payload.unitPrice(),
                    payload.count()
            );

            if (result.success()) {
                consumeMatchingStacks(player, slot, template, payload.count());
                sendFeedback(player, true, "§a" + result.message());
            } else {
                sendFeedback(player, false, result.message());
            }

            syncAccountAndCatalog(player);
            sendOrderBook(player, itemId);
            sendTransactions(player);
        });
    }

    public static void handleCreateBuyOrder(CreateBuyOrderC2S payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!hasMerchantAccess(player)) {
                sendFeedback(player, false, "Stand near a Trading Post Merchant to place buy orders.");
                return;
            }
            if (payload.count() <= 0 || payload.count() > 64000 || payload.unitPrice() <= 0 || payload.unitPrice() > 1_000_000_000L) {
                sendFeedback(player, false, "Invalid price or quantity.");
                return;
            }

            if (payload.itemId().equals("omni_marketplace:merchants_license") || CategoryDef.isEmeraldCurrency(payload.itemId())) {
                sendFeedback(player, false, "This item is non-transferable and cannot be traded on the open market!");
                return;
            }

            DatabaseManager db = DatabaseManager.getInstance();
            DatabaseManager.ListingResult result = db.createBuyOrder(
                    player.getUUID(),
                    player.getScoreboardName(),
                    payload.itemId(),
                    payload.itemNbt(),
                    payload.unitPrice(),
                    payload.count()
            );

            sendFeedback(player, result.success(), result.success() ? "§a" + result.message() : result.message());
            syncAccountAndCatalog(player);
            sendOrderBook(player, payload.itemId());
            sendTransactions(player);
        });
    }

    public static void handleInstantBuy(InstantBuyC2S payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!hasMerchantAccess(player)) {
                sendFeedback(player, false, "Stand near a Trading Post Merchant to buy items.");
                return;
            }
            if (payload.count() <= 0 || payload.count() > 64000) {
                sendFeedback(player, false, "Invalid quantity.");
                return;
            }

            DatabaseManager db = DatabaseManager.getInstance();
            DatabaseManager.ListingResult result;
            if (payload.listingId() > 0) {
                result = db.instantBuyFromListing(player.getUUID(), player.getScoreboardName(), payload.listingId(), payload.count());
            } else {
                result = db.instantBuyByItem(player.getUUID(), player.getScoreboardName(), payload.itemId(), payload.count());
            }

            sendFeedback(player, result.success(), result.success() ? "§a" + result.message() : result.message());
            syncAccountAndCatalog(player);
            sendOrderBook(player, payload.itemId());
            sendTransactions(player);
        });
    }

    public static void handleInstantSell(InstantSellC2S payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!hasMerchantAccess(player)) {
                sendFeedback(player, false, "Stand near a Trading Post Merchant to sell items.");
                return;
            }
            if (!LicenseHelper.hasLicense(player)) {
                sendFeedback(player, false, "Access Denied: Merchant's License required to sell! Visit the Grand Merchant Master.");
                return;
            }
            if (payload.count() <= 0 || payload.count() > 64000) {
                sendFeedback(player, false, "Invalid quantity.");
                return;
            }

            int slot = payload.inventorySlot();
            if (slot < 0 || slot >= player.getInventory().getContainerSize()) return;

            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty()) {
                sendFeedback(player, false, "Item not found in inventory.");
                return;
            }

            if (CategoryDef.isEmeraldCurrency(stack.getItem())) {
                sendFeedback(player, false, "Emeralds cannot be traded on the open market.");
                return;
            }

            if (stack.is(ModRegistry.MERCHANTS_LICENSE.get())) {
                sendFeedback(player, false, "The Imperial Merchant License is soulbound and cannot be sold!");
                return;
            }

            if (stack.isDamaged()) {
                sendFeedback(player, false, "Damaged gear cannot be instant-sold to generic buy orders. Place a custom listing instead.");
                return;
            }

            int availableTotal = countMatchingStacks(player.getInventory(), stack);
            if (availableTotal < payload.count()) {
                sendFeedback(player, false, "Not enough matching items in your bag (Have " + availableTotal + ").");
                return;
            }

            ItemStack template = stack.copy();
            String itemNbt = ItemSerializer.serialize(stack, player.level().registryAccess());
            ResourceLocation itemLoc = BuiltInRegistries.ITEM.getKey(stack.getItem());
            String itemId = itemLoc.toString();

            DatabaseManager db = DatabaseManager.getInstance();
            DatabaseManager.ListingResult result;
            if (payload.buyOrderId() > 0) {
                result = db.instantSellToBuyOrder(
                        player.getUUID(),
                        player.getScoreboardName(),
                        payload.buyOrderId(),
                        payload.count(),
                        itemId,
                        itemNbt
                );
            } else {
                result = db.instantSellByItem(
                        player.getUUID(),
                        player.getScoreboardName(),
                        itemId,
                        payload.count(),
                        itemNbt
                );
            }

            if (result.success()) {
                int actuallySold = payload.count() - result.remainingQuantity();
                if (actuallySold > 0) {
                    consumeMatchingStacks(player, slot, template, actuallySold);
                }
                sendFeedback(player, true, "§a" + result.message());
            } else {
                sendFeedback(player, false, result.message());
            }

            syncAccountAndCatalog(player);
            sendOrderBook(player, itemId);
            sendTransactions(player);
        });
    }

    public static void handleCancelOrder(CancelOrderC2S payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!hasMerchantAccess(player)) {
                sendFeedback(player, false, "Stand near a Trading Post Merchant to cancel orders.");
                return;
            }
            DatabaseManager db = DatabaseManager.getInstance();
            boolean success = payload.isBuyOrder()
                    ? db.cancelBuyOrder(player.getUUID(), payload.orderId())
                    : db.cancelListing(player.getUUID(), payload.orderId());

            if (success) {
                sendFeedback(player, true, "§eOrder cancelled. Remaining escrow returned to your Collection Vault.");
            } else {
                sendFeedback(player, false, "Failed to cancel order or order already fulfilled.");
            }
            syncAccountAndCatalog(player);
            sendTransactions(player);
        });
    }

    public static void handleClaimVault(ClaimVaultC2S payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!hasMerchantAccess(player)) {
                sendFeedback(player, false, "Stand near a Trading Post Merchant to claim your Collection Vault.");
                return;
            }
            DatabaseManager db = DatabaseManager.getInstance();
            DatabaseManager.VaultClaimResult claimResult = db.claimAllVault(player, player.level().registryAccess());

            if (claimResult.itemsClaimed() > 0 || claimResult.coinsClaimed() > 0) {
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 1.2F);
                String msg = String.format("§aClaimed %d item(s) and %s§a from your Collection Vault!",
                        claimResult.itemsClaimed(), CurrencyUtils.format(claimResult.coinsClaimed()));
                sendFeedback(player, true, msg);
            } else if (!claimResult.inventoryFull()) {
                sendFeedback(player, false, "§7Your Collection Vault is empty.");
            }

            if (claimResult.inventoryFull()) {
                sendFeedback(player, false, "Inventory full! " + claimResult.itemsRemaining() + " item(s) remain safely in your Collection Vault.");
            }
            syncAccountAndCatalog(player);
            sendTransactions(player);
        });
    }

    public static void handleCurrencyExchange(CurrencyExchangeC2S payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!hasMerchantAccess(player)) {
                sendFeedback(player, false, "Stand near a Trading Post Merchant to use the Coin Exchange.");
                return;
            }
            DatabaseManager db = DatabaseManager.getInstance();

            switch (payload.action()) {
                case 0 -> { // Deposit 1 Emerald (+100c)
                    if (EmeraldHelper.consumeEmeralds(player, 1)) {
                        db.depositCopper(player.getUUID(), CurrencyUtils.COPPER_PER_EMERALD);
                        sendFeedback(player, true, "§aDeposited 1 Emerald (+1s) into market purse.");
                    } else {
                        sendFeedback(player, false, "You don't have an Emerald to deposit!");
                    }
                }
                case 1 -> { // Deposit 1 Emerald Block (+900c)
                    if (EmeraldHelper.consumeEmeralds(player, 9)) {
                        db.depositCopper(player.getUUID(), CurrencyUtils.COPPER_PER_EMERALD_BLOCK);
                        sendFeedback(player, true, "§aDeposited 1 Emerald Block value (+9s) into market purse.");
                    } else {
                        sendFeedback(player, false, "You need 9 Emeralds to deposit a Block value!");
                    }
                }
                case 2 -> { // Withdraw 1 Emerald (-100c)
                    if (!EmeraldHelper.canAcceptEmeralds(player, 1)) {
                        sendFeedback(player, false, "Pocket pouch is full (999/999)! Deposit into Bank Vault.");
                        break;
                    }
                    if (db.withdrawCopper(player.getUUID(), CurrencyUtils.COPPER_PER_EMERALD)) {
                        EmeraldHelper.addPocketEmeralds(player, 1);
                        sendFeedback(player, true, "§aWithdrew 1 Emerald (-1s) into pocket pouch.");
                    } else {
                        sendFeedback(player, false, "Insufficient purse funds (Requires 1s / 100c)!");
                    }
                }
                case 3 -> { // Withdraw 1 Emerald Block (-900c)
                    if (!EmeraldHelper.canAcceptEmeralds(player, 9)) {
                        sendFeedback(player, false, "Pocket pouch cannot fit 9 more Emeralds (Limit: 999)!");
                        break;
                    }
                    if (db.withdrawCopper(player.getUUID(), CurrencyUtils.COPPER_PER_EMERALD_BLOCK)) {
                        EmeraldHelper.addPocketEmeralds(player, 9);
                        sendFeedback(player, true, "§aWithdrew 9 Emeralds (-9s) into pocket pouch.");
                    } else {
                        sendFeedback(player, false, "Insufficient purse funds (Requires 9s / 900c)!");
                    }
                }
                case 4 -> { // Deposit ALL Emeralds (Pocket + Inventory)
                    int total = EmeraldHelper.getTotalEmeralds(player);
                    if (total > 0 && EmeraldHelper.consumeEmeralds(player, total)) {
                        long copper = total * CurrencyUtils.COPPER_PER_EMERALD;
                        db.depositCopper(player.getUUID(), copper);
                        sendFeedback(player, true, "§aDeposited all " + total + " Emeralds (+" + CurrencyUtils.format(copper) + "§a) into purse!");
                    } else {
                        sendFeedback(player, false, "You don't have any emeralds in your pocket or bag to deposit!");
                    }
                }
                case 5 -> { // Deposit 64 Emeralds (+6400c)
                    if (EmeraldHelper.consumeEmeralds(player, 64)) {
                        long copper = 64L * CurrencyUtils.COPPER_PER_EMERALD;
                        db.depositCopper(player.getUUID(), copper);
                        sendFeedback(player, true, "§aDeposited 64 Emeralds (+64s) into market purse.");
                    } else {
                        sendFeedback(player, false, "You need at least 64 Emeralds across pocket and bag!");
                    }
                }
                case 6 -> { // Withdraw 64 Emeralds (-6400c)
                    if (!EmeraldHelper.canAcceptEmeralds(player, 64)) {
                        sendFeedback(player, false, "Pocket pouch cannot fit 64 more Emeralds (Limit: 999)!");
                        break;
                    }
                    long cost = CurrencyUtils.COPPER_PER_EMERALD * 64L;
                    if (db.withdrawCopper(player.getUUID(), cost)) {
                        EmeraldHelper.addPocketEmeralds(player, 64);
                        sendFeedback(player, true, "§aWithdrew 64 Emeralds (-64s) into pocket pouch.");
                    } else {
                        sendFeedback(player, false, "Insufficient purse funds (Requires 64s)!");
                    }
                }
                case 7 -> { // Fill Pocket Pouch up to 999
                    int pocket = EmeraldHelper.getPocketEmeralds(player);
                    int space = EmeraldHelper.MAX_EMERALD_CAPACITY - pocket;
                    if (space <= 0) {
                        sendFeedback(player, false, "Pocket pouch is already full (999/999)!");
                        break;
                    }
                    AccountSummary acc = db.getOrCreateAccount(player.getUUID(), player.getScoreboardName());
                    int affordable = (int) Math.min(space, acc.copperBalance() / CurrencyUtils.COPPER_PER_EMERALD);
                    if (affordable <= 0) {
                        sendFeedback(player, false, "Insufficient purse funds (Need at least 1s per Emerald)!");
                        break;
                    }
                    long cost = affordable * CurrencyUtils.COPPER_PER_EMERALD;
                    if (db.withdrawCopper(player.getUUID(), cost)) {
                        EmeraldHelper.addPocketEmeralds(player, affordable);
                        sendFeedback(player, true, "§aWithdrew " + affordable + " Emeralds (-" + CurrencyUtils.format(cost) + "§a) to fill pocket pouch!");
                    }
                }
            }
            EmeraldHelper.syncEmeralds(player);
            syncAccountAndCatalog(player);
        });
    }

    public static void handleRequestItemDetails(RequestItemDetailsC2S payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!hasMerchantAccess(player)) return;
            sendOrderBook(player, payload.itemId());
        });
    }

    public static void sendOrderBook(ServerPlayer player, String itemId) {
        if (itemId == null || itemId.isBlank()) return;
        DatabaseManager db = DatabaseManager.getInstance();

        List<ListingRecord> listings = db.getListingsForItem(itemId);
        List<BuyOrderRecord> buyOrders = db.getBuyOrdersForItem(itemId);

        List<OrderEntry> asks = new ArrayList<>();
        for (ListingRecord l : listings) {
            asks.add(new OrderEntry(l.id(), l.sellerName(), l.itemId(), l.itemNbt() != null ? l.itemNbt() : "", l.priceCopper(), l.quantity(), l.createdAt()));
        }

        List<OrderEntry> bids = new ArrayList<>();
        for (BuyOrderRecord b : buyOrders) {
            bids.add(new OrderEntry(b.id(), b.buyerName(), b.itemId(), b.itemNbt() != null ? b.itemNbt() : "", b.priceCopper(), b.quantity(), b.createdAt()));
        }

        PacketDistributor.sendToPlayer(player, new SyncOrderBookS2C(itemId, asks, bids, db.getItemAnalytics(itemId)));
    }

    public static void handleToggleFavorite(ToggleFavoriteC2S payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!hasMerchantAccess(player)) return;
            DatabaseManager db = DatabaseManager.getInstance();
            boolean added = db.togglePlayerFavorite(player.getUUID(), payload.itemId());
            List<String> favs = new ArrayList<>(db.getPlayerFavorites(player.getUUID()));
            PacketDistributor.sendToPlayer(player, new SyncFavoritesS2C(favs));
            player.displayClientMessage(Component.literal(added ? "§6★ Added to Watchlist" : "§7☆ Removed from Watchlist"), true);
        });
    }

    public static void handleRequestTransactions(RequestTransactionsC2S payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!hasMerchantAccess(player)) return;
            sendTransactions(player);
        });
    }

    public static void sendTransactions(ServerPlayer player) {
        DatabaseManager db = DatabaseManager.getInstance();
        List<ListingRecord> listings = db.getPlayerListings(player.getUUID());
        List<BuyOrderRecord> buyOrders = db.getPlayerBuyOrders(player.getUUID());
        List<VaultItemRecord> vault = db.getVaultItems(player.getUUID());
        List<TradeHistoryRecord> history = db.getPlayerTradeHistory(player.getUUID(), 50);

        List<OrderEntry> asks = new ArrayList<>(listings.size());
        for (ListingRecord l : listings) {
            asks.add(new OrderEntry(l.id(), l.sellerName(), l.itemId(), l.itemNbt() != null ? l.itemNbt() : "", l.priceCopper(), l.quantity(), l.createdAt()));
        }

        List<OrderEntry> bids = new ArrayList<>(buyOrders.size());
        for (BuyOrderRecord b : buyOrders) {
            bids.add(new OrderEntry(b.id(), b.buyerName(), b.itemId(), b.itemNbt() != null ? b.itemNbt() : "", b.priceCopper(), b.quantity(), b.createdAt()));
        }

        List<VaultEntry> vaultEntries = new ArrayList<>(vault.size());
        for (VaultItemRecord v : vault) {
            vaultEntries.add(new VaultEntry(v.id(), v.itemId(), v.itemNbt() != null ? v.itemNbt() : "", v.quantity(), v.source()));
        }

        List<TradeHistoryEntry> historyEntries = new ArrayList<>(history.size());
        for (TradeHistoryRecord h : history) {
            historyEntries.add(new TradeHistoryEntry(h.id(), h.itemId(), h.priceCopper(), h.quantity(), h.feeCopper(), h.isBuy(), h.counterpartyName(), h.timestamp() != null ? h.timestamp() : ""));
        }

        PacketDistributor.sendToPlayer(player, new SyncTransactionsS2C(asks, bids, vaultEntries, historyEntries));
    }

    public static void syncAccountAndCatalog(ServerPlayer player) {
        DatabaseManager db = DatabaseManager.getInstance();
        AccountSummary acc = db.getOrCreateAccount(player.getUUID(), player.getScoreboardName());
        boolean licensed = db.isPlayerLicensed(player.getUUID());
        PacketDistributor.sendToPlayer(player, new SyncAccountS2C(acc.copperBalance(), acc.vaultItemCount(), acc.vaultCopperAmount(), licensed));
        PacketDistributor.sendToPlayer(player, new SyncFavoritesS2C(new ArrayList<>(db.getPlayerFavorites(player.getUUID()))));
    }

    private static void givePlayerItem(ServerPlayer player, ItemStack stack) {
        boolean added = player.getInventory().add(stack);
        if (!added) {
            if (stack.is(ModRegistry.MERCHANTS_LICENSE.get())) {
                player.containerMenu.setCarried(stack);
                player.containerMenu.broadcastChanges();
                player.sendSystemMessage(Component.literal("§e[Imperial Registry] Your inventory was full! The soulbound license has been placed on your cursor."));
            } else {
                player.drop(stack, false);
            }
        }
    }

    public static void handleBuyMasterOffer(BuyMasterOfferC2S payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!hasMasterAccess(player)) {
                player.sendSystemMessage(Component.literal("§c[Merchant Master] Stand near the Grand Merchant Master to perform registry transactions."));
                return;
            }

            DatabaseManager db = DatabaseManager.getInstance();
            if (payload.offerId() == 1) { // Imperial Merchant License (576 Emeralds / 64 Blocks)
                if (db.isPlayerLicensed(player.getUUID())) {
                    player.sendSystemMessage(Component.literal("§e[Merchant Master] Your Imperial Merchant License is already permanently active!"));
                } else {
                    boolean hasUnconsumedDeed = false;
                    for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                        if (player.getInventory().getItem(i).is(ModRegistry.MERCHANTS_LICENSE.get())) {
                            hasUnconsumedDeed = true;
                            break;
                        }
                    }
                    if (hasUnconsumedDeed) {
                        player.sendSystemMessage(Component.literal("§e[Merchant Master] You already carry an unconsumed deed! Click 'Activate Deed' or right-click it in your hand."));
                    } else if (EmeraldHelper.consumeEmeralds(player, 576)) {
                        ItemStack license = com.omni.marketplace.item.MerchantsLicenseItem.createForPlayer(player);
                        givePlayerItem(player, license);
                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
                        player.sendSystemMessage(Component.literal("§6❖ [Grand Merchant Master] §aYou obtained an §6Imperial Merchant License§a deed! Click 'Activate Deed' or right-click it to activate."));
                    } else {
                        player.sendSystemMessage(Component.literal("§c[Merchant Master] You need 576 Emeralds (64 Blocks) across your pocket and bag!"));
                    }
                }
            } else if (payload.offerId() == 2) { // Trader's Dispatch Book (200 Emeralds)
                if (EmeraldHelper.consumeEmeralds(player, 200)) {
                    ItemStack book = new ItemStack(ModRegistry.MARKETPLACE_TRANSCEIVER.get());
                    givePlayerItem(player, book);
                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0F, 1.0F);
                    player.sendSystemMessage(Component.literal("§6❖ [Grand Merchant Master] §aPurchased a §eTrader's Dispatch Book§a for 200 Emeralds!"));
                } else {
                    player.sendSystemMessage(Component.literal("§c[Merchant Master] You need 200 Emeralds across your pocket and bag!"));
                }
            } else if (payload.offerId() == 3) { // Imperial Vault Expansion
                int currentRows = db.getBankRows(player.getUUID());
                if (currentRows >= 6) {
                    player.sendSystemMessage(Component.literal("§e[Merchant Master] Your Imperial Bank Vault is already at maximum capacity (6 Rows / 54 Slots)!"));
                } else {
                    int cost = switch (currentRows) {
                        case 2 -> 300;
                        case 3 -> 500;
                        case 4 -> 700;
                        case 5 -> 999;
                        default -> 999;
                    };

                    if (EmeraldHelper.consumeEmeralds(player, cost)) {
                        db.upgradeBankRows(player.getUUID(), player.getScoreboardName());
                        int newRows = db.getBankRows(player.getUUID());
                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 1.0F, 1.0F);
                        player.sendSystemMessage(Component.literal("§6❖ [Grand Merchant Master] §aVault upgraded to §e" + newRows + " Rows §a(" + (newRows * 9) + " Slots)!"));
                    } else {
                        player.sendSystemMessage(Component.literal("§c[Merchant Master] You need " + cost + " Emeralds across your pocket and bag!"));
                    }
                }
            } else if (payload.offerId() == 4) { // Activate held unconsumed Merchant License deed directly from GUI
                if (db.isPlayerLicensed(player.getUUID())) {
                    player.sendSystemMessage(Component.literal("§e[Imperial Registry] Your license is already active!"));
                } else {
                    boolean found = false;
                    for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                        ItemStack s = player.getInventory().getItem(i);
                        if (!s.isEmpty() && s.is(ModRegistry.MERCHANTS_LICENSE.get())) {
                            if (!player.getAbilities().instabuild) {
                                s.shrink(1);
                                if (s.isEmpty()) player.getInventory().setItem(i, ItemStack.EMPTY);
                            }
                            found = true;
                            break;
                        }
                    }
                    if (found) {
                        db.setPlayerLicensed(player.getUUID(), player.getScoreboardName(), true);
                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.2F);
                        if (player.level() instanceof ServerLevel sl) {
                            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(), 25, 0.4, 0.6, 0.4, 0.1);
                        }
                        player.inventoryMenu.broadcastFullState();
                        player.sendSystemMessage(Component.literal("§6❖ [Imperial Registry] §aImperial Merchant License permanently activated!"));
                    } else {
                        player.sendSystemMessage(Component.literal("§c[Imperial Registry] No unconsumed Merchant License deed found in your inventory."));
                    }
                }
            }

            syncAccountAndCatalog(player);
            int pocketEmeralds = EmeraldHelper.getPocketEmeralds(player);
            int bagEmeralds = EmeraldHelper.getRawEmeralds(player) + (EmeraldHelper.getEmeraldBlockItems(player) * 9);
            int vaultEmeralds = EmeraldHelper.getVaultEmeralds(player);
            boolean hasLicense = LicenseHelper.hasLicense(player);
            int bankRows = db.getBankRows(player.getUUID());
            PacketDistributor.sendToPlayer(player, new OpenMerchantMasterS2C(pocketEmeralds, bagEmeralds, vaultEmeralds, hasLicense, bankRows));
        });
    }

    public static void handleIncinerateItem(IncinerateCarriedItemC2S payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                if (player.containerMenu instanceof com.omni.marketplace.bank.BankMenu bankMenu && bankMenu.stillValid(player)) {
                    ItemStack carried = bankMenu.getCarried();
                    if (!carried.isEmpty()) {
                        if (carried.is(ModRegistry.MERCHANTS_LICENSE.get())) {
                            player.sendSystemMessage(Component.literal("§c[Vault Incinerator] The soulbound Merchant License cannot be destroyed!"));
                            return;
                        }
                        String itemName = carried.getHoverName().getString();
                        int count = carried.getCount();
                        bankMenu.setCarried(ItemStack.EMPTY);
                        player.containerMenu.broadcastChanges();
                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.LAVA_EXTINGUISH, SoundSource.PLAYERS, 0.9F, 1.2F);
                        player.sendSystemMessage(Component.literal("§c[Vault Incinerator] §e" + itemName + " x" + count + " §cwas permanently incinerated!"));
                    } else {
                        player.sendSystemMessage(Component.literal("§e[Vault Incinerator] §7Pick up an item with your cursor and click the Incinerator to destroy it."));
                    }
                }
            }
        });
    }

    public static void handleBankEmeraldAction(BankEmeraldActionC2S payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!(player.containerMenu instanceof com.omni.marketplace.bank.BankMenu bankMenu && bankMenu.stillValid(player))) {
                return;
            }
            DatabaseManager db = DatabaseManager.getInstance();

            // Check if carried item on cursor has emeralds or blocks
            ItemStack carried = bankMenu.getCarried();
            if (!carried.isEmpty()) {
                if (carried.is(Items.EMERALD)) {
                    int count = carried.getCount();
                    int dep = db.depositDirectToVault(player.getUUID(), count);
                    if (dep > 0) {
                        carried.shrink(dep);
                        if (carried.isEmpty()) bankMenu.setCarried(ItemStack.EMPTY);
                        player.containerMenu.broadcastChanges();
                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.2F);
                        player.sendSystemMessage(Component.literal("§6❖ [Imperial Vault] §aDeposited §e" + dep + " Emeralds §afrom cursor into Vault Reserve! (Total: §e" + String.format("%,d", db.getVaultEmeralds(player.getUUID())) + " §7/ §e9,999,999§7)"));
                        EmeraldHelper.syncEmeralds(player);
                        return;
                    }
                } else if (carried.is(Items.EMERALD_BLOCK)) {
                    int count = carried.getCount();
                    int depBlocks = db.depositDirectToVault(player.getUUID(), count * 9) / 9;
                    if (depBlocks > 0) {
                        carried.shrink(depBlocks);
                        if (carried.isEmpty()) bankMenu.setCarried(ItemStack.EMPTY);
                        player.containerMenu.broadcastChanges();
                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.2F);
                        player.sendSystemMessage(Component.literal("§6❖ [Imperial Vault] §aDeposited §e" + (depBlocks * 9) + " Emeralds §a(" + depBlocks + " Blocks) from cursor into Vault Reserve! (Total: §e" + String.format("%,d", db.getVaultEmeralds(player.getUUID())) + " §7/ §e9,999,999§7)"));
                        EmeraldHelper.syncEmeralds(player);
                        return;
                    }
                }
            }

            int currentPocket = EmeraldHelper.getPocketEmeralds(player);
            int currentVault = db.getVaultEmeralds(player.getUUID());

            switch (payload.action()) {
                case 0 -> { // Deposit ALL pocket emeralds AND excess inventory emeralds into vault (up to 9,999,999)
                    int totalDeposited = 0;

                    if (currentPocket > 0) {
                        totalDeposited += db.depositEmeraldsToVault(player.getUUID(), currentPocket);
                    }

                    int vaultSpace = 9_999_999 - db.getVaultEmeralds(player.getUUID());
                    if (vaultSpace > 0) {
                        int invAbsorbed = 0;
                        for (int i = 0; i < player.getInventory().getContainerSize() && vaultSpace > 0; i++) {
                            ItemStack s = player.getInventory().getItem(i);
                            if (s.isEmpty()) continue;
                            if (s.is(Items.EMERALD)) {
                                int take = Math.min(s.getCount(), vaultSpace);
                                s.shrink(take);
                                vaultSpace -= take;
                                invAbsorbed += take;
                                if (s.isEmpty()) player.getInventory().setItem(i, ItemStack.EMPTY);
                            } else if (s.is(Items.EMERALD_BLOCK)) {
                                int blocksToTake = Math.min(s.getCount(), vaultSpace / 9);
                                if (blocksToTake > 0) {
                                    s.shrink(blocksToTake);
                                    int val = blocksToTake * 9;
                                    vaultSpace -= val;
                                    invAbsorbed += val;
                                    if (s.isEmpty()) player.getInventory().setItem(i, ItemStack.EMPTY);
                                }
                            }
                        }
                        if (invAbsorbed > 0) {
                            db.depositDirectToVault(player.getUUID(), invAbsorbed);
                            totalDeposited += invAbsorbed;
                            player.containerMenu.broadcastChanges();
                        }
                    }

                    if (totalDeposited > 0) {
                        EmeraldHelper.syncEmeralds(player);
                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.2F);
                        player.sendSystemMessage(Component.literal("§6❖ [Imperial Vault] §aDeposited §e" + totalDeposited + " Emeralds §ainto Vault Reserve! §7(Vault Reserve: §e" + String.format("%,d", db.getVaultEmeralds(player.getUUID())) + " §7/ §e9,999,999§7)"));
                    } else if (db.getVaultEmeralds(player.getUUID()) >= 9_999_999) {
                        player.sendSystemMessage(Component.literal("§c[Imperial Vault] Vault reserve is full (9,999,999 / 9,999,999)!"));
                    } else {
                        player.sendSystemMessage(Component.literal("§e[Imperial Vault] You don't have any emeralds to deposit!"));
                    }
                }
                case 1 -> { // Withdraw up to 64 emeralds to pocket
                    int space = EmeraldHelper.MAX_EMERALD_CAPACITY - currentPocket;
                    if (space <= 0) {
                        player.sendSystemMessage(Component.literal("§c[Imperial Vault] Pocket pouch is already full (999/999)!"));
                        return;
                    }
                    if (currentVault <= 0) {
                        player.sendSystemMessage(Component.literal("§e[Imperial Vault] Vault emerald reserve is empty!"));
                        return;
                    }
                    int toWithdraw = Math.min(64, space);
                    int withdrawn = db.withdrawEmeraldsFromVault(player.getUUID(), toWithdraw);
                    if (withdrawn > 0) {
                        EmeraldHelper.syncEmeralds(player);
                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8F, 1.2F);
                        player.sendSystemMessage(Component.literal("§6❖ [Imperial Vault] §aWithdrew §e" + withdrawn + " Emeralds §ato Pocket Pouch! §7(Pocket: §a" + db.getPocketEmeralds(player.getUUID()) + " §7/ §e999§7)"));
                    }
                }
                case 2 -> { // Withdraw max to fill pocket (to 999)
                    int space = EmeraldHelper.MAX_EMERALD_CAPACITY - currentPocket;
                    if (space <= 0) {
                        player.sendSystemMessage(Component.literal("§c[Imperial Vault] Pocket pouch is already full (999/999)!"));
                        return;
                    }
                    if (currentVault <= 0) {
                        player.sendSystemMessage(Component.literal("§e[Imperial Vault] Vault emerald reserve is empty!"));
                        return;
                    }
                    int withdrawn = db.withdrawEmeraldsFromVault(player.getUUID(), space);
                    if (withdrawn > 0) {
                        EmeraldHelper.syncEmeralds(player);
                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8F, 1.2F);
                        player.sendSystemMessage(Component.literal("§6❖ [Imperial Vault] §aWithdrew §e" + withdrawn + " Emeralds §ato fill Pocket Pouch! §7(Pocket: §a" + db.getPocketEmeralds(player.getUUID()) + " §7/ §e999§7)"));
                    }
                }
            }
        });
    }

    public static void handleDropPocketEmerald(DropPocketEmeraldC2S payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            int count = Math.max(1, Math.min(64, payload.count()));
            int currentPocket = EmeraldHelper.getPocketEmeralds(player);
            if (currentPocket <= 0) {
                player.sendSystemMessage(Component.literal("§c[Emerald Pouch] You don't have any emeralds in your pocket pouch to drop!"));
                return;
            }

            int toDrop = Math.min(count, currentPocket);
            if (EmeraldHelper.consumeEmeralds(player, toDrop)) {
                ItemStack dropStack = new ItemStack(Items.EMERALD, toDrop);
                net.minecraft.world.entity.item.ItemEntity itemEntity = player.drop(dropStack, false, false);
                if (itemEntity != null) {
                    itemEntity.setPickUpDelay(40);
                    itemEntity.setThrower(player);
                }
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 1.4F);
                player.displayClientMessage(Component.literal("§6❖ [Emerald Pouch] §7Dropped §e" + toDrop + " Emerald(s) §7to the ground."), true);
                EmeraldHelper.syncEmeralds(player);
            }
        });
    }
}
