package com.omni.marketplace.util;

import com.omni.marketplace.db.DatabaseManager;
import net.minecraft.world.entity.player.Player;

public class LicenseHelper {

    private static volatile boolean clientLicensed = false;

    public static void setClientLicensed(boolean licensed) {
        clientLicensed = licensed;
    }

    /**
     * Checks if the player is licensed to sell on the market and summon guild merchants.
     * On the client, uses the server-synced license state; on the server, queries the guild database cache.
     */
    public static boolean hasLicense(Player player) {
        if (player == null) return false;
        if (player.level().isClientSide) {
            return clientLicensed;
        }

        try {
            return DatabaseManager.getInstance().isPlayerLicensed(player.getUUID());
        } catch (Exception ignored) {
            return false;
        }
    }
}
