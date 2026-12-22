package com.zimovka.client.hud;

import com.zimovka.client.ClientHealth;
import com.zimovka.config.ZimovkaClientConfig;
import com.zimovka.health.Disease;
import com.zimovka.health.PlayerHealth;
import com.zimovka.health.Surroundings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The corner panel: thermometer, immunity, what threatens the player and every active disease. */
public final class ConditionPanelOverlay implements IGuiOverlay {
    public static final ConditionPanelOverlay INSTANCE = new ConditionPanelOverlay();

    private static final int WIDTH = 126;
    private static final int MAX_CARDS = 4;

    private ConditionPanelOverlay() {
    }

    /** A warning meter shown while an exposure builds up. */
    private record Risk(String key, float value, int color) {
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (!ZimovkaClientConfig.CONDITION_PANEL.get() || minecraft.options.hideGui || minecraft.options.renderDebug
                || player == null || !gui.shouldDrawSurvivalElements()) {
            return;
        }
        gui.setupOverlayRenderState(true, false);
        Font font = minecraft.font;
        PlayerHealth health = ClientHealth.health();
        boolean right = ZimovkaClientConfig.PANEL_ON_RIGHT.get();
        int x = right ? width - WIDTH - 4 : 4;
        // Vanilla potion icons live in the top right corner.
        int y = right && !player.getActiveEffects().isEmpty() ? 56 : 4;

        List<Risk> risks = new ArrayList<>(3);
        if (health.chill() > 5) {
            risks.add(new Risk("cold", health.chill(), 0xFF8CC8F0));
        }
        if (health.frost() > 5) {
            risks.add(new Risk("frost", health.frost(), 0xFFD8F0FF));
        }
        if (health.heat() > 5) {
            risks.add(new Risk("heat", health.heat(), 0xFFF08838));
        }
        boolean chips = health.wetness() > 0.1F || ClientHealth.nearHeat() || health.protectionSeconds() > 0;
        int cards = Math.min(health.cases().size(), MAX_CARDS);
        int hidden = health.cases().size() - cards;
        int panelHeight = 44 + (chips ? 11 : 0) + risks.size() * 11 + cards * 24 + (hidden > 0 ? 10 : 0);

        Hud.plate(graphics, x, y, WIDTH, panelHeight);
        renderThermometer(graphics, font, x, y);

        // Immunity.
        int line = y + 31;
        Hud.icon(graphics, Hud.ICON_IMMUNITY, x + 5, line);
        Hud.meter(graphics, x + 17, line + 2, 78, 6, health.immunity() / 100F, 0xFF78C860);
        graphics.drawString(font, Math.round(health.immunity()) + "%", x + 98, line + 1, 0xFFE8E0D0, true);
        line += 11;

        if (chips) {
            int chip = x + 5;
            if (health.wetness() > 0.1F) {
                chip = chip(graphics, font, chip, line, Hud.ICON_AIR, Math.round(health.wetness() * 100) + "%", 0xFF9CD0FA);
            }
            if (ClientHealth.nearHeat()) {
                chip = chip(graphics, font, chip, line, Hud.ICON_CAMPFIRE,
                        Component.translatable("hud.zimovka.near_heat").getString(), 0xFFF2B066);
            }
            if (health.protectionSeconds() > 0) {
                chip(graphics, font, chip, line, Hud.ICON_PILL, clock(health.protectionSeconds()), 0xFFE8E0D0);
            }
            line += 11;
        }

        for (Risk risk : risks) {
            Component label = Component.translatable("hud.zimovka.risk." + risk.key);
            graphics.drawString(font, label, x + 6, line + 1, risk.value > 70 ? 0xFFF0605A : 0xFFD8CCB8, true);
            Hud.meter(graphics, x + 76, line + 2, 44, 6, risk.value / 100F, risk.color);
            line += 11;
        }

        line += 1;
        int shown = 0;
        for (Map.Entry<Disease, PlayerHealth.Case> entry : health.cases().entrySet()) {
            if (shown++ == MAX_CARDS) {
                break;
            }
            renderCard(graphics, font, x + 4, line, entry.getKey(), entry.getValue(), health);
            line += 24;
        }
        if (hidden > 0) {
            graphics.drawString(font, Component.translatable("hud.zimovka.more", hidden), x + 6, line, 0xFFD8CCB8, true);
        }
    }

    private static void renderThermometer(GuiGraphics graphics, Font font, int x, int y) {
        float body = ClientHealth.bodyTemp();
        BodyState state = BodyState.of(body);
        int top = y + 5;
        Hud.image(graphics, Hud.THERMOMETER, x + 5, top, 9, 22);
        int column = Math.round(14 * Mth.clamp((body + 100) / 200F, 0.05F, 1));
        graphics.fill(x + 8, top + 16 - column, x + 11, top + 16, state.color());
        graphics.fill(x + 7, top + 16, x + 12, top + 20, state.color());

        graphics.drawString(font, state.text(), x + 18, y + 7, state.color(), true);
        String value = String.format(Locale.ROOT, "%+d", Math.round(body));
        graphics.drawString(font, value, x + WIDTH - 6 - font.width(value), y + 7, 0xFFA89880, true);

        Surroundings around = ClientHealth.surroundings();
        int textX = x + 18;
        if (around == Surroundings.FREEZING || around == Surroundings.CHILLY) {
            Hud.icon(graphics, Hud.ICON_SNOWFLAKE, textX, y + 17);
            textX += 11;
        } else if (around == Surroundings.HOT || around == Surroundings.SCORCHING) {
            Hud.icon(graphics, Hud.ICON_SUN, textX, y + 17);
            textX += 11;
        }
        graphics.drawString(font, Component.translatable("hud.zimovka.surroundings."
                + around.name().toLowerCase(Locale.ROOT)), textX, y + 18, 0xFFC8BCA8, true);
    }

    private static int chip(GuiGraphics graphics, Font font, int x, int y, int icon, String text, int color) {
        Hud.icon(graphics, icon, x, y);
        graphics.drawString(font, text, x + 11, y + 1, color, true);
        return x + 15 + font.width(text);
    }

    private static void renderCard(GuiGraphics graphics, Font font, int x, int y, Disease disease,
                                   PlayerHealth.Case active, PlayerHealth health) {
        Hud.image(graphics, Hud.PATCH, x, y, 22, 22);
        Hud.diseaseIcon(graphics, disease, x + 3, y + 3);
        int textX = x + 25;
        graphics.drawString(font, disease.displayName(), textX, y + 2, 0xFFF0E6D2, true);
        String stage = "I".repeat(active.stage());
        Hud.meter(graphics, textX, y + 13, 60, 6, active.severity() / Disease.MAX_SEVERITY, Hud.stageColor(active.stage()));
        graphics.drawString(font, stage, textX + 64, y + 12, Hud.stageColor(active.stage()), true);
        Hud.trend(graphics, textX + 77, y + 14, active.trend());
        if (health.isTreated(disease)) {
            Hud.icon(graphics, Hud.ICON_PILL, textX + 85, y + 11);
        }
    }

    static String clock(int seconds) {
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }
}
