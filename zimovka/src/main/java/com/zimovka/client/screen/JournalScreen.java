package com.zimovka.client.screen;

import com.zimovka.client.ClientHealth;
import com.zimovka.client.ClientSetup;
import com.zimovka.client.hud.Fonts;
import com.zimovka.client.hud.Hud;
import com.zimovka.client.hud.Icon;
import com.zimovka.compat.ColdSweatBridge;
import com.zimovka.health.BodyState;
import com.zimovka.health.Disease;
import com.zimovka.health.HealthLogic;
import com.zimovka.health.Medicine;
import com.zimovka.health.PlayerHealth;
import com.zimovka.registry.ModItems;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** The health diary: how the player is doing, and a guide to every disease and its remedy. */
public class JournalScreen extends Screen {
    private static final ResourceLocation BACKGROUND = new ResourceLocation("zimovka", "textures/gui/journal.png");
    public static final int WIDTH = 256;
    public static final int HEIGHT = 220;
    private static final int MARGIN = 6;
    private static final int TEXT = 0xFFD9D5CC;

    private enum Tab {
        STATUS, GUIDE
    }

    private static Tab tab = Tab.STATUS;
    private static Disease selected = Disease.COLD;

    private int left;
    private int top;

    public JournalScreen() {
        super(Component.translatable("screen.zimovka.journal"));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        addRenderableWidget(new TabButton(left + 124, top + 10, 58, Tab.STATUS));
        addRenderableWidget(new TabButton(left + 186, top + 10, 60, Tab.GUIDE));
        if (tab == Tab.GUIDE) {
            for (Disease disease : Disease.values()) {
                addRenderableWidget(new DiseaseButton(left + 12, top + 36 + disease.ordinal() * 25, disease));
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ClientSetup.JOURNAL.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        Hud.image(graphics, BACKGROUND, left - MARGIN, top - MARGIN, WIDTH + 2 * MARGIN, HEIGHT + 2 * MARGIN);
        Hud.text(graphics, Fonts.caps(Fonts.Face.TITLE, title), left + 12, top + 12, Hud.WHITE, false);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (tab == Tab.STATUS) {
            renderStatus(graphics);
        } else {
            renderGuide(graphics);
        }
    }

    private void renderStatus(GuiGraphics graphics) {
        Player player = minecraft.player;
        if (player == null) {
            return;
        }
        PlayerHealth health = ClientHealth.health();
        BodyState state = BodyState.of(ClientHealth.bodyTemp());
        int x = left + 12;
        int y = top + 37;

        value(graphics, Icon.THERMOMETER, x, y, "status.zimovka.body",
                state.text().getString(), state == BodyState.NORMAL ? Hud.WHITE : state.color());
        String around = Component.translatable("hud.zimovka.surroundings."
                + ClientHealth.surroundings().name().toLowerCase(Locale.ROOT)).getString();
        if (ColdSweatBridge.readsAirTemperature(player)) {
            int degrees = ColdSweatBridge.degrees(ClientHealth.worldTemp());
            around += " " + (degrees < 0 ? "−" + -degrees : degrees) + " " + ColdSweatBridge.degreeSign();
        }
        value(graphics, Icon.SNOWFLAKE, x, y + 12, "status.zimovka.air", around, Hud.WHITE);
        value(graphics, Icon.SHIELD, x + 132, y, "status.zimovka.immunity", Math.round(health.immunity()) + "%",
                health.immunity() < 40 ? Hud.YELLOW : Hud.WHITE);
        value(graphics, Icon.DROPLET, x + 132, y + 12, "status.zimovka.wetness",
                Math.round(health.wetness() * 100) + "%", health.wetness() > 0.5F ? Hud.COLD : Hud.WHITE);

        // What helps the body fight back.
        hud(graphics, Component.translatable("screen.zimovka.helps"), x, y + 28, Hud.GRAY);
        float exposure = ClientHealth.exposureTemp();
        boolean warm = HealthLogic.isWarm(exposure, health.wetness());
        boolean fed = HealthLogic.isFed(player.getFoodData().getFoodLevel());
        boolean rest = HealthLogic.isResting(health, exposure, ClientHealth.nearHeat());
        check(graphics, "screen.zimovka.helps.warm", warm, x, y + 40);
        check(graphics, "screen.zimovka.helps.fed", fed, x + 70, y + 40);
        check(graphics, "screen.zimovka.helps.rest", rest, x + 140, y + 40);
        graphics.fill(x, y + 53, x + 232, y + 54, 0x30F0EDE6);

        int row = y + 58;
        if (health.cases().isEmpty()) {
            Hud.icon(graphics, Icon.CHECK, x, row - 1, 10, Hud.GOOD);
            hud(graphics, Component.translatable("screen.zimovka.healthy"), x + 14, row, Hud.GOOD);
            wrapped(graphics, Component.translatable("screen.zimovka.healthy.tip"), x, row + 14, 232, Hud.GRAY);
            return;
        }
        int shown = 0;
        for (Map.Entry<Disease, PlayerHealth.Case> entry : health.cases().entrySet()) {
            if (shown++ == 4) {
                hud(graphics, Component.translatable("hud.zimovka.more", health.cases().size() - 4), x + 24, row - 2, Hud.GRAY);
                break;
            }
            disease(graphics, x, row, entry.getKey(), entry.getValue(), health);
            row += 29;
        }
    }

    private void disease(GuiGraphics graphics, int x, int y, Disease disease, PlayerHealth.Case active, PlayerHealth health) {
        Hud.tile(graphics, Icon.of(disease), active.stage(), x, y, 20);
        MutableComponent name = Fonts.hud(disease.displayName().getString() + "  " + Hud.roman(active.stage()));
        Hud.text(graphics, name, x + 26, y + 1, Hud.WHITE, false);
        Hud.bar(graphics, x + 130, y + 4, 80, 3, active.severity() / Disease.MAX_SEVERITY, Hud.stageColor(active.stage()));
        Hud.right(graphics, Fonts.hud(Math.round(active.severity()) + "%"), x + 232, y + 1, Hud.GRAY, false);
        Hud.trend(graphics, x + 118, y + 1, 9, active.trend());
        String direction = active.trend() > 0.001F ? "worse" : active.trend() < -0.001F ? "better" : "same";
        Component hint = health.isTreated(disease) ? Component.translatable("screen.zimovka.treated")
                : Component.translatable("disease.zimovka." + disease.id() + ".hint");
        hud(graphics, Component.translatable("screen.zimovka.trend." + direction).append(" · ").append(hint),
                x + 26, y + 12, health.isTreated(disease) ? Hud.GOOD : Hud.GRAY);
    }

    private void renderGuide(GuiGraphics graphics) {
        int x = left + 44;
        int y = top + 36;
        int textWidth = 200;
        Hud.text(graphics, Fonts.caps(Fonts.Face.TITLE, selected.displayName()), x, y, Hud.WHITE, false);
        y += 15;
        for (String part : List.of("cause", "symptoms", "cure")) {
            MutableComponent label = Component.translatable("screen.zimovka.guide." + part)
                    .withStyle(style -> style.withColor(Hud.GRAY & 0xFFFFFF));
            Component body = Component.translatable(selected.translationKey() + "." + part)
                    .withStyle(style -> style.withColor(TEXT & 0xFFFFFF));
            y = wrapped(graphics, label.append(" ").append(body), x, y, textWidth, TEXT) + 4;
        }
        // Recipes of the remedies, read from the loaded recipes so datapack changes show up.
        graphics.fill(x, top + 172, x + textWidth, top + 173, 0x30F0EDE6);
        hud(graphics, Component.translatable("screen.zimovka.guide.recipes"), x, top + 177, Hud.GRAY);
        int recipeX = x;
        for (Medicine medicine : Medicine.remedies(selected)) {
            recipeX = recipe(graphics, medicine, recipeX, top + 191) + 8;
        }
    }

    /** Draws "ingredients > result" and returns where it ends. */
    private int recipe(GuiGraphics graphics, Medicine medicine, int x, int y) {
        if (minecraft.level == null) {
            return x;
        }
        Optional<? extends Recipe<?>> recipe = minecraft.level.getRecipeManager()
                .byKey(new ResourceLocation("zimovka", medicine.id()));
        if (recipe.isEmpty()) {
            graphics.renderItem(new ItemStack(ModItems.of(medicine)), x, y);
            return x + 16;
        }
        int cursor = x;
        for (Ingredient ingredient : recipe.get().getIngredients()) {
            ItemStack[] options = ingredient.getItems();
            if (options.length > 0) {
                // Cycles through the alternatives of tags, one a second.
                graphics.renderItem(options[(int) (Util.getMillis() / 1000 % options.length)], cursor, y);
                cursor += 15;
            }
        }
        hud(graphics, Component.literal("→"), cursor + 1, y + 4, Hud.GRAY);
        cursor += 10;
        ItemStack result = recipe.get().getResultItem(minecraft.level.registryAccess());
        graphics.renderItem(result, cursor, y);
        graphics.renderItemDecorations(font, result, cursor, y);
        return cursor + 16;
    }

    private void value(GuiGraphics graphics, Icon icon, int x, int y, String key, String value, int color) {
        Hud.icon(graphics, icon, x, y - 1, 9, color);
        MutableComponent label = Fonts.hud(Component.translatable(key).getString() + ": ");
        Hud.text(graphics, label, x + 13, y, Hud.GRAY, false);
        Hud.text(graphics, Fonts.hud(value), x + 13 + Hud.width(label), y, color, false);
    }

    private void check(GuiGraphics graphics, String key, boolean met, int x, int y) {
        if (met) {
            Hud.icon(graphics, Icon.CHECK, x, y - 1, 9, Hud.GOOD);
        } else {
            graphics.fill(x + 1, y + 3, x + 8, y + 4, Hud.RED);
        }
        hud(graphics, Component.translatable(key), x + 13, y, met ? Hud.GOOD : Hud.RED);
    }

    private void hud(GuiGraphics graphics, Component text, int x, int y, int color) {
        Hud.text(graphics, text.copy().withStyle(Fonts.style(Fonts.Face.HUD)), x, y, color, false);
    }

    /** Draws wrapped text and returns the y below it. */
    private int wrapped(GuiGraphics graphics, Component text, int x, int y, int maxWidth, int color) {
        for (FormattedCharSequence part : font.split(text.copy().withStyle(Fonts.style(Fonts.Face.HUD)), maxWidth)) {
            graphics.drawString(font, part, x, y, color, false);
            y += 10;
        }
        return y;
    }

    private class TabButton extends AbstractButton {
        private final Tab target;

        TabButton(int x, int y, int width, Tab target) {
            super(x, y, width, 14, Component.translatable("screen.zimovka.tab." + target.name().toLowerCase(Locale.ROOT)));
            this.target = target;
        }

        @Override
        public void onPress() {
            tab = target;
            rebuildWidgets();
        }

        @Override
        public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            boolean current = tab == target;
            int color = current || isHoveredOrFocused() ? Hud.WHITE : Hud.GRAY;
            Hud.centered(graphics, Fonts.caps(Fonts.Face.HUD, getMessage()), getX() + width / 2F, getY() + 3, color, false);
            if (current) {
                graphics.fill(getX() + 4, getY() + 13, getX() + width - 4, getY() + 14, Hud.WHITE);
            }
        }

        @Override
        public void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    private class DiseaseButton extends AbstractButton {
        private final Disease disease;

        DiseaseButton(int x, int y, Disease disease) {
            super(x, y, 22, 22, disease.displayName());
            this.disease = disease;
        }

        @Override
        public void onPress() {
            selected = disease;
        }

        @Override
        public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            boolean current = selected == disease;
            Hud.image(graphics, Hud.TILE, getX(), getY(), 22F, 22F,
                    current ? 0xFFC0413F : isHoveredOrFocused() ? 0xFF55575D : 0xFF34363B);
            Hud.icon(graphics, Icon.of(disease), getX() + 4, getY() + 4, 14, current ? Hud.WHITE : Hud.GRAY);
        }

        @Override
        public void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
