package com.zimovka.client.hud;

import com.zimovka.voice.Thought;
import com.zimovka.voice.Tone;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The thought of the character above the hotbar, in italics on a strip of the chat's background. Its
 * letters appear one by one and move with the mood: they shiver in the cold, swim in the heat, throb
 * with pain, sway with sickness and droop with hunger.
 */
public final class ThoughtOverlay implements IGuiOverlay {
    public static final ThoughtOverlay INSTANCE = new ThoughtOverlay();

    private static final int MAX_WIDTH = 250;
    private static final int LINE = 11;
    private static final float LETTERS_PER_TICK = 1.3F;
    private static final int FADE = 16;
    private static final RandomSource RANDOM = RandomSource.create();

    @Nullable
    private static Thought thought;
    private static String text = "";
    private static int age;
    private static int lifetime;

    private ThoughtOverlay() {
    }

    /** Says a new thought unless something as urgent is still being said; returns whether it did. */
    public static boolean offer(Thought next) {
        boolean speaking = thought != null && age < lifetime - FADE;
        if (speaking && (!next.urgent() || thought.urgent())) {
            return false;
        }
        show(next, RANDOM.nextInt(next.lines()));
        return true;
    }

    /** Says the given line of a thought at once. */
    public static void show(Thought next, int line) {
        thought = next;
        text = I18n.get(next.key(line));
        age = 0;
        lifetime = Mth.ceil(text.length() / LETTERS_PER_TICK) + 45 + text.length() + FADE;
    }

    public static void clear() {
        thought = null;
    }

    public static void tick() {
        if (thought != null && ++age > lifetime) {
            thought = null;
        }
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        if (thought == null || minecraft.options.hideGui) {
            return;
        }
        gui.setupOverlayRenderState(true, false);
        Font font = minecraft.font;
        float time = age + partialTick;
        float fade = Mth.clamp((lifetime - time) / FADE, 0, 1);
        List<String> lines = wrap(text);
        float center = width / 2F;
        // Clear of the message over the hotbar, and higher when the health bars stack up.
        int bars = Math.max(0, Math.max(gui.leftHeight, gui.rightHeight) - 49);
        float top = height - 74 - bars - lines.size() * LINE;
        Tone tone = thought.tone();

        float widest = 0;
        int backdrop = Math.round((minecraft.options.getBackgroundColor(0.5F) >>> 24) * fade * Mth.clamp(time / 8, 0, 1));
        for (int row = 0; row < lines.size(); row++) {
            int span = font.width(letters(lines.get(row)));
            widest = Math.max(widest, span);
            int left = Mth.floor(center - span / 2F) - 3;
            graphics.fill(left, Mth.floor(top) + row * LINE - 2, left + span + 7, Mth.floor(top) + row * LINE + 9, backdrop << 24);
        }
        particles(graphics, tone, time, center, top, widest, lines.size(), fade);

        // A heartbeat for pain: two quick thumps that push the letters apart and light them up.
        float beat = 0;
        if (tone == Tone.PAIN) {
            float phase = (time % 24) / 24;
            beat = bump(phase, 0.08F) + 0.6F * bump(phase, 0.3F);
        }
        float spread = 1 + 0.045F * beat;
        List<Letter> placed = new ArrayList<>();
        int index = 0;
        int word = 0;
        for (int row = 0; row < lines.size(); row++) {
            String line = lines.get(row);
            float x = center - font.width(letters(line)) / 2F;
            float y = top + row * LINE - beat;
            for (int i = 0; i < line.length(); i++, index++) {
                if (line.charAt(i) == ' ') {
                    word++;
                }
                Component letter = letters(line.substring(i, i + 1));
                float appear = Mth.clamp((time - index / LETTERS_PER_TICK) / 4, 0, 1);
                if (appear > 0 && line.charAt(i) != ' ') {
                    placed.add(place(letter, tone, center + (x - center) * spread, y, time, index, word, appear * fade));
                }
                x += font.width(letter);
            }
            index++;
            word++;
        }
        // All the shadows first, so that no shadow ever covers a neighbouring letter.
        int color = brighten(color(tone), 0.4F * beat);
        int shadow = (color & 0xFCFCFC) >> 2;
        for (Letter letter : placed) {
            draw(graphics, font, letter.text, letter.x + 1, letter.y + 1, shadow, letter.alpha);
        }
        for (Letter letter : placed) {
            draw(graphics, font, letter.text, letter.x, letter.y, color, letter.alpha);
        }
    }

    private static void draw(GuiGraphics graphics, Font font, Component text, float x, float y, int color, float alpha) {
        int value = Math.round(255 * Mth.clamp(alpha, 0, 1));
        // The font renderer draws almost transparent colors opaque.
        if (value < 8) {
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.drawString(font, text, 0, 0, value << 24 | color & 0xFFFFFF, false);
        graphics.pose().popPose();
    }

    private record Letter(Component text, float x, float y, float alpha) {
    }

    private static Component letters(String string) {
        return Component.literal(string).withStyle(ChatFormatting.ITALIC);
    }

    /**
     * Where a letter is now, moved by the mood and put on a screen pixel. Jerky moods push whole words
     * sideways: single letters doing so would break the words up.
     */
    private static Letter place(Component text, Tone tone, float x, float y, float time, int index, int word,
                                float alpha) {
        float dx = 0;
        float dy = (1 - alpha) * 2;
        switch (tone) {
            case COLD -> {
                // Shivering, a new tremor every other tick.
                int tremor = (int) (time / 2);
                dx = noise(tremor, word) * 0.55F;
                dy += noise(tremor + 31, index) * 0.45F;
            }
            case HEAT -> dy += Mth.sin(time * 0.22F + index * 0.45F) * 1.3F;
            case SICK -> {
                dx = Mth.sin(time * 0.11F + index * 0.3F) * 1.2F;
                dy += Mth.cos(time * 0.14F + index * 0.55F) * 0.9F;
            }
            case WEAK -> dy += Math.min(1, time / 60) * ((index * 7) % 5) * 0.45F;
            case PAIN -> dx = noise((int) (time / 3), word) * 0.3F;
            case RELIEF -> dy += Mth.sin(time * 0.08F - index * 0.18F) * 0.5F;
            case CALM -> {
            }
        }
        return new Letter(text, snap(x + dx), snap(y + dy), alpha);
    }

    /** The nearest screen pixel, where the letters stay sharp. */
    private static float snap(float value) {
        double scale = Minecraft.getInstance().getWindow().getGuiScale();
        return (float) (Math.round(value * scale) / scale);
    }

    private static int brighten(int color, float amount) {
        int result = color & 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int channel = color >> shift & 0xFF;
            result |= Math.round(channel + (255 - channel) * Mth.clamp(amount, 0, 1)) << shift;
        }
        return result;
    }

    /** The colors of chat formatting, a little softer. */
    private static int color(Tone tone) {
        return switch (tone) {
            case CALM -> 0xFFFFFF;
            case COLD -> 0xA0E8FF;
            case HEAT -> 0xFFAA00;
            case PAIN -> 0xFF5555;
            case SICK -> 0xB5E35B;
            case WEAK -> 0xAAAAAA;
            case RELIEF -> 0xFFF07A;
        };
    }

    /** Snow around cold thoughts, warm motes rising around relief: squares of a GUI pixel or two. */
    private static void particles(GuiGraphics graphics, Tone tone, float time, float center, float top, float width,
                                  int rows, float fade) {
        if (tone != Tone.COLD && tone != Tone.RELIEF) {
            return;
        }
        float height = rows * LINE + 18;
        float left = center - width / 2 - 14;
        for (int i = 0; i < 14; i++) {
            float along = (i * 0.618034F + 0.13F) % 1;
            float speed = 0.22F + 0.12F * ((i * 5) % 3);
            float progress = ((time * speed + i * 11) % height) / height;
            float x = left + along * (width + 28) + Mth.sin(time * 0.06F + i) * 2.5F;
            int alpha = Math.round(255 * fade * Mth.sin(progress * Mth.PI) * Mth.clamp(time / 10, 0, 1));
            if (alpha < 8) {
                continue;
            }
            float y = tone == Tone.COLD ? top - 9 + progress * height : top + height - 9 - progress * height;
            graphics.pose().pushPose();
            graphics.pose().translate(snap(x), snap(y), 0);
            if (tone == Tone.RELIEF) {
                int size = i % 3 == 0 ? 2 : 1;
                graphics.fill(0, 0, size, size, alpha << 24 | 0xF9CF72);
            } else if (i % 4 == 0) {
                // A flake: a small cross.
                graphics.fill(1, 0, 2, 3, alpha << 24 | 0xDCEFFF);
                graphics.fill(0, 1, 3, 2, alpha << 24 | 0xDCEFFF);
            } else {
                graphics.fill(0, 0, 1, 1, alpha << 24 | 0xEAF6FF);
            }
            graphics.pose().popPose();
        }
    }

    private static float bump(float phase, float at) {
        float distance = (phase - at) / 0.06F;
        return (float) Math.exp(-distance * distance);
    }

    /** A steady pseudo random number from -1 to 1. */
    private static float noise(int step, int index) {
        int hash = step * 73_856_093 ^ index * 19_349_663;
        hash ^= hash >>> 13;
        return ((hash & 0xFF) / 127.5F) - 1;
    }

    private static List<String> wrap(String text) {
        List<String> lines = new ArrayList<>(2);
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String longer = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && Minecraft.getInstance().font.width(letters(longer)) > MAX_WIDTH) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(longer);
            }
        }
        lines.add(line.toString());
        return lines;
    }
}
