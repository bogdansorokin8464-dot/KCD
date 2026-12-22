package com.zimovka.client.screen;

import com.zimovka.client.ClientHealth;
import com.zimovka.client.ClientSetup;
import com.zimovka.client.hud.BodyState;
import com.zimovka.client.hud.Hud;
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
    private static final int BOOK_WIDTH = 256;
    private static final int BOOK_HEIGHT = 220;

    private static final int TITLE = 0xFFF2D27A;
    private static final int TEXT = 0xFFE8E0D0;
    private static final int FADED = 0xFFA89C88;
    private static final int GOOD = 0xFF8CD070;
    private static final int BAD = 0xFFE8705C;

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
        left = (width - BOOK_WIDTH) / 2;
        top = (height - BOOK_HEIGHT) / 2;
        addRenderableWidget(new TabButton(left + 14, top + 13, Tab.STATUS));
        addRenderableWidget(new TabButton(left + 92, top + 13, Tab.GUIDE));
        if (tab == Tab.GUIDE) {
            for (Disease disease : Disease.values()) {
                addRenderableWidget(new DiseaseButton(left + 14, top + 36 + disease.ordinal() * 24, disease));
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
        graphics.blit(BACKGROUND, left, top, 0, 0, BOOK_WIDTH, BOOK_HEIGHT);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (tab == Tab.STATUS) {
            renderStatus(graphics);
        } else {
            renderGuide(graphics);
        }
    }

    private void renderStatus(GuiGraphics graphics) {
        Player player = minecraft.player;
        PlayerHealth health = ClientHealth.health();
        float body = ClientHealth.bodyTemp();
        BodyState state = BodyState.of(body);
        int x = left + 16;
        int y = top + 36;

        line(graphics, Component.translatable("screen.zimovka.body", state.text(), String.format(Locale.ROOT, "%+d", Math.round(body))),
                x, y, state.color());
        line(graphics, Component.translatable("screen.zimovka.around", Component.translatable("hud.zimovka.surroundings."
                + ClientHealth.surroundings().name().toLowerCase(Locale.ROOT))), x, y + 10, TEXT);
        line(graphics, Component.translatable("screen.zimovka.immunity", Math.round(health.immunity())), x, y + 20, TEXT);
        line(graphics, Component.translatable("screen.zimovka.wetness", Math.round(health.wetness() * 100)), x + 140, y, TEXT);
        if (player != null) {
            line(graphics, Component.translatable("screen.zimovka.food", player.getFoodData().getFoodLevel()), x + 140, y + 10, TEXT);
        }

        // What helps the body fight back.
        line(graphics, Component.translatable("screen.zimovka.helps"), x, y + 34, TITLE);
        float exposure = ClientHealth.exposureTemp();
        boolean warm = HealthLogic.isWarm(exposure, health.wetness());
        boolean fed = player != null && HealthLogic.isFed(player.getFoodData().getFoodLevel());
        boolean rest = HealthLogic.isResting(health, exposure, ClientHealth.nearHeat());
        check(graphics, "screen.zimovka.helps.warm", warm, x, y + 44);
        check(graphics, "screen.zimovka.helps.fed", fed, x + 70, y + 44);
        check(graphics, "screen.zimovka.helps.rest", rest, x + 140, y + 44);
        graphics.fill(x, y + 56, x + 224, y + 57, 0x60C6AC80);

        int row = y + 61;
        if (health.cases().isEmpty()) {
            line(graphics, Component.translatable("screen.zimovka.healthy"), x, row, GOOD);
            wrapped(graphics, Component.translatable("screen.zimovka.healthy.tip"), x, row + 12, 224, FADED);
            return;
        }
        int shown = 0;
        for (Map.Entry<Disease, PlayerHealth.Case> entry : health.cases().entrySet()) {
            if (shown++ == 4) {
                line(graphics, Component.translatable("hud.zimovka.more", health.cases().size() - 4), x, row, FADED);
                break;
            }
            Disease disease = entry.getKey();
            PlayerHealth.Case active = entry.getValue();
            Hud.diseaseIcon(graphics, disease, x, row + 2);
            line(graphics, Component.translatable("screen.zimovka.case", disease.displayName(), "I".repeat(active.stage()),
                    Math.round(active.severity())), x + 20, row, Hud.stageColor(active.stage()));
            Hud.trend(graphics, x + 219, row + 2, active.trend());
            String direction = active.trend() > 0.001F ? "worse" : active.trend() < -0.001F ? "better" : "same";
            Component hint = health.isTreated(disease) ? Component.translatable("screen.zimovka.treated")
                    : Component.translatable("disease.zimovka." + disease.id() + ".hint");
            line(graphics, Component.translatable("screen.zimovka.trend." + direction).append(" · ").append(hint),
                    x + 20, row + 10, FADED);
            row += 24;
        }
    }

    private void renderGuide(GuiGraphics graphics) {
        int x = left + 42;
        int y = top + 36;
        int textWidth = 198;
        line(graphics, selected.displayName(), x, y, TITLE);
        y += 12;
        for (String part : List.of("cause", "symptoms", "cure")) {
            Component label = Component.translatable("screen.zimovka.guide." + part);
            Component body = Component.translatable(selected.translationKey() + "." + part);
            y = wrapped(graphics, label.copy().withStyle(style -> style.withColor(0xF2B066)).append(" ")
                    .append(body.copy().withStyle(style -> style.withColor(TEXT & 0xFFFFFF))), x, y, textWidth, TEXT) + 3;
        }
        // Recipes of the remedies, read from the loaded recipes so datapack changes show up.
        int recipeY = top + 190;
        int recipeX = x;
        for (Medicine medicine : remedies(selected)) {
            recipeX = recipe(graphics, medicine, recipeX, recipeY) + 8;
        }
    }

    private static List<Medicine> remedies(Disease disease) {
        return switch (disease) {
            case COLD -> List.of(Medicine.HERBAL_TEA);
            case FLU -> List.of(Medicine.HERBAL_TEA, Medicine.FEVER_PILLS);
            case PNEUMONIA -> List.of(Medicine.ANTIBIOTICS);
            case FROSTBITE -> List.of(Medicine.FROSTBITE_SALVE);
            case HEATSTROKE -> List.of(Medicine.FEVER_PILLS);
            case POISONING -> List.of(Medicine.ACTIVATED_CHARCOAL);
            case INFECTION -> List.of(Medicine.ANTISEPTIC, Medicine.ANTIBIOTICS);
        };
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
        graphics.drawString(font, ">", cursor + 2, y + 4, FADED, true);
        cursor += 10;
        ItemStack result = recipe.get().getResultItem(minecraft.level.registryAccess());
        graphics.renderItem(result, cursor, y);
        graphics.renderItemDecorations(font, result, cursor, y);
        return cursor + 16;
    }

    private void check(GuiGraphics graphics, String key, boolean met, int x, int y) {
        Component mark = Component.literal(met ? "+ " : "- ").append(Component.translatable(key));
        line(graphics, mark, x, y, met ? GOOD : BAD);
    }

    private void line(GuiGraphics graphics, Component text, int x, int y, int color) {
        graphics.drawString(font, text, x, y, color, true);
    }

    /** Draws wrapped text and returns the y below it. */
    private int wrapped(GuiGraphics graphics, Component text, int x, int y, int maxWidth, int color) {
        for (FormattedCharSequence part : font.split(text, maxWidth)) {
            graphics.drawString(font, part, x, y, color, true);
            y += 10;
        }
        return y;
    }

    private class TabButton extends AbstractButton {
        private final Tab target;

        TabButton(int x, int y, Tab target) {
            super(x, y, 76, 16, Component.translatable("screen.zimovka.tab." + target.name().toLowerCase(Locale.ROOT)));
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
            int border = isHoveredOrFocused() ? 0xFFEACC88 : current ? 0xFFB68E50 : 0xFF120D0A;
            graphics.fill(getX(), getY(), getX() + width, getY() + height, border);
            graphics.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, current ? 0xFF6E5438 : 0xFF34231A);
            graphics.drawCenteredString(font, getMessage(), getX() + width / 2, getY() + 4, current ? TITLE : TEXT);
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
            Hud.image(graphics, Hud.PATCH, getX(), getY(), 22, 22);
            if (selected == disease || isHoveredOrFocused()) {
                graphics.renderOutline(getX(), getY(), 22, 22, selected == disease ? 0xFFEACC88 : 0xFF8A7458);
            }
            Hud.diseaseIcon(graphics, disease, getX() + 3, getY() + 3);
        }

        @Override
        public void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
