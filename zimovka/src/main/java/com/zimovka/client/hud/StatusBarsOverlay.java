package com.zimovka.client.hud;

import com.zimovka.client.ClientHealth;
import com.zimovka.config.ZimovkaClientConfig;
import com.zimovka.health.Disease;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.common.ForgeMod;

/**
 * Health, armour, food, air and mount health as stitched straps with numbers. Left and right columns match
 * the width of the vanilla hearts and food, so Cold Sweat's temperature icon stays free in the middle.
 */
public final class StatusBarsOverlay {
    private static final int STRAP_WIDTH = 72;
    private static final int FILL_WIDTH = 66;

    private static final int[] HEALTH_COLORS = {0xFFD8483C, 0xFFB02E28, 0xFF7C1E1C};
    private static final int[] FROZEN_COLORS = {0xFF86C0EC, 0xFF4A8FD1, 0xFF2E5F8F};
    private static final int[] POISON_COLORS = {0xFF7CC06C, 0xFF4C8C42, 0xFF2F5E2A};
    private static final int[] WITHER_COLORS = {0xFF66666E, 0xFF3A3A42, 0xFF222228};
    private static final int[] ARMOR_COLORS = {0xFFC0CAD4, 0xFF8E9AA8, 0xFF606A76};
    private static final int[] FOOD_COLORS = {0xFFE4A04C, 0xFFC47E2E, 0xFF8C561E};
    private static final int[] AIR_COLORS = {0xFFA6D8FA, 0xFF5AA6E0, 0xFF3470A8};
    private static final int[] MOUNT_COLORS = {0xFFE09448, 0xFFB86C28, 0xFF80461A};

    /** Where the health was a moment ago, to show how much a hit took. */
    private static float trail;
    private static long trailTime;

    private StatusBarsOverlay() {
    }

    public static final IGuiOverlay HEALTH = (gui, graphics, partialTick, width, height) -> {
        if (!ready(gui) || !(Minecraft.getInstance().getCameraEntity() instanceof Player player)) {
            return;
        }
        gui.setupOverlayRenderState(true, false);
        float health = player.getHealth();
        float max = Math.max(1, player.getMaxHealth());
        float absorption = player.getAbsorptionAmount();
        long now = Util.getMillis();
        float elapsed = Math.min(1000, now - trailTime) / 1000F;
        trailTime = now;
        trail = health >= trail ? health : Math.max(health, trail - max * elapsed * 0.4F);

        boolean frozen = player.isFullyFrozen() || ClientHealth.health().has(Disease.FROSTBITE);
        int[] colors = player.hasEffect(MobEffects.WITHER) ? WITHER_COLORS
                : player.hasEffect(MobEffects.POISON) ? POISON_COLORS : frozen ? FROZEN_COLORS : HEALTH_COLORS;
        int icon = colors == WITHER_COLORS ? Hud.ICON_HEART_WITHERED : colors == POISON_COLORS ? Hud.ICON_HEART_POISONED
                : colors == FROZEN_COLORS ? Hud.ICON_HEART_FROZEN : Hud.ICON_HEART;

        int x = width / 2 - 91;
        int y = height - gui.leftHeight;
        gui.leftHeight += 10;
        strapBack(graphics, x + 9, y);
        fill(graphics, x + 12, y + 1, Mth.ceil(FILL_WIDTH * Mth.clamp(trail / max, 0, 1)), 0x90F0D0A0);
        int filled = Mth.ceil(FILL_WIDTH * Mth.clamp(health / max, 0, 1));
        bevel(graphics, x + 12, y + 1, filled, colors);
        // Low health pulses.
        if (health <= 6 && (now / 250) % 2 == 0) {
            fill(graphics, x + 12, y + 1, filled, 0x50FFFFFF);
        }
        if (absorption > 0) {
            fill(graphics, x + 12, y + 1, Mth.ceil(FILL_WIDTH * Mth.clamp(absorption / max, 0, 1)), 0xB0E8B83C);
        }
        strapFront(graphics, x + 9, y);
        Hud.icon(graphics, icon, x, y);
        String text = Mth.ceil(health) + (absorption > 0 ? "+" + Mth.ceil(absorption) : "") + "/" + Mth.ceil(max);
        Hud.centered(graphics, Minecraft.getInstance().font, text, x + 9 + STRAP_WIDTH / 2, y + 1, 0xFFFFFF);
    };

    public static final IGuiOverlay ARMOR = (gui, graphics, partialTick, width, height) -> {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!ready(gui) || player == null || player.getArmorValue() <= 0) {
            return;
        }
        gui.setupOverlayRenderState(true, false);
        int armor = player.getArmorValue();
        int x = width / 2 - 91;
        int y = height - gui.leftHeight;
        gui.leftHeight += 10;
        strapBack(graphics, x + 9, y);
        bevel(graphics, x + 12, y + 1, Mth.ceil(FILL_WIDTH * Mth.clamp(armor / 20F, 0, 1)), ARMOR_COLORS);
        strapFront(graphics, x + 9, y);
        Hud.icon(graphics, Hud.ICON_ARMOR, x, y);
        Hud.centered(graphics, Minecraft.getInstance().font, String.valueOf(armor), x + 9 + STRAP_WIDTH / 2, y + 1, 0xFFFFFF);
    };

    public static final IGuiOverlay FOOD = (gui, graphics, partialTick, width, height) -> {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!ready(gui) || player == null) {
            return;
        }
        Entity vehicle = player.getVehicle();
        if (vehicle != null && vehicle.showVehicleHealth()) {
            return;
        }
        gui.setupOverlayRenderState(true, false);
        FoodData food = player.getFoodData();
        boolean hunger = player.hasEffect(MobEffects.HUNGER);
        int x = width / 2 + 10;
        int y = height - gui.rightHeight;
        gui.rightHeight += 10;
        strapBack(graphics, x, y);
        // The right column fills from the right, like the vanilla drumsticks.
        int filled = Mth.ceil(FILL_WIDTH * Mth.clamp(food.getFoodLevel() / 20F, 0, 1));
        bevel(graphics, x + 3 + FILL_WIDTH - filled, y + 1, filled, hunger ? POISON_COLORS : FOOD_COLORS);
        int saturation = Math.round(FILL_WIDTH * Mth.clamp(food.getSaturationLevel() / 20F, 0, 1));
        graphics.fill(x + 3 + FILL_WIDTH - saturation, y + 7, x + 3 + FILL_WIDTH, y + 8, 0xFFF2D27A);
        strapFront(graphics, x, y);
        Hud.icon(graphics, hunger ? Hud.ICON_FOOD_HUNGER : Hud.ICON_FOOD, x + STRAP_WIDTH, y);
        Hud.centered(graphics, Minecraft.getInstance().font, food.getFoodLevel() + "/20", x + STRAP_WIDTH / 2, y + 1, 0xFFFFFF);
    };

    public static final IGuiOverlay AIR = (gui, graphics, partialTick, width, height) -> {
        if (!ready(gui) || !(Minecraft.getInstance().getCameraEntity() instanceof Player player)) {
            return;
        }
        int air = player.getAirSupply();
        if (!player.isEyeInFluidType(ForgeMod.WATER_TYPE.get()) && air >= player.getMaxAirSupply()) {
            return;
        }
        gui.setupOverlayRenderState(true, false);
        float fraction = Mth.clamp(air / (float) player.getMaxAirSupply(), 0, 1);
        int x = width / 2 + 10;
        int y = height - gui.rightHeight;
        gui.rightHeight += 10;
        strapBack(graphics, x, y);
        int filled = Mth.ceil(FILL_WIDTH * fraction);
        bevel(graphics, x + 3 + FILL_WIDTH - filled, y + 1, filled, AIR_COLORS);
        strapFront(graphics, x, y);
        Hud.icon(graphics, Hud.ICON_AIR, x + STRAP_WIDTH, y);
    };

    public static final IGuiOverlay MOUNT = (gui, graphics, partialTick, width, height) -> {
        if (!ready(gui) || !(Minecraft.getInstance().getCameraEntity() instanceof Player player)
                || !(player.getVehicle() instanceof LivingEntity mount) || !mount.showVehicleHealth()) {
            return;
        }
        gui.setupOverlayRenderState(true, false);
        float max = Math.max(1, mount.getMaxHealth());
        int x = width / 2 + 10;
        int y = height - gui.rightHeight;
        gui.rightHeight += 10;
        strapBack(graphics, x, y);
        int filled = Mth.ceil(FILL_WIDTH * Mth.clamp(mount.getHealth() / max, 0, 1));
        bevel(graphics, x + 3 + FILL_WIDTH - filled, y + 1, filled, MOUNT_COLORS);
        strapFront(graphics, x, y);
        Hud.icon(graphics, Hud.ICON_MOUNT, x + STRAP_WIDTH, y);
        Hud.centered(graphics, Minecraft.getInstance().font, Mth.ceil(mount.getHealth()) + "/" + Mth.ceil(max),
                x + STRAP_WIDTH / 2, y + 1, 0xFFFFFF);
    };

    public static final IGuiOverlay EXPERIENCE = (gui, graphics, partialTick, width, height) -> {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (!ZimovkaClientConfig.STATUS_BARS.get() || minecraft.options.hideGui || player == null
                || minecraft.gameMode == null || !minecraft.gameMode.hasExperience() || player.jumpableVehicle() != null) {
            return;
        }
        gui.setupOverlayRenderState(true, false);
        int x = width / 2 - 91;
        int y = height - 29;
        graphics.fill(x, y, x + 182, y + 5, 0xFF120D0A);
        graphics.fill(x + 1, y + 1, x + 181, y + 4, 0xFF34251A);
        int filled = (int) (player.experienceProgress * 180);
        if (filled > 0) {
            graphics.fill(x + 1, y + 1, x + 1 + filled, y + 2, 0xFFB6E06A);
            graphics.fill(x + 1, y + 2, x + 1 + filled, y + 4, 0xFF6E9C34);
        }
        for (int notch = 18; notch < 180; notch += 18) {
            graphics.fill(x + notch, y + 1, x + notch + 1, y + 4, 0x80120D0A);
        }
        if (player.experienceLevel > 0) {
            Font font = minecraft.font;
            String level = String.valueOf(player.experienceLevel);
            int textX = (width - font.width(level)) / 2;
            int textY = height - 35;
            graphics.drawString(font, level, textX + 1, textY, 0, false);
            graphics.drawString(font, level, textX - 1, textY, 0, false);
            graphics.drawString(font, level, textX, textY + 1, 0, false);
            graphics.drawString(font, level, textX, textY - 1, 0, false);
            graphics.drawString(font, level, textX, textY, 0xC8F080, false);
        }
    };

    private static boolean ready(ForgeGui gui) {
        return ZimovkaClientConfig.STATUS_BARS.get() && !Minecraft.getInstance().options.hideGui
                && gui.shouldDrawSurvivalElements();
    }

    private static void strapBack(GuiGraphics graphics, int x, int y) {
        graphics.fill(x + 1, y + 1, x + STRAP_WIDTH - 1, y + 8, 0xD01A130E);
    }

    private static void strapFront(GuiGraphics graphics, int x, int y) {
        Hud.image(graphics, Hud.BAR_FRAME, x, y, STRAP_WIDTH, 9);
        Hud.image(graphics, Hud.BAR_FROST, x, y, STRAP_WIDTH, 9);
    }

    private static void fill(GuiGraphics graphics, int x, int y, int width, int color) {
        if (width > 0) {
            graphics.fill(x, y, x + width, y + 7, color);
        }
    }

    /** A seven pixel tall fill with a light upper and a dark lower edge. */
    private static void bevel(GuiGraphics graphics, int x, int y, int width, int[] colors) {
        if (width > 0) {
            graphics.fill(x, y, x + width, y + 2, colors[0]);
            graphics.fill(x, y + 2, x + width, y + 6, colors[1]);
            graphics.fill(x, y + 6, x + width, y + 7, colors[2]);
        }
    }
}
