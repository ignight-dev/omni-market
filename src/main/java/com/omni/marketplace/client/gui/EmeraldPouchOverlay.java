package com.omni.marketplace.client.gui;

import com.omni.marketplace.OmniMarketplace;
import com.omni.marketplace.client.ClientModEvents;
import com.omni.marketplace.network.MarketPackets.DropPocketEmeraldC2S;
import com.omni.marketplace.util.EmeraldHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

@EventBusSubscriber(modid = OmniMarketplace.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class EmeraldPouchOverlay {

    private static final ItemStack EMERALD_ICON = new ItemStack(Items.EMERALD);

    private static int getPouchX(int screenWidth) {
        return (screenWidth / 2) + 98;
    }

    private static int getPouchY(int screenHeight) {
        return screenHeight - 22;
    }

    private static int getPouchWidth(Font font, int pocketEmeralds) {
        int textW = font.width(String.valueOf(pocketEmeralds));
        return Math.max(38, 24 + textW + 6);
    }

    private static int getPouchHeight() {
        return 22;
    }

    private static void renderPouch(GuiGraphics graphics, Font font, int pocketEmeralds, int bagEmeralds, int x, int y, int width, int height, boolean isHovered) {
        int borderColor;
        int textColor;
        if (isHovered) {
            borderColor = 0xFFFFFFFF;
            textColor = 0xFFFFFF55;
        } else if (pocketEmeralds >= EmeraldHelper.MAX_EMERALD_CAPACITY) {
            borderColor = 0xFFFF3333;
            textColor = 0xFFFF5555;
        } else if (pocketEmeralds >= 800) {
            borderColor = 0xFFFFAA00;
            textColor = 0xFFFFAA00;
        } else {
            borderColor = MarketTheme.PANEL_BORDER_GOLD;
            textColor = 0xFF55FF55;
        }

        graphics.fill(x, y, x + width, y + height, 0xD812100E);
        graphics.renderOutline(x, y, width, height, borderColor);

        graphics.renderItem(EMERALD_ICON, x + 3, y + 3);

        String countStr = String.valueOf(pocketEmeralds);
        int textY = y + (height - font.lineHeight) / 2 + 1;
        graphics.drawString(font, countStr, x + 22, textY, textColor, false);

        if (bagEmeralds > 0) {
            // Subtle cyan/emerald indicator pixel in top-right corner when inventory also holds emeralds
            graphics.fill(x + width - 4, y + 2, x + width - 2, y + 4, 0xFF55FFFF);
        }
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        if (mc.player.isSpectator()) return;
        if (mc.screen instanceof AbstractContainerScreen || mc.screen instanceof ChatScreen) return;

        int pocketEmeralds = EmeraldHelper.getPocketEmeralds(mc.player);
        int bagEmeralds = EmeraldHelper.getRawEmeralds(mc.player) + (EmeraldHelper.getEmeraldBlockItems(mc.player) * 9);
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();

        int pouchX = getPouchX(screenWidth);
        int pouchY = getPouchY(screenHeight);
        int pouchW = getPouchWidth(mc.font, pocketEmeralds);
        int pouchH = getPouchHeight();

        renderPouch(event.getGuiGraphics(), mc.font, pocketEmeralds, bagEmeralds, pouchX, pouchY, pouchW, pouchH, false);
    }

    @SubscribeEvent
    public static void onScreenRenderPost(ScreenEvent.Render.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        if (mc.player.isSpectator()) return;

        if (mc.screen instanceof AbstractContainerScreen || mc.screen instanceof ChatScreen) {
            int pocketEmeralds = EmeraldHelper.getPocketEmeralds(mc.player);
            int bagEmeralds = EmeraldHelper.getRawEmeralds(mc.player) + (EmeraldHelper.getEmeraldBlockItems(mc.player) * 9);
            int screenWidth = mc.getWindow().getGuiScaledWidth();
            int screenHeight = mc.getWindow().getGuiScaledHeight();

            int pouchX = getPouchX(screenWidth);
            int pouchY = getPouchY(screenHeight);
            int pouchW = getPouchWidth(mc.font, pocketEmeralds);
            int pouchH = getPouchHeight();

            int mouseX = event.getMouseX();
            int mouseY = event.getMouseY();
            boolean isHovered = MarketTheme.isInside(mouseX, mouseY, pouchX, pouchY, pouchW, pouchH);

            GuiGraphics graphics = event.getGuiGraphics();
            renderPouch(graphics, mc.font, pocketEmeralds, bagEmeralds, pouchX, pouchY, pouchW, pouchH, isHovered);

            if (isHovered) {
                java.util.ArrayList<Component> tooltip = new java.util.ArrayList<>();
                tooltip.add(Component.literal("§6❖ Imperial Emerald Pouch ❖"));
                tooltip.add(Component.literal(String.format("§7Pocket Counter: §a%d §7/ §e999 Emeralds", pocketEmeralds)));
                if (bagEmeralds > 0) {
                    tooltip.add(Component.literal(String.format("§7Inventory Overflow: §b%d Emeralds", bagEmeralds)));
                }
                tooltip.add(Component.literal("§e[Click] §fDrop 1 Emerald to ground"));
                tooltip.add(Component.literal("§d[Shift + Click] §fDrop 64 Emeralds"));
                tooltip.add(Component.literal("§8(Keybind: [Z] drops 1 Emerald anytime)"));
                graphics.renderComponentTooltip(mc.font, tooltip, mouseX, mouseY);
            }
        }
    }

    @SubscribeEvent
    public static void onScreenMouseClicked(ScreenEvent.MouseButtonPressed.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (!(event.getScreen() instanceof AbstractContainerScreen || event.getScreen() instanceof ChatScreen)) return;

        if (event.getButton() == 0) {
            int pocketEmeralds = EmeraldHelper.getPocketEmeralds(mc.player);
            int screenWidth = mc.getWindow().getGuiScaledWidth();
            int screenHeight = mc.getWindow().getGuiScaledHeight();

            int pouchX = getPouchX(screenWidth);
            int pouchY = getPouchY(screenHeight);
            int pouchW = getPouchWidth(mc.font, pocketEmeralds);
            int pouchH = getPouchHeight();

            if (MarketTheme.isInside(event.getMouseX(), event.getMouseY(), pouchX, pouchY, pouchW, pouchH)) {
                if (pocketEmeralds > 0) {
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.2F));
                    boolean isShift = net.minecraft.client.gui.screens.Screen.hasShiftDown();
                    PacketDistributor.sendToServer(new DropPocketEmeraldC2S(isShift ? 64 : 1));
                } else {
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1.0F));
                }
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        while (ClientModEvents.DROP_EMERALD_KEY.consumeClick()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                int pocket = EmeraldHelper.getPocketEmeralds(mc.player);
                if (pocket > 0) {
                    boolean isShift = net.minecraft.client.gui.screens.Screen.hasShiftDown();
                    PacketDistributor.sendToServer(new DropPocketEmeraldC2S(isShift ? 64 : 1));
                } else {
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1.0F));
                }
            }
        }
    }
}
