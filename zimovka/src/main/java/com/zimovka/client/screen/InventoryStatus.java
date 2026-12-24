package com.zimovka.client.screen;

import com.zimovka.ZimovkaMod;
import com.zimovka.client.ClientHealth;
import com.zimovka.client.hud.Hud;
import com.zimovka.client.hud.Icon;
import com.zimovka.compat.ColdSweatBridge;
import com.zimovka.config.ZimovkaClientConfig;
import com.zimovka.health.BodyState;
import com.zimovka.health.Disease;
import com.zimovka.health.Medicine;
import com.zimovka.health.PlayerHealth;
import com.zimovka.health.Surroundings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ContainerScreenEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** A panel of temperature and ailments beside the inventory, and beside its tabs. */
@Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID, value = Dist.CLIENT)
public final class InventoryStatus {
    private static final int WIDTH = 120;
    private static final int HEIGHT = 166;
    /** The boxes of ailments and risks. */
    private static final int BOXES = 3;
    private static final int BOX_WIDTH = 112;
    private static final int BOX_HEIGHT = 21;
    private static final int BOX_STEP = 23;

    /** A part of the panel that explains itself on hover. */
    private record Hover(int x, int y, int width, int height, List<Component> lines) {
    }

    private static final List<Hover> HOVERS = new ArrayList<>();
    /** Left edge of the panel drawn in this frame, or -1. */
    private static int shownX = -1;
    private static int shownY;
    private static boolean pressedOnPanel;

    private InventoryStatus() {
    }

    /** Other mods' inventories have their own layout, so only the vanilla one gets the panel. */
    private static boolean isInventory(Screen screen) {
        return screen.getClass() == InventoryScreen.class;
    }

    private static boolean hasPanel(Screen screen) {
        return isInventory(screen) || screen instanceof TabScreen<?>;
    }

    @SubscribeEvent
    public static void frame(ScreenEvent.Render.Pre event) {
        HOVERS.clear();
        shownX = -1;
    }

    @SubscribeEvent
    public static void background(ContainerScreenEvent.Render.Background event) {
        LocalPlayer player = Minecraft.getInstance().player;
        AbstractContainerScreen<?> screen = event.getContainerScreen();
        if (!ZimovkaClientConfig.STATUS_PANEL.get() || !hasPanel(screen) || player == null) {
            return;
        }
        int x = panelX(screen);
        if (x >= 0) {
            shownX = x;
            shownY = screen.getGuiTop();
            panel(event.getGuiGraphics(), player, x, shownY);
        }
    }

    @SubscribeEvent
    public static void tooltip(ScreenEvent.Render.Post event) {
        if (!hasPanel(event.getScreen())) {
            return;
        }
        for (Hover hover : HOVERS) {
            if (event.getMouseX() >= hover.x && event.getMouseX() < hover.x + hover.width
                    && event.getMouseY() >= hover.y && event.getMouseY() < hover.y + hover.height) {
                Hud.tooltip(event.getGuiGraphics(), hover.lines, event.getMouseX(), event.getMouseY());
                return;
            }
        }
    }

    /** A click on the panel must not count as a click outside the inventory, which drops the carried item. */
    @SubscribeEvent
    public static void press(ScreenEvent.MouseButtonPressed.Pre event) {
        pressedOnPanel = hasPanel(event.getScreen()) && shownX >= 0
                && event.getMouseX() >= shownX && event.getMouseX() < shownX + WIDTH
                && event.getMouseY() >= shownY && event.getMouseY() < shownY + HEIGHT;
        if (pressedOnPanel) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void release(ScreenEvent.MouseButtonReleased.Pre event) {
        if (pressedOnPanel && hasPanel(event.getScreen())) {
            pressedOnPanel = false;
            event.setCanceled(true);
        }
    }

    /** With the panel on the right, the potion effects shrink to icons and stand before it. */
    @SubscribeEvent
    public static void effects(ScreenEvent.RenderInventoryMobEffects event) {
        if (ZimovkaClientConfig.STATUS_PANEL.get() && isInventory(event.getScreen())) {
            InventoryScreen screen = (InventoryScreen) event.getScreen();
            if (panelX(screen) > screen.getGuiLeft()) {
                event.setCompact(true);
            }
        }
    }

    /** Left of the inventory, or right of it when the recipe book is open; -1 when there is no room. */
    private static int panelX(AbstractContainerScreen<?> screen) {
        int left = screen.getGuiLeft() - WIDTH - 3;
        boolean recipes = screen instanceof InventoryScreen inventory && inventory.getRecipeBookComponent().isVisible();
        if (!recipes && left >= 2) {
            return left;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        boolean effects = screen instanceof InventoryScreen && player != null && !player.getActiveEffects().isEmpty();
        int right = screen.getGuiLeft() + screen.getXSize() + (effects ? 38 : 3);
        return right + WIDTH <= screen.width - 2 ? right : -1;
    }

    private static void panel(GuiGraphics graphics, LocalPlayer player, int x, int y) {
        Hud.panel(graphics, x, y, WIDTH, HEIGHT);
        Hud.text(graphics, Component.translatable("status.zimovka.title"), x + 7, y + 6, Hud.TEXT);
        body(graphics, x, y + 18);
        air(graphics, player, x, y + 29);
        Hud.separator(graphics, x + 6, y + 51, WIDTH - 12);
        vitality(graphics, x, y + 56);
        Hud.separator(graphics, x + 6, y + 86, WIDTH - 12);
        ailments(graphics, x, y + 90);
    }

    private static void body(GuiGraphics graphics, int x, int y) {
        float body = ClientHealth.bodyTemp();
        BodyState state = BodyState.of(body);
        Hud.icon(graphics, Icon.THERMOMETER, x + 7, y - 1);
        Hud.text(graphics, Component.translatable("status.zimovka.body"), x + 19, y, Hud.FAINT);
        String word = state.text().getString();
        Hud.right(graphics, word, x + 113, y, Hud.bodyColor(state));
        HOVERS.add(new Hover(x + 6, y - 2, WIDTH - 12, 11, List.of(
                Component.translatable("status.zimovka.body_value", word, signed(Math.round(body))))));
    }

    /** What the air is like, with degrees when Cold Sweat would show them. */
    private static void air(GuiGraphics graphics, LocalPlayer player, int x, int y) {
        Surroundings around = ClientHealth.surroundings();
        Icon icon = switch (around) {
            case FREEZING, CHILLY -> Icon.SMALL_SNOWFLAKE;
            case COMFORT, HOT -> Icon.SMALL_SUN;
            case SCORCHING -> Icon.SMALL_FLAME;
        };
        String word = Component.translatable("hud.zimovka.surroundings." + around.name().toLowerCase(Locale.ROOT))
                .getString();
        Hud.icon(graphics, icon, x + 7, y - 1);
        Hud.text(graphics, word, x + 19, y, Hud.surroundingsColor(around));
        if (ColdSweatBridge.readsAirTemperature(player)) {
            Hud.right(graphics, signed(ColdSweatBridge.degrees(ClientHealth.worldTemp())) + " "
                    + ColdSweatBridge.degreeSign(), x + 113, y, Hud.TEXT);
            Component comfort = Component.translatable("status.zimovka.comfort",
                    signed(ColdSweatBridge.degrees(ClientHealth.freezingPoint())),
                    signed(ColdSweatBridge.degrees(ClientHealth.burningPoint())), ColdSweatBridge.degreeSign());
            Hud.text(graphics, Hud.fitted(comfort.getString(), WIDTH - 14), x + 7, y + 11, Hud.FAINT);
        } else {
            Hud.text(graphics, Component.translatable("status.zimovka.thermometer"), x + 19, y + 11, Hud.FAINT);
        }
    }

    /** Immunity, and marks for what the body is going through. */
    private static void vitality(GuiGraphics graphics, int x, int y) {
        PlayerHealth health = ClientHealth.health();
        int immunity = Math.round(health.immunity());
        Hud.icon(graphics, Icon.SHIELD, x + 7, y - 1);
        Hud.text(graphics, Component.translatable("status.zimovka.immunity"), x + 19, y, Hud.FAINT);
        Hud.right(graphics, immunity + "%", x + 113, y, immunity < 40 ? Hud.WARN : Hud.TEXT);
        Hud.experienceBar(graphics, x + 7, y + 10, 106, immunity / 100F);

        int chip = x + 7;
        int chipY = y + 19;
        if (health.wetness() > 0.05F) {
            chip = chip(graphics, chip, chipY, Icon.SMALL_DROPLET, Math.round(health.wetness() * 100) + "%", Hud.COLD,
                    "status.zimovka.wetness");
        }
        int protection = health.protectionSeconds();
        if (protection > 0) {
            chip = chip(graphics, chip, chipY, Icon.BANDAGE, Hud.clock(protection), Hud.GOOD, "status.zimovka.bandaged");
        }
        int medicine = 0;
        for (Medicine remedy : Medicine.values()) {
            medicine = Math.max(medicine, health.medicineSeconds(remedy));
        }
        if (medicine > 0) {
            chip = chip(graphics, chip, chipY, Icon.PILL, Hud.clock(medicine), Hud.TEXT, "status.zimovka.medicine");
        }
        if (ClientHealth.nearHeat()) {
            String warmth = chip == x + 7 ? Component.translatable("status.zimovka.near_heat").getString() : "";
            chip = chip(graphics, chip, chipY, Icon.SMALL_FLAME, warmth, Hud.HOT, "status.zimovka.warming");
        }
        if (chip == x + 7) {
            Hud.text(graphics, Component.translatable("status.zimovka.dry"), chip, chipY, Hud.FAINT);
        }
    }

    /** A small icon with a value, explained on hover; returns where the next one goes. */
    private static int chip(GuiGraphics graphics, int x, int y, Icon icon, String text, int color, String key) {
        Hud.icon(graphics, icon, x, y - 1);
        Hud.text(graphics, text, x + 11, y, color);
        int width = text.isEmpty() ? 9 : 11 + Hud.width(text);
        HOVERS.add(new Hover(x, y - 2, width, 11, List.of(Component.translatable(key))));
        return x + width + 5;
    }

    private static void ailments(GuiGraphics graphics, int x, int y) {
        PlayerHealth health = ClientHealth.health();
        int row = y;
        int free = BOXES;
        if (health.cases().isEmpty()) {
            Hud.icon(graphics, Icon.CHECK, x + 8, row + 2);
            Hud.text(graphics, Component.translatable("status.zimovka.healthy"), x + 20, row + 3, Hud.GOOD);
            row += 14;
        }
        int listed = health.cases().size() > BOXES ? BOXES - 1 : health.cases().size();
        for (Map.Entry<Disease, PlayerHealth.Case> entry : health.cases().entrySet()) {
            if (listed-- == 0) {
                break;
            }
            disease(graphics, x + 4, row, entry.getKey(), entry.getValue(), health);
            row += BOX_STEP;
            free--;
        }
        if (health.cases().size() > BOXES) {
            Component more = Component.translatable("status.zimovka.more", health.cases().size() - BOXES + 1);
            Hud.text(graphics, more, x + 27, row + 6, Hud.FAINT);
            return;
        }
        for (Risk risk : risks(health)) {
            if (free <= 0) {
                break;
            }
            risk(graphics, x + 4, row, risk);
            row += BOX_STEP;
            free--;
        }
    }

    /** A dark box with an icon, a name and, on the second line, a label and a bar. */
    private static void box(GuiGraphics graphics, int x, int y, Icon icon, String name, String label, int labelColor,
                            float fraction, int color) {
        Hud.effectBox(graphics, x, y, BOX_WIDTH, BOX_HEIGHT);
        Hud.icon(graphics, icon, x + 3, y + 3);
        graphics.drawString(Minecraft.getInstance().font, Hud.fitted(name, BOX_WIDTH - 27), x + 23, y + 3, Hud.WHITE);
        graphics.drawString(Minecraft.getInstance().font, label, x + 23, y + 12, labelColor);
        int from = x + 26 + Hud.width(label);
        Hud.bar(graphics, from, y + 15, x + BOX_WIDTH - 13 - from, fraction, color);
    }

    private record Risk(float value, String name, Icon icon) {
    }

    /** What may soon befall the player, the closest first. */
    private static List<Risk> risks(PlayerHealth health) {
        boolean sick = health.has(Disease.COLD) || health.has(Disease.FLU) || health.has(Disease.PNEUMONIA);
        List<Risk> risks = new ArrayList<>();
        risks.add(new Risk(health.chill(), sick ? "complication" : "cold", Icon.SNOWFLAKE));
        // Frostbite and heatstroke the player already has are listed among the ailments.
        if (!health.has(Disease.FROSTBITE)) {
            risks.add(new Risk(health.frost(), "frost", Icon.FROSTBITE));
        }
        if (!health.has(Disease.HEATSTROKE)) {
            risks.add(new Risk(health.heat(), "heat", Icon.SUN));
        }
        risks.removeIf(risk -> risk.value <= 5);
        risks.sort(Comparator.comparingDouble((Risk risk) -> risk.value).reversed());
        return risks;
    }

    private static void risk(GuiGraphics graphics, int x, int y, Risk risk) {
        int color = risk.value > 70 ? Hud.RED : Hud.YELLOW;
        box(graphics, x, y, risk.icon, Component.translatable("hud.zimovka.risk." + risk.name).getString(),
                Component.translatable("status.zimovka.risk_label").getString(), color, risk.value / 100, color);
        HOVERS.add(new Hover(x, y, BOX_WIDTH, BOX_HEIGHT, List.of(
                Component.translatable("status.zimovka.risk." + risk.name),
                Component.literal(Math.round(risk.value) + "%").withStyle(style -> style.withColor(Hud.GRAY)))));
    }

    private static void disease(GuiGraphics graphics, int x, int y, Disease disease, PlayerHealth.Case active,
                                PlayerHealth health) {
        int color = Hud.stageColor(active.stage());
        box(graphics, x, y, Icon.of(disease), disease.displayName().getString(), Hud.roman(active.stage()), color,
                active.severity() / Disease.MAX_SEVERITY, color);
        Hud.trend(graphics, x + BOX_WIDTH - 11, y + 13, active.trend());
        if (health.isTreated(disease)) {
            Hud.icon(graphics, Icon.PILL, x + 14, y);
        }

        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("status.zimovka.stage", disease.displayName(), Hud.roman(active.stage()),
                Math.round(active.severity())));
        lines.add(Component.translatable("disease.zimovka." + disease.id() + ".hint")
                .withStyle(style -> style.withColor(Hud.GRAY)));
        if (health.isTreated(disease)) {
            lines.add(Component.translatable("screen.zimovka.treated").withStyle(style -> style.withColor(Hud.GREEN)));
        }
        HOVERS.add(new Hover(x, y, BOX_WIDTH, BOX_HEIGHT, lines));
    }

    /** A whole number with a proper minus sign. */
    private static String signed(int value) {
        return value < 0 ? "−" + -value : Integer.toString(value);
    }
}
