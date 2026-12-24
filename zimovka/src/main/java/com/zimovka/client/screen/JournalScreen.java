package com.zimovka.client.screen;

import com.zimovka.client.ClientHealth;
import com.zimovka.client.ClientSetup;
import com.zimovka.client.hud.Hud;
import com.zimovka.client.hud.Icon;
import com.zimovka.compat.ColdSweatBridge;
import com.zimovka.health.BodyState;
import com.zimovka.health.Disease;
import com.zimovka.health.HealthLogic;
import com.zimovka.health.Medicine;
import com.zimovka.health.PlayerHealth;
import com.zimovka.health.Surroundings;
import com.zimovka.registry.ModItems;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** The health diary: how the player is doing, and a guide to every disease and its remedy. */
public class JournalScreen extends Screen {
    public static final int WIDTH = 256;
    public static final int HEIGHT = 220;
    private static final int AILMENTS = 4;

    private enum Tab {
        STATUS, GUIDE
    }

    private static Tab tab = Tab.STATUS;
    private static Disease selected = Disease.COLD;

    private int left;
    private int top;
    /** The item under the pointer in this frame. */
    @Nullable
    private ItemStack hovered;

    public JournalScreen() {
        super(Component.translatable("screen.zimovka.journal"));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        addRenderableWidget(new TabButton(left + 108, top + 4, 66, Tab.STATUS));
        addRenderableWidget(new TabButton(left + 176, top + 4, 72, Tab.GUIDE));
        if (tab == Tab.GUIDE) {
            for (Disease disease : Disease.values()) {
                addRenderableWidget(new DiseaseButton(left + 9, top + 25 + disease.ordinal() * 25, disease));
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
        hovered = null;
        renderBackground(graphics);
        Hud.panel(graphics, left, top, WIDTH, HEIGHT);
        Hud.text(graphics, title, left + 8, top + 9, Hud.TEXT);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (tab == Tab.STATUS) {
            renderStatus(graphics);
        } else {
            renderGuide(graphics, mouseX, mouseY);
        }
        if (hovered != null) {
            graphics.renderTooltip(font, hovered, mouseX, mouseY);
        }
    }

    private void renderStatus(GuiGraphics graphics) {
        Player player = minecraft.player;
        if (player == null) {
            return;
        }
        PlayerHealth health = ClientHealth.health();
        BodyState state = BodyState.of(ClientHealth.bodyTemp());
        int x = left + 8;
        int y = top + 28;

        value(graphics, Icon.THERMOMETER, x, y, "status.zimovka.body", state.text().getString(), Hud.bodyColor(state));
        Surroundings around = ClientHealth.surroundings();
        String air = Component.translatable("hud.zimovka.surroundings." + around.name().toLowerCase(Locale.ROOT))
                .getString();
        if (ColdSweatBridge.readsAirTemperature(player)) {
            int degrees = ColdSweatBridge.degrees(ClientHealth.worldTemp());
            air += " " + (degrees < 0 ? "−" + -degrees : degrees) + " " + ColdSweatBridge.degreeSign();
        }
        Icon weather = switch (around) {
            case FREEZING, CHILLY -> Icon.SMALL_SNOWFLAKE;
            case COMFORT, HOT -> Icon.SMALL_SUN;
            case SCORCHING -> Icon.SMALL_FLAME;
        };
        value(graphics, weather, x, y + 12, "status.zimovka.air", air, Hud.surroundingsColor(around));
        value(graphics, Icon.SHIELD, x + 132, y, "status.zimovka.immunity", Math.round(health.immunity()) + "%",
                health.immunity() < 40 ? Hud.WARN : Hud.TEXT);
        value(graphics, Icon.SMALL_DROPLET, x + 132, y + 12, "status.zimovka.wetness",
                Math.round(health.wetness() * 100) + "%", health.wetness() > 0.5F ? Hud.COLD : Hud.TEXT);
        if (health.acclimation() > 0.05F) {
            value(graphics, Icon.SMALL_SNOWFLAKE, x, y + 24, "screen.zimovka.helps.acclimated",
                    Math.round(health.acclimation() * 100) + "%", Hud.TEXT);
        }

        // What helps the body fight back.
        Hud.text(graphics, Component.translatable("screen.zimovka.helps"), x, top + 54, Hud.TEXT);
        float exposure = ClientHealth.exposureTemp();
        boolean warm = HealthLogic.isWarm(exposure, health.wetness());
        boolean fed = HealthLogic.isFed(player.getFoodData().getFoodLevel());
        boolean rest = HealthLogic.isResting(health, exposure, ClientHealth.nearHeat());
        int check = check(graphics, "screen.zimovka.helps.warm", warm, x, top + 66);
        check = check(graphics, "screen.zimovka.helps.fed", fed, check, top + 66);
        check(graphics, "screen.zimovka.helps.rest", rest, check, top + 66);
        Hud.separator(graphics, left + 7, top + 78, WIDTH - 14);

        int row = top + 83;
        if (!health.survivedAll().isEmpty()) {
            Hud.text(graphics, Component.translatable("screen.zimovka.chronicle"), x, row, Hud.FAINT);
            StringBuilder line = new StringBuilder();
            health.survivedAll().forEach((disease, times) -> {
                if (line.length() > 0) line.append(", ");
                line.append(Component.translatable("screen.zimovka.chronicle.line",
                        disease.displayName().getString(), times).getString());
            });
            Hud.text(graphics, Component.literal(line.toString()), x, row + 12, Hud.GRAY);
            row += 24;
        }
        if (health.cases().isEmpty()) {
            Hud.icon(graphics, Icon.CHECK, x, row);
            Hud.text(graphics, Component.translatable("screen.zimovka.healthy"), x + 12, row + 1, Hud.GOOD);
            wrapped(graphics, Component.translatable("screen.zimovka.healthy.tip"), x, row + 16, WIDTH - 16, Hud.FAINT);
            return;
        }
        int shown = 0;
        for (Map.Entry<Disease, PlayerHealth.Case> entry : health.cases().entrySet()) {
            if (shown++ == AILMENTS) {
                Hud.text(graphics, Component.translatable("hud.zimovka.more", health.cases().size() - AILMENTS), x + 28,
                        row + 1, Hud.FAINT);
                break;
            }
            disease(graphics, row, entry.getKey(), entry.getValue(), health);
            row += 31;
        }
    }

    private void disease(GuiGraphics graphics, int y, Disease disease, PlayerHealth.Case active, PlayerHealth health) {
        int x = left + 8;
        int color = Hud.stageColor(active.stage());
        Hud.effectBox(graphics, x, y, WIDTH - 16, 29);
        Hud.icon(graphics, Icon.of(disease), x + 6, y + 7);
        graphics.drawString(font, disease.displayName().getString() + " " + Hud.roman(active.stage()), x + 28, y + 5,
                Hud.WHITE);
        Hud.trend(graphics, x + 130, y + 7, active.trend());
        Hud.bar(graphics, x + 142, y + 8, 60, active.severity() / Disease.MAX_SEVERITY, color);
        String severity = Math.round(active.severity()) + "%";
        graphics.drawString(font, severity, x + 234 - font.width(severity), y + 5, Hud.GRAY);
        String direction = active.trend() > 0.001F ? "worse" : active.trend() < -0.001F ? "better" : "same";
        boolean treated = health.isTreated(disease);
        Component hint = treated ? Component.translatable("screen.zimovka.treated")
                : Component.translatable("disease.zimovka." + disease.id() + ".hint");
        graphics.drawString(font, Component.translatable("screen.zimovka.trend." + direction).append(" · ").append(hint),
                x + 28, y + 17, treated ? Hud.GREEN : Hud.GRAY);
    }

    private void renderGuide(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = left + 39;
        int textWidth = 208;
        Hud.text(graphics, selected.displayName(), x, top + 27, Hud.TEXT);
        int y = top + 40;
        for (String part : List.of("cause", "symptoms", "cure")) {
            MutableComponent label = Component.translatable("screen.zimovka.guide." + part)
                    .withStyle(style -> style.withColor(Hud.FAINT));
            Component body = Component.translatable(selected.translationKey() + "." + part)
                    .withStyle(style -> style.withColor(Hud.TEXT));
            y = wrapped(graphics, label.append(" ").append(body), x, y, textWidth, Hud.TEXT) + 5;
        }
        // Recipes of the remedies, read from the loaded recipes so datapack changes show up.
        Hud.separator(graphics, x, top + 165, textWidth);
        Hud.text(graphics, Component.translatable("screen.zimovka.guide.recipes"), x, top + 171, Hud.FAINT);
        int recipeX = x + 1;
        for (Medicine medicine : Medicine.remedies(selected)) {
            recipeX = recipe(graphics, medicine, recipeX, top + 184, mouseX, mouseY) + 10;
        }
    }

    /** Draws "ingredients > result" in slots and returns where it ends. */
    private int recipe(GuiGraphics graphics, Medicine medicine, int x, int y, int mouseX, int mouseY) {
        if (minecraft.level == null) {
            return x;
        }
        Optional<? extends Recipe<?>> recipe = minecraft.level.getRecipeManager()
                .byKey(new ResourceLocation("zimovka", medicine.id()));
        if (recipe.isEmpty()) {
            item(graphics, new ItemStack(ModItems.of(medicine)), x, y, mouseX, mouseY);
            return x + 18;
        }
        int cursor = x;
        for (Ingredient ingredient : recipe.get().getIngredients()) {
            ItemStack[] options = ingredient.getItems();
            if (options.length > 0) {
                // Cycles through the alternatives of tags, one a second.
                item(graphics, options[(int) (Util.getMillis() / 1000 % options.length)], cursor, y, mouseX, mouseY);
                cursor += 18;
            }
        }
        Hud.text(graphics, "→", cursor + 1, y + 4, Hud.TEXT);
        cursor += 11;
        item(graphics, recipe.get().getResultItem(minecraft.level.registryAccess()), cursor, y, mouseX, mouseY);
        return cursor + 18;
    }

    private void item(GuiGraphics graphics, ItemStack stack, int x, int y, int mouseX, int mouseY) {
        Hud.slot(graphics, x, y);
        graphics.renderItem(stack, x, y);
        graphics.renderItemDecorations(font, stack, x, y);
        if (mouseX >= x - 1 && mouseX < x + 17 && mouseY >= y - 1 && mouseY < y + 17) {
            AbstractContainerScreen.renderSlotHighlight(graphics, x, y, 0);
            hovered = stack;
        }
    }

    /** "Label: value" with a small icon before it. */
    private void value(GuiGraphics graphics, Icon icon, int x, int y, String key, String value, int color) {
        Hud.icon(graphics, icon, x, y - 1);
        Component label = Component.translatable(key).append(": ");
        Hud.text(graphics, label, x + 12, y, Hud.FAINT);
        Hud.text(graphics, value, x + 12 + font.width(label), y, color);
    }

    /** A check mark or a cross and a word; returns where the next one goes. */
    private int check(GuiGraphics graphics, String key, boolean met, int x, int y) {
        Hud.icon(graphics, met ? Icon.CHECK : Icon.CROSS, x, y - 1);
        Component label = Component.translatable(key);
        Hud.text(graphics, label, x + 12, y, met ? Hud.GOOD : Hud.BAD);
        return x + 26 + font.width(label);
    }

    /** Draws wrapped text and returns the y below it. */
    private int wrapped(GuiGraphics graphics, Component text, int x, int y, int maxWidth, int color) {
        for (FormattedCharSequence part : font.split(text, maxWidth)) {
            graphics.drawString(font, part, x, y, color, false);
            y += 10;
        }
        return y;
    }

    /** A button that stays lit while its page is open. */
    private class TabButton extends Button {
        private final Tab target;

        TabButton(int x, int y, int width, Tab target) {
            super(x, y, width, 18, Component.translatable("screen.zimovka.tab." + target.name().toLowerCase(Locale.ROOT)),
                    button -> {
                        tab = target;
                        rebuildWidgets();
                    }, DEFAULT_NARRATION);
            this.target = target;
        }

        @Override
        public boolean isHoveredOrFocused() {
            return tab == target || super.isHoveredOrFocused();
        }
    }

    /** A disease in a slot, with the frame of the hotbar around the chosen one. */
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
            Hud.well(graphics, getX(), getY(), width, height);
            Hud.icon(graphics, Icon.of(disease), getX() + 3, getY() + 3);
            if (selected == disease) {
                Hud.selection(graphics, getX() - 1, getY() - 1);
            } else if (isHoveredOrFocused()) {
                graphics.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, 0x80FFFFFF);
            }
        }

        @Override
        public void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
