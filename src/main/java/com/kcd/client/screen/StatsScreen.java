package com.kcd.client.screen;

import com.kcd.rpg.DerivedStats;
import com.kcd.rpg.KcdPlayerData;
import com.kcd.rpg.KcdPlayerManager;
import com.kcd.rpg.RpgLevel;
import com.kcd.rpg.Skill;
import com.kcd.rpg.Stat;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The player statistics screen: primary stats, combat skills, general skills, condition and
 * derived values. Hover an entry to read its description; click to pin it.
 */
public class StatsScreen extends Screen {
    private static final int PANEL_WIDTH = 400;
    private static final int PANEL_HEIGHT = 250;
    private static final int PADDING = 10;
    private static final int COLUMN_GAP = 7;
    private static final int TITLE_Y = 8;
    private static final int HEADER_Y = 24;
    private static final int ROWS_Y = 36;
    private static final int ROW_HEIGHT = 12;
    private static final int CONDITION_HEADER_Y = 102;
    private static final int CONDITION_ROWS_Y = 114;
    private static final int DETAILS_Y = 204;
    private static final int DETAILS_HEIGHT = 38;

    private static final int COLOR_BACKDROP = 0xC0000000;
    private static final int COLOR_PANEL = 0xF0121212;
    private static final int COLOR_PANEL_BORDER = 0xFFB08D57;
    private static final int COLOR_SECTION = 0xFFB08D57;
    private static final int COLOR_TEXT = 0xFFE0E0E0;
    private static final int COLOR_TEXT_BRIGHT = 0xFFFFFFFF;
    private static final int COLOR_TEXT_DIM = 0xFFBDBDBD;
    private static final int COLOR_HIGHLIGHT = 0xFF3A2F1E;
    private static final int COLOR_BAR_BACKGROUND = 0xFF2A2A2A;
    private static final int COLOR_BAR_XP = 0xFFB08D57;
    private static final int COLOR_PERK = 0xFFFFD966;
    private static final int COLOR_DETAILS = 0xFF1A1A1A;

    private static final int COLOR_HEALTH = 0xFFC62828;
    private static final int COLOR_STAMINA = 0xFFD4B02A;
    private static final int COLOR_NOURISHMENT = 0xFFE67E22;
    private static final int COLOR_ENERGY = 0xFF3D8BD9;

    private final List<Entry> entries = new ArrayList<>();
    @Nullable
    private String pinnedId;

    public StatsScreen() {
        super(Component.translatable("kcd.screen.stats.title"));
    }

    /** The game keeps running behind the screen, also in multiplayer. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        // The background blur is applied to everything already drawn, so it has to come first.
        super.render(graphics, mouseX, mouseY, partialTick);

        KcdPlayerData data = KcdPlayerManager.get(player);
        Font font = this.font;

        graphics.fill(0, 0, this.width, this.height, COLOR_BACKDROP);

        // The panel keeps its layout and shrinks as a whole when the window is too small.
        float scale = Mth.clamp(Math.min((this.width - 8) / (float) PANEL_WIDTH,
                (this.height - 8) / (float) PANEL_HEIGHT), 0.1F, 1.0F);
        int panelLeft = (this.width - Math.round(PANEL_WIDTH * scale)) / 2;
        int panelTop = (this.height - Math.round(PANEL_HEIGHT * scale)) / 2;
        int localMouseX = Math.round((mouseX - panelLeft) / scale);
        int localMouseY = Math.round((mouseY - panelTop) / scale);

        graphics.pose().pushPose();
        graphics.pose().translate(panelLeft, panelTop, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        try {
            int panelWidth = PANEL_WIDTH;
            int panelHeight = PANEL_HEIGHT;

            graphics.fill(0, 0, panelWidth, panelHeight, COLOR_PANEL);
            graphics.fill(0, 0, panelWidth, 1, COLOR_PANEL_BORDER);
            graphics.fill(0, panelHeight - 1, panelWidth, panelHeight, COLOR_PANEL_BORDER);
            graphics.fill(0, 0, 1, panelHeight, COLOR_PANEL_BORDER);
            graphics.fill(panelWidth - 1, 0, panelWidth, panelHeight, COLOR_PANEL_BORDER);

            graphics.drawString(font, this.title, PADDING, TITLE_Y, COLOR_SECTION);
            Component level = Component.translatable("kcd.screen.stats.level", data.getMainLevel());
            graphics.drawString(font, level, panelWidth - PADDING - font.width(level), TITLE_Y, COLOR_TEXT);

            int columnWidth = (panelWidth - 2 * PADDING - 2 * COLUMN_GAP) / 3;
            int x0 = PADDING;
            int x1 = x0 + columnWidth + COLUMN_GAP;
            int x2 = x1 + columnWidth + COLUMN_GAP;

            graphics.drawString(font, Component.translatable("kcd.screen.stats.stats"), x0, HEADER_Y, COLOR_SECTION);
            graphics.drawString(font, Component.translatable("kcd.screen.stats.combat"), x1, HEADER_Y, COLOR_SECTION);
            graphics.drawString(font, Component.translatable("kcd.screen.stats.skills"), x2, HEADER_Y, COLOR_SECTION);

            buildEntries(data, x0, x1, x2, ROWS_Y, columnWidth);

            Entry hovered = null;
            for (Entry entry : entries) {
                entry.hovered = isHovered(entry, localMouseX, localMouseY);
                if (entry.hovered) {
                    hovered = entry;
                }
            }
            Entry shown = hovered != null ? hovered : findPinned();

            for (Entry entry : entries) {
                drawEntry(graphics, font, entry, entry == shown);
            }

            drawCondition(graphics, font, data, player, x0, CONDITION_HEADER_Y, CONDITION_ROWS_Y, columnWidth);
            drawDetails(graphics, font, shown, PADDING, DETAILS_Y, panelWidth - 2 * PADDING);
        } finally {
            graphics.pose().popPose();
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (Entry entry : entries) {
            if (entry.hovered) {
                pinnedId = entry.id;
                break;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void buildEntries(KcdPlayerData data, int x0, int x1, int x2, int rowsY, int columnWidth) {
        entries.clear();

        int y = rowsY;
        for (Stat stat : Stat.values()) {
            int level = data.getStatLevel(stat);
            entries.add(new Entry(stat.getSerializedName(), stat.getTranslationKey(), stat.getDescriptionKey(),
                    level, data.getStatXp(stat), RpgLevel.xpToNext(level), data.getStatPerkPoints(stat),
                    x0, y, columnWidth));
            y += ROW_HEIGHT;
        }

        y = rowsY;
        for (Skill skill : Skill.values()) {
            if (skill.getCategory() != Skill.Category.COMBAT) {
                continue;
            }
            int level = data.getSkillLevel(skill);
            entries.add(new Entry(skill.getSerializedName(), skill.getTranslationKey(), skill.getDescriptionKey(),
                    level, data.getSkillXp(skill), RpgLevel.xpToNext(level), data.getSkillPerkPoints(skill),
                    x1, y, columnWidth));
            y += ROW_HEIGHT;
        }

        y = rowsY;
        for (Skill skill : Skill.values()) {
            if (skill.getCategory() != Skill.Category.GENERAL) {
                continue;
            }
            int level = data.getSkillLevel(skill);
            entries.add(new Entry(skill.getSerializedName(), skill.getTranslationKey(), skill.getDescriptionKey(),
                    level, data.getSkillXp(skill), RpgLevel.xpToNext(level), data.getSkillPerkPoints(skill),
                    x2, y, columnWidth));
            y += ROW_HEIGHT;
        }
    }

    private static boolean isHovered(Entry entry, int mouseX, int mouseY) {
        return mouseX >= entry.x - 2 && mouseX <= entry.x + entry.width + 2
                && mouseY >= entry.y - 1 && mouseY <= entry.y + ROW_HEIGHT - 1;
    }

    @Nullable
    private Entry findPinned() {
        if (pinnedId == null) {
            return null;
        }
        for (Entry entry : entries) {
            if (entry.id.equals(pinnedId)) {
                return entry;
            }
        }
        return null;
    }

    private void drawEntry(GuiGraphics graphics, Font font, Entry entry, boolean selected) {
        if (selected) {
            graphics.fill(entry.x - 2, entry.y - 1, entry.x + entry.width + 2, entry.y + ROW_HEIGHT - 1, COLOR_HIGHLIGHT);
        }

        int nameColor = entry.perkPoints > 0 ? COLOR_PERK : COLOR_TEXT;
        graphics.drawString(font, Component.translatable(entry.nameKey), entry.x, entry.y, nameColor);

        String level = Integer.toString(entry.level);
        graphics.drawString(font, level, entry.x + entry.width - font.width(level), entry.y, COLOR_TEXT_BRIGHT);

        int barY = entry.y + 9;
        graphics.fill(entry.x, barY, entry.x + entry.width, barY + 2, COLOR_BAR_BACKGROUND);
        if (entry.xpToNext > 0 && entry.xp > 0) {
            int filled = Mth.clamp(Math.round(entry.width * (entry.xp / (float) entry.xpToNext)), 1, entry.width);
            graphics.fill(entry.x, barY, entry.x + filled, barY + 2, COLOR_BAR_XP);
        }
    }

    private void drawCondition(GuiGraphics graphics, Font font, KcdPlayerData data, LocalPlayer player,
                               int x, int headerY, int rowsY, int width) {
        graphics.drawString(font, Component.translatable("kcd.screen.stats.condition"), x, headerY, COLOR_SECTION);

        int y = rowsY;
        float maxHealth = Math.max(1.0F, player.getMaxHealth());
        y = drawVitalRow(graphics, font, x, y, width, "kcd.vital.health",
                Math.round(player.getHealth()) + "/" + Math.round(maxHealth),
                player.getHealth() / maxHealth, COLOR_HEALTH);

        float staminaCap = Math.max(1.0F, data.getStaminaCap());
        y = drawVitalRow(graphics, font, x, y, width, "kcd.vital.stamina",
                Math.round(data.getStamina()) + "/" + Math.round(staminaCap),
                data.getStamina() / staminaCap, COLOR_STAMINA);

        y = drawVitalRow(graphics, font, x, y, width, "kcd.vital.nourishment",
                Integer.toString(Math.round(data.getNourishment())),
                Math.min(data.getNourishment(), KcdPlayerData.NOURISHMENT_OVEREATING) / KcdPlayerData.NOURISHMENT_OVEREATING,
                COLOR_NOURISHMENT);

        y = drawVitalRow(graphics, font, x, y, width, "kcd.vital.energy",
                Integer.toString(Math.round(data.getEnergy())),
                data.getEnergy() / KcdPlayerData.ENERGY_MAX, COLOR_ENERGY);

        y = drawTextRow(graphics, font, x, y, width, "kcd.derived.carry_capacity",
                Integer.toString(DerivedStats.carryCapacity(data)));
        y = drawTextRow(graphics, font, x, y, width, "kcd.derived.charisma",
                Integer.toString(DerivedStats.charisma(player)));
        drawTextRow(graphics, font, x, y, width, "kcd.derived.speed",
                "+" + Math.round((DerivedStats.speedFactor(data) - 1.0F) * 100.0F) + "%");
    }

    private int drawVitalRow(GuiGraphics graphics, Font font, int x, int y, int width, String nameKey,
                             String value, float fraction, int color) {
        drawTextRow(graphics, font, x, y, width, nameKey, value);

        int barY = y + 9;
        graphics.fill(x, barY, x + width, barY + 2, COLOR_BAR_BACKGROUND);
        int filled = Mth.clamp(Math.round(width * Mth.clamp(fraction, 0.0F, 1.0F)), 0, width);
        if (filled > 0) {
            graphics.fill(x, barY, x + filled, barY + 2, color);
        }
        return y + ROW_HEIGHT;
    }

    private int drawTextRow(GuiGraphics graphics, Font font, int x, int y, int width, String nameKey, String value) {
        graphics.drawString(font, Component.translatable(nameKey), x, y, COLOR_TEXT);
        graphics.drawString(font, value, x + width - font.width(value), y, COLOR_TEXT_BRIGHT);
        return y + ROW_HEIGHT;
    }

    private void drawDetails(GuiGraphics graphics, Font font, @Nullable Entry entry, int x, int y, int width) {
        graphics.fill(x, y, x + width, y + DETAILS_HEIGHT, COLOR_DETAILS);

        int textX = x + 4;
        int textY = y + 3;
        Component description;
        if (entry == null) {
            description = Component.translatable("kcd.screen.stats.hint");
        } else {
            MutableComponent title = Component.translatable(entry.nameKey).withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(" — ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.translatable("kcd.screen.stats.level_value", entry.level).withStyle(ChatFormatting.WHITE));
            if (entry.level >= RpgLevel.MAX) {
                title.append(Component.literal("  "))
                        .append(Component.translatable("kcd.screen.stats.max_level").withStyle(ChatFormatting.GREEN));
            } else {
                title.append(Component.literal("  "))
                        .append(Component.translatable("kcd.screen.stats.xp", entry.xp, entry.xpToNext).withStyle(ChatFormatting.GRAY));
            }
            if (entry.perkPoints > 0) {
                title.append(Component.literal("  "))
                        .append(Component.translatable("kcd.screen.stats.perk_points", entry.perkPoints).withStyle(ChatFormatting.YELLOW));
            }
            graphics.drawString(font, title, textX, textY, COLOR_TEXT_BRIGHT);
            description = Component.translatable(entry.descriptionKey);
            textY += 11;
        }

        // Wrapped to the box: an unwrapped line runs past the panel border.
        List<FormattedCharSequence> lines = font.split(description, width - 8);
        for (int i = 0; i < Math.min(lines.size(), 2); i++) {
            graphics.drawString(font, lines.get(i), textX, textY, COLOR_TEXT_DIM);
            textY += 10;
        }
    }

    /** One selectable row: a stat or a skill. */
    private static final class Entry {
        final String id;
        final String nameKey;
        final String descriptionKey;
        final int level;
        final int xp;
        final int xpToNext;
        final int perkPoints;
        final int x;
        final int y;
        final int width;
        boolean hovered;

        Entry(String id, String nameKey, String descriptionKey, int level, int xp, int xpToNext, int perkPoints,
              int x, int y, int width) {
            this.id = id;
            this.nameKey = nameKey;
            this.descriptionKey = descriptionKey;
            this.level = level;
            this.xp = xp;
            this.xpToNext = xpToNext;
            this.perkPoints = perkPoints;
            this.x = x;
            this.y = y;
            this.width = width;
        }
    }
}
