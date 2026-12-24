package com.zimovka.client;

import com.zimovka.ZimovkaMod;
import com.zimovka.config.ZimovkaClientConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.Set;

/**
 * Takes Cold Sweat's temperature gauges off the screen. They are drawn far outside it rather than
 * cancelled, because drawing the body gauge also updates the value Cold Sweat's own screen effects use.
 */
@Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID, value = Dist.CLIENT)
public final class ColdSweatHud {
    private static final Set<ResourceLocation> GAUGES = Set.of(
            new ResourceLocation("cold_sweat", "world_temp"), new ResourceLocation("cold_sweat", "body_temp"),
            new ResourceLocation("cold_sweat", "vague_temp"), new ResourceLocation("cold_sweat", "food_effects"));
    private static final float AWAY = -100_000;

    /** The canvas shifted away for a gauge and not yet shifted back. */
    @Nullable
    private static GuiGraphics shifted;

    private ColdSweatHud() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void before(RenderGuiOverlayEvent.Pre event) {
        // A gauge that failed while drawing would leave the canvas shifted.
        restore();
        if (ZimovkaClientConfig.HIDE_TEMPERATURE_HUD.get() && GAUGES.contains(event.getOverlay().id())) {
            shifted = event.getGuiGraphics();
            shifted.pose().pushPose();
            shifted.pose().translate(0, AWAY, 0);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void after(RenderGuiOverlayEvent.Post event) {
        restore();
    }

    private static void restore() {
        if (shifted != null) {
            shifted.pose().popPose();
            shifted = null;
        }
    }
}
