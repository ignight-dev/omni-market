package com.omni.marketplace.network;

import com.omni.marketplace.client.FavoritesClientState;
import com.omni.marketplace.client.screen.MarketplaceScreen;
import com.omni.marketplace.client.screen.MerchantMasterScreen;
import com.omni.marketplace.network.MarketPackets.*;
import com.omni.marketplace.util.EmeraldHelper;
import com.omni.marketplace.util.LicenseHelper;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class ClientPayloadHandler {

    public static void handleOpenMarketplace(OpenMarketplaceS2C payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            LicenseHelper.setClientLicensed(payload.isLicensed());
            Minecraft mc = Minecraft.getInstance();
            MarketplaceScreen screen = new MarketplaceScreen();
            screen.updateAccount(payload.balance(), payload.vaultCount(), payload.vaultCoins());
            mc.setScreen(screen);
        });
    }

    public static void handleOpenMerchantMaster(OpenMerchantMasterS2C payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            LicenseHelper.setClientLicensed(payload.hasLicense());
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof MerchantMasterScreen screen) {
                screen.updateData(payload.pocketEmeralds(), payload.bagEmeralds(), payload.vaultEmeralds(), payload.hasLicense(), payload.bankRows());
            } else {
                mc.setScreen(new MerchantMasterScreen(
                        payload.pocketEmeralds(),
                        payload.bagEmeralds(),
                        payload.vaultEmeralds(),
                        payload.hasLicense(),
                        payload.bankRows()
                ));
            }
        });
    }

    public static void handleSyncAccount(SyncAccountS2C payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            LicenseHelper.setClientLicensed(payload.isLicensed());
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof MarketplaceScreen screen) {
                screen.updateAccount(payload.balance(), payload.vaultCount(), payload.vaultCoins());
            }
        });
    }

    public static void handleSyncEmeralds(SyncEmeraldsS2C payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            EmeraldHelper.setClientEmeralds(payload.pocketEmeralds(), payload.vaultEmeralds());
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof MerchantMasterScreen screen) {
                screen.updateEmeralds(payload.pocketEmeralds(), payload.vaultEmeralds());
            }
        });
    }

    public static void handleSyncCatalog(SyncCatalogS2C payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof MarketplaceScreen screen) {
                screen.updateCatalog(payload.entries(), payload.totalMatches(), payload.page());
            }
        });
    }

    public static void handleSyncOrderBook(SyncOrderBookS2C payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof MarketplaceScreen screen) {
                screen.updateOrderBook(payload.itemId(), payload.asks(), payload.bids(), payload.analytics());
            }
        });
    }

    public static void handleSyncFavorites(SyncFavoritesS2C payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            FavoritesClientState.setFavorites(payload.favoriteItemIds());
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof MarketplaceScreen screen) {
                screen.updateFavorites(payload.favoriteItemIds());
            }
        });
    }

    public static void handleSyncTransactions(SyncTransactionsS2C payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof MarketplaceScreen screen) {
                screen.updateTransactions(payload.playerListings(), payload.playerBuyOrders(), payload.vaultItems(), payload.tradeHistory());
            }
        });
    }

    public static void handleMarketFeedback(MarketFeedbackS2C payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof MarketplaceScreen screen) {
                screen.showNotification(payload.success(), payload.message());
            }
        });
    }
}
