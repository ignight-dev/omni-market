package com.omni.marketplace.client.gui;

import com.omni.marketplace.OmniMarketplace;
import com.omni.marketplace.bank.BankMenu;
import com.omni.marketplace.network.MarketPackets.BankEmeraldActionC2S;
import com.omni.marketplace.network.MarketPackets.IncinerateCarriedItemC2S;
import com.omni.marketplace.registry.ModRegistry;
import com.omni.marketplace.util.EmeraldHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

@EventBusSubscriber(modid = OmniMarketplace.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class BankVaultOverlay {

    private static final ItemStack LAVA_BUCKET_ICON = new ItemStack(Items.LAVA_BUCKET);
    private static final ItemStack EMERALD_ICON = new ItemStack(Items.EMERALD);

    private static final int SIDEBAR_OFFSET_X = 179;
    private static final int SIDEBAR_W = 108;
    private static final int SIDEBAR_H = 148;

    private static ItemStack armedTemplate = ItemStack.EMPTY;
    private static long armedTimestamp = 0L;

    private static boolean isBankScreen(AbstractContainerScreen<?> screen) {
        if (screen == null) return false;
        if (screen.getMenu() instanceof BankMenu) return true;
        Component title = screen.getTitle();
        return title != null && title.getString().contains("Imperial Bank Vault");
    }

    private static void validateArmedState(AbstractContainerScreen<?> screen) {
        if (armedTemplate.isEmpty()) return;
        if (System.currentTimeMillis() - armedTimestamp > 5000L) {
            armedTemplate = ItemStack.EMPTY;
            return;
        }
        ItemStack carried = screen.getMenu().getCarried();
        if (carried.isEmpty() || !ItemStack.isSameItemSameComponents(carried, armedTemplate) || carried.getCount() != armedTemplate.getCount()) {
            armedTemplate = ItemStack.EMPTY;
        }
    }

    @SubscribeEvent
    public static void onContainerBackground(ContainerScreenEvent.Render.Background event) {
        AbstractContainerScreen<?> screen = event.getContainerScreen();
        if (!isBankScreen(screen)) return;

        validateArmedState(screen);
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        GuiGraphics gfx = event.getGuiGraphics();

        int sx = screen.getGuiLeft() + SIDEBAR_OFFSET_X;
        int sy = screen.getGuiTop();
        int mouseX = event.getMouseX();
        int mouseY = event.getMouseY();

        MarketTheme.drawMedievalFrame(gfx, sx, sy, SIDEBAR_W, SIDEBAR_H);

        // Header
        int rows = (screen.getMenu() instanceof BankMenu bm) ? bm.getRows() : 2;
        gfx.drawCenteredString(font, Component.literal("§6❖ VAULT SERVICES"), sx + SIDEBAR_W / 2, sy + 6, MarketTheme.TEXT_GOLD);
        gfx.drawCenteredString(font, Component.literal(String.format("§8Capacity: %d/6 Rows", rows)), sx + SIDEBAR_W / 2, sy + 16, MarketTheme.TEXT_MUTED);
        MarketTheme.drawMedievalDivider(gfx, sx + 8, sy + 26, SIDEBAR_W - 16);

        // Section 1: Emerald Reserve
        int resY = sy + 30;
        MarketTheme.drawMedievalCard(gfx, sx + 6, resY, SIDEBAR_W - 12, 64, MarketTheme.SLOT_BG);

        int vaultEmeralds = EmeraldHelper.getVaultEmeralds(mc.player);
        int pocketEmeralds = EmeraldHelper.getPocketEmeralds(mc.player);

        gfx.renderItem(EMERALD_ICON, sx + 9, resY + 4);
        gfx.drawString(font, Component.literal("§a" + String.format("%,d", vaultEmeralds)), sx + 28, resY + 5, MarketTheme.TEXT_SUCCESS, false);
        gfx.drawString(font, Component.literal("§7Pocket: §e" + pocketEmeralds + "/999"), sx + 28, resY + 15, MarketTheme.TEXT_SECONDARY, false);

        boolean depHov = MarketTheme.isInside(mouseX, mouseY, sx + 10, resY + 26, SIDEBAR_W - 20, 15);
        MarketTheme.drawBevelButton(gfx, font, sx + 10, resY + 26, SIDEBAR_W - 20, 15,
                "+ Deposit All", MarketTheme.BTN_PRIMARY, MarketTheme.BTN_PRIMARY_HOVER, MarketTheme.PANEL_BORDER_GOLD,
                0xFFFFFFFF, depHov, true);

        int halfBtnW = (SIDEBAR_W - 24) / 2;
        boolean w64Hov = MarketTheme.isInside(mouseX, mouseY, sx + 10, resY + 44, halfBtnW, 15);
        boolean wFillHov = MarketTheme.isInside(mouseX, mouseY, sx + 14 + halfBtnW, resY + 44, halfBtnW, 15);
        MarketTheme.drawBevelButton(gfx, font, sx + 10, resY + 44, halfBtnW, 15,
                "-64", MarketTheme.BTN_ACCENT, MarketTheme.BTN_ACCENT_HOVER, MarketTheme.PANEL_BORDER_GOLD,
                0xFFFFFFFF, w64Hov, vaultEmeralds > 0 && pocketEmeralds < 999);
        MarketTheme.drawBevelButton(gfx, font, sx + 14 + halfBtnW, resY + 44, halfBtnW, 15,
                "Fill", MarketTheme.BTN_ACCENT, MarketTheme.BTN_ACCENT_HOVER, MarketTheme.PANEL_BORDER_GOLD,
                0xFFFFFFFF, wFillHov, vaultEmeralds > 0 && pocketEmeralds < 999);

        // Section 2: Safe Two-Step Incinerator
        int incY = sy + 98;
        boolean isArmed = !armedTemplate.isEmpty();
        MarketTheme.drawMedievalCard(gfx, sx + 6, incY, SIDEBAR_W - 12, 43, isArmed ? 0xD0380E0E : 0xD01C0A0A);

        int slotX = sx + 10;
        int slotY = incY + 12;
        boolean slotHov = MarketTheme.isInside(mouseX, mouseY, slotX, slotY, 20, 20);
        gfx.fill(slotX, slotY, slotX + 20, slotY + 20, isArmed ? 0xFFFF3333 : (slotHov ? 0xFFFF6666 : MarketTheme.BTN_DANGER_BORDER));
        gfx.fill(slotX + 1, slotY + 1, slotX + 19, slotY + 19, isArmed ? 0xFF3A0D0D : 0xFF1A0808);
        gfx.renderItem(LAVA_BUCKET_ICON, slotX + 2, slotY + 2);

        if (isArmed) {
            gfx.drawString(font, Component.literal("§cCONFIRM?"), sx + 34, incY + 6, MarketTheme.TEXT_ERROR, false);
            gfx.drawString(font, Component.literal(MarketTheme.trimText(font, armedTemplate.getHoverName().getString(), SIDEBAR_W - 44)),
                    sx + 34, incY + 16, MarketTheme.TEXT_PRIMARY, false);
            boolean cancelHov = MarketTheme.isInside(mouseX, mouseY, sx + 34, incY + 26, SIDEBAR_W - 44, 13);
            MarketTheme.drawBevelButton(gfx, font, sx + 34, incY + 26, SIDEBAR_W - 44, 13,
                    "Cancel", MarketTheme.BTN_DEFAULT, MarketTheme.BTN_DEFAULT_HOVER, MarketTheme.PANEL_BORDER,
                    MarketTheme.TEXT_PRIMARY, cancelHov, true);
        } else {
            gfx.drawString(font, Component.literal("§cIncinerator"), sx + 34, incY + 10, MarketTheme.TEXT_ERROR, false);
            gfx.drawString(font, Component.literal("§7Drop & click"), sx + 34, incY + 21, MarketTheme.TEXT_MUTED, false);
        }
    }

    @SubscribeEvent
    public static void onContainerForeground(ContainerScreenEvent.Render.Foreground event) {
        AbstractContainerScreen<?> screen = event.getContainerScreen();
        if (!isBankScreen(screen)) return;

        Minecraft mc = Minecraft.getInstance();
        GuiGraphics gfx = event.getGuiGraphics();
        int relX = event.getMouseX() - screen.getGuiLeft();
        int relY = event.getMouseY() - screen.getGuiTop();

        int resRelX = SIDEBAR_OFFSET_X + 6;
        int resRelY = 30;
        if (MarketTheme.isInside(relX, relY, resRelX, resRelY, SIDEBAR_W - 12, 24)) {
            int vaultEmeralds = EmeraldHelper.getVaultEmeralds(mc.player);
            int pocketEmeralds = EmeraldHelper.getPocketEmeralds(mc.player);
            List<Component> tooltip = List.of(
                    Component.literal("§6❖ Imperial Vault Emerald Reserve"),
                    Component.literal(String.format("§7Reserve: §a%,d §7/ §e9,999,999 Emeralds", vaultEmeralds)),
                    Component.literal(String.format("§7Pocket: §a%d §7/ §e999 Emeralds", pocketEmeralds)),
                    Component.literal("§7Click §a+ Deposit All §7with Emeralds on cursor to deposit directly.")
            );
            gfx.renderComponentTooltip(mc.font, tooltip, relX, relY);
        } else if (MarketTheme.isInside(relX, relY, SIDEBAR_OFFSET_X + 10, 110, 20, 20)) {
            if (!armedTemplate.isEmpty()) {
                List<Component> tooltip = List.of(
                        Component.literal("§4⚠ CONFIRM PERMANENT DELETION"),
                        Component.literal("§e" + armedTemplate.getHoverName().getString() + " ×" + armedTemplate.getCount()),
                        Component.literal("§cClick the Lava icon again to permanently destroy!")
                );
                gfx.renderComponentTooltip(mc.font, tooltip, relX, relY);
            } else {
                List<Component> tooltip = List.of(
                        Component.literal("§c❖ Vault Incinerator"),
                        Component.literal("§7Pick up an unwanted item and click here."),
                        Component.literal("§eRequires a second confirmation click to destroy!")
                );
                gfx.renderComponentTooltip(mc.font, tooltip, relX, relY);
            }
        }
    }

    @SubscribeEvent
    public static void onScreenMouseClicked(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen) || !isBankScreen(screen)) return;
        if (event.getButton() != 0) return;

        Minecraft mc = Minecraft.getInstance();
        int sx = screen.getGuiLeft() + SIDEBAR_OFFSET_X;
        int sy = screen.getGuiTop();
        double mouseX = event.getMouseX();
        double mouseY = event.getMouseY();

        // 1. Emerald Reserve Area
        int resY = sy + 30;
        if (MarketTheme.isInside(mouseX, mouseY, sx + 10, resY + 26, SIDEBAR_W - 20, 15)
                || MarketTheme.isInside(mouseX, mouseY, sx + 6, resY, SIDEBAR_W - 12, 24)) {
            playClick();
            PacketDistributor.sendToServer(new BankEmeraldActionC2S(0));
            event.setCanceled(true);
            return;
        }

        int halfBtnW = (SIDEBAR_W - 24) / 2;
        if (MarketTheme.isInside(mouseX, mouseY, sx + 10, resY + 44, halfBtnW, 15)) {
            playClick();
            PacketDistributor.sendToServer(new BankEmeraldActionC2S(1));
            event.setCanceled(true);
            return;
        }
        if (MarketTheme.isInside(mouseX, mouseY, sx + 14 + halfBtnW, resY + 44, halfBtnW, 15)) {
            playClick();
            PacketDistributor.sendToServer(new BankEmeraldActionC2S(2));
            event.setCanceled(true);
            return;
        }

        // 2. Incinerator Area
        int incY = sy + 98;
        if (!armedTemplate.isEmpty() && MarketTheme.isInside(mouseX, mouseY, sx + 34, incY + 26, SIDEBAR_W - 44, 13)) {
            playClick();
            armedTemplate = ItemStack.EMPTY;
            event.setCanceled(true);
            return;
        }

        if (MarketTheme.isInside(mouseX, mouseY, sx + 10, incY + 12, 20, 20)) {
            ItemStack carried = screen.getMenu().getCarried();
            if (carried.isEmpty()) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1.0F));
                if (mc.player != null) {
                    mc.player.displayClientMessage(Component.literal("§e[Vault Incinerator] Pick up an item on your cursor first."), true);
                }
                event.setCanceled(true);
                return;
            }
            if (carried.is(ModRegistry.MERCHANTS_LICENSE.get())) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1.0F));
                if (mc.player != null) {
                    mc.player.displayClientMessage(Component.literal("§c[Imperial Registry] The soulbound Merchant License cannot be incinerated!"), true);
                }
                event.setCanceled(true);
                return;
            }

            if (!armedTemplate.isEmpty()
                    && ItemStack.isSameItemSameComponents(carried, armedTemplate)
                    && carried.getCount() == armedTemplate.getCount()
                    && System.currentTimeMillis() - armedTimestamp <= 5000L) {
                playClick();
                armedTemplate = ItemStack.EMPTY;
                PacketDistributor.sendToServer(new IncinerateCarriedItemC2S());
            } else {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.7F));
                armedTemplate = carried.copy();
                armedTimestamp = System.currentTimeMillis();
            }
            event.setCanceled(true);
        }
    }

    private static void playClick() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }
}

