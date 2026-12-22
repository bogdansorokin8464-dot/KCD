package com.zimovka.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.zimovka.client.ClientHealth;
import com.zimovka.config.ZimovkaClientConfig;
import com.zimovka.health.Disease;
import com.zimovka.health.PlayerHealth;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Diseases, the dangers building up, wetness and a fire nearby, shown like status effects in the top
 * right corner, below the vanilla ones.
 */
public final class AfflictionsOverlay implements IGuiOverlay {
    public static final AfflictionsOverlay INSTANCE = new AfflictionsOverlay();

    private static final int SIZE = 24;
    private static final int STEP = 25;
    /** An exposure shows up once it has built this far. */
    private static final float RISK_SHOWN = 25;

    private AfflictionsOverlay() {
    }

    /** One frame: an icon, the bar under it (none below zero) and the signs on top. */
    private record Mark(Icon icon, float fraction, int color, float trend, boolean treated, boolean throbbing) {
        static Mark meter(Icon icon, float fraction, int color) {
            return new Mark(icon, fraction, color, 0, false, false);
        }
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (!ZimovkaClientConfig.AFFLICTIONS.get() || minecraft.options.hideGui || minecraft.options.renderDebug
                || player == null || !gui.shouldDrawSurvivalElements()) {
            return;
        }
        gui.setupOverlayRenderState(true, false);
        int x = width - STEP;
        int y = top(minecraft, player);
        for (Mark mark : marks(ClientHealth.health())) {
            if (x < 0) {
                x = width - STEP;
                y += STEP + 1;
            }
            draw(graphics, mark, x, y);
            x -= STEP;
        }
    }

    /** The first row under the vanilla status effects: good ones take one row, bad ones the next. */
    private static int top(Minecraft minecraft, LocalPlayer player) {
        boolean good = false;
        boolean bad = false;
        for (MobEffectInstance effect : player.getActiveEffects()) {
            if (effect.showIcon() && IClientMobEffectExtensions.of(effect).isVisibleInGui(effect)) {
                if (effect.getEffect().isBeneficial()) {
                    good = true;
                } else {
                    bad = true;
                }
            }
        }
        int top = minecraft.isDemo() ? 16 : 1;
        return bad ? top + 52 : good ? top + 26 : top;
    }

    private static List<Mark> marks(PlayerHealth health) {
        List<Mark> marks = new ArrayList<>();
        for (Map.Entry<Disease, PlayerHealth.Case> entry : health.cases().entrySet()) {
            PlayerHealth.Case active = entry.getValue();
            marks.add(new Mark(Icon.of(entry.getKey()), active.severity() / Disease.MAX_SEVERITY,
                    Hud.stageColor(active.stage()), active.trend(), health.isTreated(entry.getKey()),
                    active.stage() == 3));
        }
        if (health.chill() > RISK_SHOWN) {
            marks.add(risk(Icon.SNOWFLAKE, health.chill()));
        }
        if (health.frost() > RISK_SHOWN && !health.has(Disease.FROSTBITE)) {
            marks.add(risk(Icon.FROSTBITE, health.frost()));
        }
        if (health.heat() > RISK_SHOWN && !health.has(Disease.HEATSTROKE)) {
            marks.add(risk(Icon.SUN, health.heat()));
        }
        if (health.wetness() > 0.1F) {
            marks.add(Mark.meter(Icon.DROPLET, health.wetness(), Hud.WATER));
        }
        if (ClientHealth.nearHeat() && (health.wetness() > 0.1F || health.chill() > 0 || ClientHealth.exposureTemp() < -10)) {
            marks.add(Mark.meter(Icon.FLAME, -1, 0));
        }
        return marks;
    }

    private static Mark risk(Icon icon, float value) {
        return Mark.meter(icon, value / 100, value > 70 ? Hud.RED : Hud.YELLOW);
    }

    private static void draw(GuiGraphics graphics, Mark mark, int x, int y) {
        RenderSystem.enableBlend();
        Hud.effectFrame(graphics, x, y, mark.treated);
        // The last stage blinks like an effect about to run out.
        if (mark.throbbing) {
            graphics.setColor(1, 1, 1, 0.65F + 0.35F * Mth.cos(Util.getMillis() / 1000F * 5));
        }
        Hud.icon(graphics, mark.icon, x + (SIZE - 16) / 2, y + (mark.fraction < 0 ? 4 : 3));
        graphics.setColor(1, 1, 1, 1);
        if (mark.fraction >= 0) {
            Hud.bar(graphics, x + 4, y + 19, 16, mark.fraction, mark.color);
        }
        Hud.trend(graphics, x + 1, y + 1, mark.trend);
        if (mark.treated) {
            Hud.icon(graphics, Icon.PILL, x + 15, y - 1);
        }
    }
}
