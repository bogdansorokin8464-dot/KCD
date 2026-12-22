package com.zimovka.client.hud;

import com.zimovka.client.ClientHealth;
import com.zimovka.config.ZimovkaClientConfig;
import com.zimovka.health.Disease;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.common.ForgeMod;

/**
 * Health, hunger, armour, air and mount health as round meters in the bottom left corner, and a thin
 * experience line above the hotbar. No numbers for the temperature: it lives in the inventory.
 */
public final class VitalsOverlay implements IGuiOverlay {
    public static final VitalsOverlay INSTANCE = new VitalsOverlay();

    private static final int SIZE = 20;
    private static final int STEP = 23;

    /** Where the health was a moment ago, to show how much a hit took. */
    private float trail;
    private long trailTime;
    private float lastHealth = -1;
    private float healthDirection;
    private long healthDirectionUntil;
    private int lastAir = -1;
    private float airDirection;

    private VitalsOverlay() {
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!ZimovkaClientConfig.VITALS.get() || minecraft.options.hideGui || !gui.shouldDrawSurvivalElements()
                || !(minecraft.getCameraEntity() instanceof Player player)) {
            return;
        }
        gui.setupOverlayRenderState(true, false);
        LivingEntity mount = player.getVehicle() instanceof LivingEntity living && living.showVehicleHealth() ? living : null;
        boolean air = player.isEyeInFluidType(ForgeMod.WATER_TYPE.get()) || player.getAirSupply() < player.getMaxAirSupply();
        int armor = player.getArmorValue();
        int meters = 2 + (armor > 0 ? 1 : 0) + (air ? 1 : 0);

        // Rises above the hotbar when a narrow screen leaves no room beside it and the off hand slot.
        int beside = width / 2 - 91 - (player.getOffhandItem().isEmpty() ? 2 : 30);
        int y = 4 + meters * STEP > beside ? height - 58 : height - 20;
        int x = 4 + SIZE / 2;

        health(graphics, player, x, y);
        x += STEP;
        if (mount != null) {
            meter(graphics, x, y, mount.getHealth() / Math.max(1, mount.getMaxHealth()), Hud.WHITE, Icon.HORSESHOE,
                    Hud.WHITE, String.valueOf(Mth.ceil(mount.getHealth())));
        } else {
            food(graphics, player, x, y);
        }
        x += STEP;
        if (armor > 0) {
            meter(graphics, x, y, armor / 20F, Hud.WHITE, Icon.ARMOR, Hud.WHITE, String.valueOf(armor));
            x += STEP;
        }
        if (air) {
            air(graphics, player, x, y);
        }

        experience(graphics, minecraft, width, height);
    }

    private void health(GuiGraphics graphics, Player player, int x, int y) {
        float health = player.getHealth();
        float max = Math.max(1, player.getMaxHealth());
        float absorption = player.getAbsorptionAmount();
        long now = Util.getMillis();
        float elapsed = Math.min(1000, now - trailTime) / 1000F;
        trailTime = now;
        trail = health >= trail ? health : Math.max(health, trail - max * elapsed * 0.35F);
        if (lastHealth >= 0 && Math.abs(health - lastHealth) > 0.01F) {
            healthDirection = health - lastHealth;
            healthDirectionUntil = now + 1500;
        }
        lastHealth = health;

        boolean frozen = player.isFullyFrozen() || ClientHealth.health().has(Disease.FROSTBITE);
        boolean low = health <= 6;
        int color = player.hasEffect(MobEffects.WITHER) ? 0xFF77747C
                : player.hasEffect(MobEffects.POISON) ? 0xFF9CC96A : low ? Hud.RED : frozen ? Hud.COLD : Hud.WHITE;
        float pulse = low ? 0.65F + 0.35F * Mth.sin(now / 160F) : 1;

        Hud.smudge(graphics, x, y, SIZE * 1.7F, SIZE * 1.7F, 0.6F);
        Hud.disc(graphics, x, y, SIZE, 0xA8101113);
        Hud.arc(graphics, Hud.RING, x, y, SIZE, 1, 0x38F0EDE6);
        Hud.arc(graphics, Hud.RING, x, y, SIZE, trail / max, 0xA0E0524F);
        Hud.arc(graphics, Hud.RING, x, y, SIZE, health / max, color);
        if (absorption > 0) {
            Hud.arc(graphics, Hud.RING, x, y, SIZE + 4, absorption / max, Hud.GOLD);
        }
        Hud.icon(graphics, Icon.HEART, x - 5.5F, y - 5, 11, Hud.alpha(color, pulse));
        value(graphics, x, y, Mth.ceil(health) + (absorption > 0 ? "+" + Mth.ceil(absorption) : ""), color);
        if (now < healthDirectionUntil) {
            chevron(graphics, x, y, healthDirection);
        }
    }

    private void food(GuiGraphics graphics, Player player, int x, int y) {
        FoodData food = player.getFoodData();
        int level = food.getFoodLevel();
        int color = player.hasEffect(MobEffects.HUNGER) ? 0xFF9CC96A : level <= 6 ? Hud.RED : Hud.WHITE;
        meter(graphics, x, y, level / 20F, color, Icon.FOOD, color, String.valueOf(level));
        // Saturation: a thin golden arc inside.
        Hud.arc(graphics, Hud.RING, x, y, SIZE - 5, food.getSaturationLevel() / 20F, 0x80E9C46A);
    }

    private void air(GuiGraphics graphics, Player player, int x, int y) {
        int air = player.getAirSupply();
        if (lastAir >= 0 && air != lastAir) {
            airDirection = air - lastAir;
        }
        lastAir = air;
        float fraction = Mth.clamp(air / (float) player.getMaxAirSupply(), 0, 1);
        int color = fraction < 0.3F ? Hud.RED : Hud.COLD;
        meter(graphics, x, y, fraction, color, Icon.LUNGS, color, null);
        chevron(graphics, x, y, airDirection);
    }

    private static void meter(GuiGraphics graphics, int x, int y, float fraction, int ring, Icon icon, int iconColor,
                              String value) {
        Hud.meter(graphics, x, y, SIZE, fraction, ring, icon, 11, iconColor);
        if (value != null) {
            value(graphics, x, y, value, iconColor);
        }
    }

    private static void value(GuiGraphics graphics, int x, int y, String value, int color) {
        Hud.smudge(graphics, x, y + SIZE / 2F + 4, 26, 14, 0.7F);
        number(graphics, value, x, y + SIZE / 2F, color);
    }

    private static void number(GuiGraphics graphics, String value, float center, float y, int color) {
        Component text = Fonts.hud(value);
        Hud.shadowed(graphics, text, Hud.snap(center - Hud.width(text) / 2), y, color);
    }

    private static void chevron(GuiGraphics graphics, int x, int y, float direction) {
        if (direction > 0) {
            Hud.icon(graphics, Icon.CHEVRON_UP, x - 3.5F, y - SIZE / 2F - 7, 7, Hud.GOOD);
        } else if (direction < 0) {
            Hud.icon(graphics, Icon.CHEVRON_DOWN, x - 3.5F, y - SIZE / 2F - 7, 7, Hud.RED);
        }
    }

    private static void experience(GuiGraphics graphics, Minecraft minecraft, int width, int height) {
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.gameMode == null || !minecraft.gameMode.hasExperience()
                || player.jumpableVehicle() != null) {
            return;
        }
        int x = width / 2 - 90;
        int y = height - 25;
        graphics.fill(x, y, x + 180, y + 2, 0x80101113);
        graphics.fill(x, y, x + (int) (player.experienceProgress * 180), y + 2, Hud.WHITE);
        if (player.experienceLevel > 0) {
            Hud.smudge(graphics, width / 2F, height - 30, 30, 16, 0.6F);
            number(graphics, String.valueOf(player.experienceLevel), width / 2F, height - 34, Hud.WHITE);
        }
    }
}
