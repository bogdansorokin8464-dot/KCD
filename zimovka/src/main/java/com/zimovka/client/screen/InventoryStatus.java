package com.zimovka.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.zimovka.ZimovkaMod;
import com.zimovka.client.ClientHealth;
import com.zimovka.client.hud.Fonts;
import com.zimovka.client.hud.Hud;
import com.zimovka.client.hud.Icon;
import com.zimovka.compat.ColdSweatBridge;
import com.zimovka.config.ZimovkaClientConfig;
import com.zimovka.health.BodyState;
import com.zimovka.health.Disease;
import com.zimovka.health.Medicine;
import com.zimovka.health.PlayerHealth;
import com.zimovka.health.Surroundings;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ContainerScreenEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The dark inventory with a panel of temperature and ailments beside it. */
@Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID, value = Dist.CLIENT)
public final class InventoryStatus {
    private static final int WIDTH = 112;
    private static final int HEIGHT = 166;
    private static final int MARGIN = 6;
    private static final int ROWS = 3;
    private static final int ROW = 15;

    /** A row of the panel that explains itself on hover. */
    private record Hover(int x, int y, int width, int height, List<Component> lines) {
    }

    private static final List<Hover> HOVERS = new ArrayList<>();
    /** Left edge of the panel drawn in this frame, or -1. */
    private static int shownX = -1;
    private static int shownY;
    private static boolean pressedOnPanel;

    private InventoryStatus() {
    }

    /** Other mods' inventories have their own layout, so only the vanilla one is redrawn. */
    private static boolean isInventory(Screen screen) {
        return screen.getClass() == InventoryScreen.class;
    }

    @SubscribeEvent
    public static void frame(ScreenEvent.Render.Pre event) {
        HOVERS.clear();
        shownX = -1;
    }

    @SubscribeEvent
    public static void background(ContainerScreenEvent.Render.Background event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (!isInventory(event.getContainerScreen()) || player == null) {
            return;
        }
        InventoryScreen screen = (InventoryScreen) event.getContainerScreen();
        GuiGraphics graphics = event.getGuiGraphics();
        int left = screen.getGuiLeft();
        int top = screen.getGuiTop();
        graphics.flush();
        RenderSystem.disableDepthTest();
        if (ZimovkaClientConfig.DARK_INVENTORY.get()) {
            Hud.image(graphics, Hud.INVENTORY, left - MARGIN, top - MARGIN, 176 + 2 * MARGIN, HEIGHT + 2 * MARGIN);
            // Vanilla drew the player before this; draw it again, on a clean depth buffer.
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, left + 51, top + 75, 30,
                    left + 51 - event.getMouseX(), top + 75 - 50 - event.getMouseY(), player);
        }
        if (ZimovkaClientConfig.STATUS_PANEL.get()) {
            int x = panelX(screen);
            if (x >= 0) {
                shownX = x;
                shownY = top;
                panel(graphics, player, x, top);
            }
        }
    }

    /** Lightens the "Crafting" label, which vanilla draws dark. */
    @SubscribeEvent
    public static void foreground(ContainerScreenEvent.Render.Foreground event) {
        if (isInventory(event.getContainerScreen()) && ZimovkaClientConfig.DARK_INVENTORY.get()) {
            event.getGuiGraphics().drawString(Minecraft.getInstance().font, event.getContainerScreen().getTitle(), 97, 6,
                    0xC8C5BE, false);
        }
    }

    @SubscribeEvent
    public static void tooltip(ScreenEvent.Render.Post event) {
        if (!isInventory(event.getScreen())) {
            return;
        }
        for (Hover hover : HOVERS) {
            if (event.getMouseX() >= hover.x && event.getMouseX() < hover.x + hover.width
                    && event.getMouseY() >= hover.y && event.getMouseY() < hover.y + hover.height) {
                Font font = Minecraft.getInstance().font;
                List<FormattedCharSequence> lines = new ArrayList<>();
                for (Component line : hover.lines) {
                    lines.addAll(font.split(line, 180));
                }
                hint(event.getGuiGraphics(), lines, event.getMouseX(), event.getMouseY(), event.getScreen().width,
                        event.getScreen().height);
                return;
            }
        }
    }

    /** A tooltip without the vanilla shadow, which doubles the thin letters. */
    private static void hint(GuiGraphics graphics, List<FormattedCharSequence> lines, int mouseX, int mouseY,
                             int screenWidth, int screenHeight) {
        Font font = Minecraft.getInstance().font;
        int width = 0;
        for (FormattedCharSequence line : lines) {
            width = Math.max(width, font.width(line));
        }
        int height = lines.size() * 11;
        int x = mouseX + 12 + width + 4 > screenWidth ? Math.max(4, mouseX - 12 - width) : mouseX + 12;
        int y = Math.max(4, Math.min(mouseY - 12, screenHeight - height - 4));
        TooltipRenderUtil.renderTooltipBackground(graphics, x, y, width, height, 400, Hud.TOOLTIP_BACKGROUND,
                Hud.TOOLTIP_BACKGROUND, Hud.TOOLTIP_BORDER_TOP, Hud.TOOLTIP_BORDER_BOTTOM);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 400);
        for (int i = 0; i < lines.size(); i++) {
            graphics.drawString(font, lines.get(i), x, y + i * 11, Hud.WHITE, false);
        }
        graphics.pose().popPose();
    }

    /** A click on the panel must not count as a click outside the inventory, which drops the carried item. */
    @SubscribeEvent
    public static void press(ScreenEvent.MouseButtonPressed.Pre event) {
        pressedOnPanel = isInventory(event.getScreen()) && shownX >= 0
                && event.getMouseX() >= shownX && event.getMouseX() < shownX + WIDTH
                && event.getMouseY() >= shownY && event.getMouseY() < shownY + HEIGHT;
        if (pressedOnPanel) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void release(ScreenEvent.MouseButtonReleased.Pre event) {
        if (pressedOnPanel && isInventory(event.getScreen())) {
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
    private static int panelX(InventoryScreen screen) {
        int left = screen.getGuiLeft() - WIDTH - 8;
        if (!screen.getRecipeBookComponent().isVisible() && left >= 2) {
            return left;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        boolean effects = player != null && !player.getActiveEffects().isEmpty();
        int right = screen.getGuiLeft() + screen.getXSize() + (effects ? 42 : 8);
        return right + WIDTH <= screen.width - 2 ? right : -1;
    }

    private static void panel(GuiGraphics graphics, LocalPlayer player, int x, int y) {
        Hud.image(graphics, Hud.PANEL, x - MARGIN, y - MARGIN, WIDTH + 2 * MARGIN, HEIGHT + 2 * MARGIN);
        Hud.text(graphics, Fonts.caps(Fonts.Face.TITLE, "status.zimovka.title"), x + 8, y + 6, Hud.WHITE, false);
        body(graphics, x, y + 23);
        air(graphics, player, x, y + 44);
        line(graphics, x, y + 73);
        vitality(graphics, x, y + 77);
        line(graphics, x, y + 105);
        ailments(graphics, x, y + 109);
    }

    private static void body(GuiGraphics graphics, int x, int y) {
        float body = ClientHealth.bodyTemp();
        BodyState state = BodyState.of(body);
        int color = state == BodyState.NORMAL ? Hud.WHITE : state.color();
        Hud.icon(graphics, Icon.THERMOMETER, x + 7, y + 2, 14, color);
        caption(graphics, "status.zimovka.body", x + 25, y - 1);
        Hud.text(graphics, Fonts.hud(state.text().getString()), x + 25, y + 8, color, false);
        Hud.right(graphics, Fonts.hud(signed(Math.round(body))), x + 104, y + 8, Hud.GRAY, false);
    }

    private static void air(GuiGraphics graphics, LocalPlayer player, int x, int y) {
        Surroundings around = ClientHealth.surroundings();
        int color = switch (around) {
            case FREEZING, CHILLY -> Hud.COLD;
            case COMFORT -> Hud.WHITE;
            case HOT, SCORCHING -> Hud.HOT;
        };
        Icon icon = switch (around) {
            case FREEZING, CHILLY -> Icon.SNOWFLAKE;
            case COMFORT, HOT -> Icon.SUN;
            case SCORCHING -> Icon.FLAME;
        };
        Component word = Component.translatable("hud.zimovka.surroundings." + around.name().toLowerCase(Locale.ROOT));
        Hud.icon(graphics, icon, x + 8, y + 2, 12, color);
        caption(graphics, "status.zimovka.air", x + 25, y - 1);
        MutableComponent value = Fonts.hud(word.getString());
        if (ColdSweatBridge.readsAirTemperature(player)) {
            MutableComponent degrees = Fonts.hud(signed(ColdSweatBridge.degrees(ClientHealth.worldTemp()))
                    + " " + ColdSweatBridge.degreeSign());
            Hud.text(graphics, degrees, x + 25, y + 8, Hud.WHITE, false);
            Hud.right(graphics, value, x + 104, y + 8, color, false);
            Component comfort = Component.translatable("status.zimovka.comfort",
                    signed(ColdSweatBridge.degrees(ClientHealth.freezingPoint())),
                    signed(ColdSweatBridge.degrees(ClientHealth.burningPoint())), ColdSweatBridge.degreeSign());
            Hud.text(graphics, Fonts.hud(comfort.getString()), x + 25, y + 18, Hud.GRAY, false);
        } else {
            Hud.text(graphics, value, x + 25, y + 8, color, false);
            Hud.text(graphics, Fonts.hud(Component.translatable("status.zimovka.thermometer").getString()),
                    x + 25, y + 18, 0xFF6F6D68, false);
        }
    }

    /** Immunity, and marks for what the body is going through. */
    private static void vitality(GuiGraphics graphics, int x, int y) {
        PlayerHealth health = ClientHealth.health();
        Hud.icon(graphics, Icon.SHIELD, x + 9, y, 10, Hud.WHITE);
        caption(graphics, "status.zimovka.immunity", x + 25, y);
        int immunity = Math.round(health.immunity());
        Hud.right(graphics, Fonts.hud(immunity + "%"), x + 104, y, immunity < 40 ? Hud.YELLOW : Hud.WHITE, false);
        Hud.bar(graphics, x + 25, y + 10, 79, 2, immunity / 100F, immunity < 40 ? Hud.YELLOW : Hud.GOOD);

        int chip = x + 8;
        int chipY = y + 16;
        if (health.wetness() > 0.05F) {
            chip = chip(graphics, chip, chipY, Icon.DROPLET, Math.round(health.wetness() * 100) + "%", Hud.COLD);
        }
        int protection = health.protectionSeconds();
        if (protection > 0) {
            chip = chip(graphics, chip, chipY, Icon.WOUND, Hud.clock(protection), Hud.GOOD);
        }
        int medicine = 0;
        for (Medicine remedy : Medicine.values()) {
            medicine = Math.max(medicine, health.medicineSeconds(remedy));
        }
        if (medicine > 0) {
            chip = chip(graphics, chip, chipY, Icon.PILL, Hud.clock(medicine), Hud.WHITE);
        }
        if (ClientHealth.nearHeat()) {
            String warmth = chip == x + 8 ? Component.translatable("status.zimovka.near_heat").getString() : "";
            chip = chip(graphics, chip, chipY, Icon.FLAME, warmth, Hud.HOT);
        }
        if (chip == x + 8) {
            Hud.text(graphics, Fonts.hud(Component.translatable("status.zimovka.dry").getString()), chip, chipY,
                    0xFF6F6D68, false);
        }
    }

    private static int chip(GuiGraphics graphics, int x, int y, Icon icon, String text, int color) {
        Hud.icon(graphics, icon, x, y - 1, 9, color);
        MutableComponent label = Fonts.hud(text);
        Hud.text(graphics, label, x + 11, y, color, false);
        return text.isEmpty() ? x + 14 : x + 16 + (int) Math.ceil(Hud.width(label));
    }

    private static void ailments(GuiGraphics graphics, int x, int y) {
        PlayerHealth health = ClientHealth.health();
        caption(graphics, "status.zimovka.ailments", x + 8, y);
        int row = y + 11;
        int free = ROWS;
        if (health.cases().isEmpty()) {
            Hud.icon(graphics, Icon.CHECK, x + 10, row + 2, 10, Hud.GOOD);
            Hud.text(graphics, Fonts.hud(Component.translatable("status.zimovka.healthy").getString()),
                    x + 25, row + 3, Hud.GOOD, false);
            row += ROW;
            free--;
        }
        int listed = health.cases().size() > ROWS ? ROWS - 1 : health.cases().size();
        for (Map.Entry<Disease, PlayerHealth.Case> entry : health.cases().entrySet()) {
            if (listed-- == 0) {
                break;
            }
            disease(graphics, x, row, entry.getKey(), entry.getValue(), health);
            row += ROW;
            free--;
        }
        if (health.cases().size() > ROWS) {
            Component more = Component.translatable("status.zimovka.more", health.cases().size() - ROWS + 1);
            Hud.text(graphics, Fonts.hud(more.getString()), x + 25, row + 3, Hud.GRAY, false);
            free--;
        }
        for (Risk risk : risks(health)) {
            if (free <= 0) {
                break;
            }
            int color = risk.value > 70 ? Hud.RED : Hud.YELLOW;
            Hud.icon(graphics, risk.icon, x + 9, row + 1, 11, color);
            Component name = Component.translatable("hud.zimovka.risk." + risk.name);
            Hud.text(graphics, fitted(name.getString(), 58), x + 25, row + 3, color, false);
            Hud.right(graphics, Fonts.hud(Math.round(risk.value) + "%"), x + 104, row + 3, color, false);
            HOVERS.add(new Hover(x + 6, row, WIDTH - 12, ROW,
                    List.of(Fonts.hud(Component.translatable("status.zimovka.risk." + risk.name).getString()))));
            row += ROW;
            free--;
        }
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

    private static void disease(GuiGraphics graphics, int x, int y, Disease disease, PlayerHealth.Case active,
                                PlayerHealth health) {
        Hud.tile(graphics, Icon.of(disease), active.stage(), x + 8, y + 1, 13);
        MutableComponent name = fitted(disease.displayName().getString(), 58);
        Hud.text(graphics, name, x + 25, y + 4, Hud.WHITE, false);
        Hud.right(graphics, Fonts.hud(Hud.roman(active.stage())), x + 104, y + 4, Hud.stageColor(active.stage()), false);
        Hud.trend(graphics, x + 85, y + 4, 7, active.trend());
        boolean treated = health.isTreated(disease);
        if (treated) {
            Hud.disc(graphics, x + 20, y + 3, 7, 0xF0101113);
            Hud.icon(graphics, Icon.PILL, x + 17.5F, y + 0.5F, 5, Hud.GOOD);
        }
        List<Component> lines = new ArrayList<>();
        lines.add(Fonts.hud(Component.translatable("status.zimovka.stage", disease.displayName(), Hud.roman(active.stage()),
                Math.round(active.severity())).getString()).withStyle(ChatFormatting.WHITE));
        lines.add(Fonts.hud(Component.translatable("screen.zimovka.guide.cure").getString() + " "
                + Component.translatable(disease.translationKey() + ".cure").getString()).withStyle(ChatFormatting.GRAY));
        if (treated) {
            lines.add(Fonts.hud(Component.translatable("screen.zimovka.treated").getString()).withStyle(ChatFormatting.AQUA));
        }
        HOVERS.add(new Hover(x + 6, y, WIDTH - 12, ROW, lines));
    }

    /** A name squeezed with an ellipsis into the width. */
    private static MutableComponent fitted(String text, int width) {
        MutableComponent full = Fonts.hud(text);
        if (Hud.width(full) <= width) {
            return full;
        }
        int end = text.length() - 1;
        while (end > 1 && Hud.width(Fonts.hud(text.substring(0, end) + "…")) > width) {
            end--;
        }
        return Fonts.hud(text.substring(0, end).stripTrailing() + "…");
    }

    private static void caption(GuiGraphics graphics, String key, int x, int y) {
        Hud.text(graphics, Fonts.caps(Fonts.Face.HUD, key), x, y, Hud.GRAY, false);
    }

    private static void line(GuiGraphics graphics, int x, int y) {
        graphics.fill(x + 8, y, x + WIDTH - 8, y + 1, 0x30F0EDE6);
    }

    /** A whole number with a proper minus sign. */
    private static String signed(int value) {
        return value < 0 ? "−" + -value : Integer.toString(value);
    }
}
