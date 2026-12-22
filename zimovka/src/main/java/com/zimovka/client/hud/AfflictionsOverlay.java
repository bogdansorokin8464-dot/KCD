package com.zimovka.client.hud;

import com.zimovka.client.ClientHealth;
import com.zimovka.config.ZimovkaClientConfig;
import com.zimovka.health.Disease;
import com.zimovka.health.PlayerHealth;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Bottom right corner: a red tile for every disease, yellow meters for the dangers building up, and
 * marks for wetness and a fire nearby.
 */
public final class AfflictionsOverlay implements IGuiOverlay {
    public static final AfflictionsOverlay INSTANCE = new AfflictionsOverlay();

    private static final int SIZE = 18;
    private static final int STEP = 22;
    /** An exposure shows up once it has built this far. */
    private static final float RISK_SHOWN = 25;

    private AfflictionsOverlay() {
    }

    private interface Mark {
        void draw(GuiGraphics graphics, int x, int y);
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
        PlayerHealth health = ClientHealth.health();
        List<Mark> marks = marks(health);

        boolean offhandRight = !player.getOffhandItem().isEmpty() && player.getMainArm() == HumanoidArm.LEFT;
        int limit = width / 2 + 91 + (offhandRight ? 32 : 6);
        int x = width - 5 - SIZE / 2;
        int y = height - 15;
        for (Mark mark : marks) {
            if (x - SIZE / 2 < limit && x != width - 5 - SIZE / 2) {
                x = width - 5 - SIZE / 2;
                y -= 32;
            }
            mark.draw(graphics, x, y);
            x -= STEP;
        }
    }

    private static List<Mark> marks(PlayerHealth health) {
        List<Mark> marks = new ArrayList<>();
        for (Map.Entry<Disease, PlayerHealth.Case> entry : health.cases().entrySet()) {
            Disease disease = entry.getKey();
            PlayerHealth.Case active = entry.getValue();
            boolean treated = health.isTreated(disease);
            marks.add((graphics, x, y) -> disease(graphics, disease, active, treated, x, y));
        }
        if (health.chill() > RISK_SHOWN) {
            marks.add(meter(Icon.SNOWFLAKE, health.chill() / 100, Hud.YELLOW));
        }
        if (health.frost() > RISK_SHOWN) {
            marks.add(meter(Icon.FROSTBITE, health.frost() / 100, Hud.YELLOW));
        }
        if (health.heat() > RISK_SHOWN) {
            marks.add(meter(Icon.SUN, health.heat() / 100, Hud.YELLOW));
        }
        if (health.wetness() > 0.1F) {
            marks.add(meter(Icon.DROPLET, health.wetness(), Hud.COLD));
        }
        if (ClientHealth.nearHeat() && (health.wetness() > 0.1F || health.chill() > 0 || ClientHealth.exposureTemp() < -10)) {
            marks.add((graphics, x, y) -> {
                Hud.smudge(graphics, x, y, SIZE * 1.6F, SIZE * 1.6F, 0.7F);
                Hud.icon(graphics, Icon.FLAME, x - 6, y - 6, 12, Hud.HOT);
            });
        }
        return marks;
    }

    private static Mark meter(Icon icon, float fraction, int color) {
        return (graphics, x, y) -> Hud.meter(graphics, x, y, SIZE, fraction, color, icon, 10, color);
    }

    private static void disease(GuiGraphics graphics, Disease disease, PlayerHealth.Case active, boolean treated,
                                int x, int y) {
        int stage = active.stage();
        float left = x - SIZE / 2F;
        float top = y - SIZE / 2F;
        Hud.smudge(graphics, x, y, SIZE * 1.8F, SIZE * 1.8F, 0.55F);
        Hud.tile(graphics, Icon.of(disease), stage, left, top, SIZE);
        // The last stage throbs.
        if (stage == 3) {
            float beat = Math.max(0, Mth.sin(Util.getMillis() / 180F));
            Hud.image(graphics, Hud.TILE, left, top, SIZE, SIZE, Hud.alpha(0xFFFFFFFF, 0.25F * beat));
        }
        // Three pips for the stage.
        for (int pip = 0; pip < 3; pip++) {
            int pipX = x - 8 + pip * 6;
            graphics.fill(pipX, y + SIZE / 2 + 2, pipX + 4, y + SIZE / 2 + 4, pip < stage ? Hud.stageColor(stage) : 0x70F0EDE6);
        }
        Hud.trend(graphics, x - 4, top - 8, 8, active.trend());
        if (treated) {
            Hud.disc(graphics, x + SIZE / 2F - 1, top + 1, 8, 0xE0101113);
            Hud.icon(graphics, Icon.PILL, x + SIZE / 2F - 4, top - 2, 6, Hud.GOOD);
        }
    }
}
