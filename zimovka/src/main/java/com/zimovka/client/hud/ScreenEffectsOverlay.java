package com.zimovka.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.zimovka.client.ClientHealth;
import com.zimovka.clothing.BodyPart;
import com.zimovka.clothing.ClothingCapability;
import com.zimovka.clothing.ClothingLayer;
import com.zimovka.clothing.Garment;
import com.zimovka.clothing.Wardrobe;
import com.zimovka.config.ZimovkaClientConfig;
import com.zimovka.health.Disease;
import com.zimovka.health.PlayerHealth;
import com.zimovka.registry.ModItems;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/** Frost creeping in from the edges, the heat of a fever and the haze of sickness. */
public final class ScreenEffectsOverlay implements IGuiOverlay {
    public static final ScreenEffectsOverlay INSTANCE = new ScreenEffectsOverlay();

    private ScreenEffectsOverlay() {
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (!ZimovkaClientConfig.SCREEN_EFFECTS.get() || minecraft.options.hideGui || player == null
                || player.isCreative() || player.isSpectator()) {
            return;
        }
        PlayerHealth health = ClientHealth.health();
        float body = ClientHealth.bodyTemp();
        float time = Util.getMillis() / 1000F;

        float frost = body < -35 ? Mth.clamp((-35 - body) / 65F, 0, 1) * 0.85F : 0;
        if (health.has(Disease.FROSTBITE)) {
            frost = Math.max(frost, 0.25F + 0.2F * health.stage(Disease.FROSTBITE));
        }
        frost = Math.max(frost, partFrost(player, health, body));
        if (frost > 0.02F) {
            draw(gui, graphics, Hud.FROST, width, height, 1, 1, 1, frost);
        }

        float heat = body > 60 ? Mth.clamp((body - 60) / 40F, 0, 1) * 0.55F : 0;
        int fever = Math.max(health.stage(Disease.HEATSTROKE), Math.max(health.stage(Disease.FLU), health.stage(Disease.PNEUMONIA)));
        if (fever > 0) {
            heat = Math.max(heat, (0.1F + 0.08F * fever) * (0.8F + 0.2F * Mth.sin(time * 2)));
        }
        if (heat > 0.02F) {
            draw(gui, graphics, Hud.VIGNETTE, width, height, 0.85F, 0.3F, 0.08F, heat);
        }

        int poison = health.stage(Disease.POISONING);
        if (poison > 0) {
            draw(gui, graphics, Hud.VIGNETTE, width, height, 0.3F, 0.55F, 0.1F,
                    (0.12F + 0.1F * poison) * (0.75F + 0.25F * Mth.sin(time * 1.3F)));
        }

        // Bright snow in the daylight with nothing dark over the eyes burns the vision white.
        if (snowBlind(player)) {
            draw(gui, graphics, Hud.VIGNETTE, width, height, 1, 1, 1, 0.55F);
        }

        // Laboured breathing: the edges darken in the rhythm of a slow breath.
        if (health.stage(Disease.PNEUMONIA) == 3 || health.stage(Disease.INFECTION) == 3) {
            draw(gui, graphics, Hud.VIGNETTE, width, height, 0, 0, 0, 0.35F + 0.3F * Mth.sin(time * 1.8F));
        }
    }

    /** Frost creeps over the screen part by part; a bare part frosts over sooner. */
    private static float partFrost(Player player, PlayerHealth health, float body) {
        if (body > -35 && !health.has(Disease.FROSTBITE)) {
            return 0;
        }
        Wardrobe wardrobe = ClothingCapability.of(player);
        if (wardrobe == null) {
            return 0;
        }
        float amount = 0.25F + health.frost() / 100 * 0.5F;
        for (BodyPart part : BodyPart.values()) {
            if (wardrobe.get(ClothingLayer.UNDERWEAR, part).isEmpty()
                    && wardrobe.get(ClothingLayer.CLOTHING, part).isEmpty()) {
                amount = Math.max(amount, 0.6F);
            }
        }
        return amount;
    }

    /** Bright day, eyes on the snow, nothing dark over them. */
    private static boolean snowBlind(Player player) {
        Wardrobe wardrobe = ClothingCapability.of(player);
        if (wardrobe == null || !player.level().isDay()) {
            return false;
        }
        if (wardrobe.get(ClothingLayer.CLOTHING, BodyPart.HEAD).is(ModItems.of(Garment.SUN_GLASS))
                || wardrobe.get(ClothingLayer.UNDERWEAR, BodyPart.HEAD).is(ModItems.of(Garment.SUN_GLASS))) {
            return false;
        }
        var look = player.getViewVector(1.0F);
        if (look.y > -0.05) {
            return false;
        }
        var hit = player.level().clip(new ClipContext(player.getEyePosition(), player.getEyePosition().add(look.scale(8)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                && player.level().getBlockState(hit.getBlockPos()).is(Blocks.SNOW_BLOCK);
    }

    private static void draw(ForgeGui gui, GuiGraphics graphics, ResourceLocation texture, int width, int height,
                             float red, float green, float blue, float alpha) {
        gui.setupOverlayRenderState(true, false);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        graphics.setColor(red, green, blue, Mth.clamp(alpha, 0, 1));
        graphics.blit(texture, 0, 0, width, height, 0, 0, 256, 256, 256, 256);
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
