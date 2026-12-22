package com.zimovka.client.hud;

import com.zimovka.voice.Thought;
import com.zimovka.voice.Tone;
import net.minecraft.client.Minecraft;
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
 * The thought of the character above the hotbar. Its letters appear one by one and move with the mood:
 * they shiver in the cold, swim in the heat, throb with pain, sway with sickness and droop with hunger.
 */
public final class ThoughtOverlay implements IGuiOverlay {
    public static final ThoughtOverlay INSTANCE = new ThoughtOverlay();

    private static final int MAX_WIDTH = 250;
    private static final int LINE = 13;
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
        if (thought == null || Minecraft.getInstance().options.hideGui) {
            return;
        }
        gui.setupOverlayRenderState(true, false);
        float time = age + partialTick;
        float fade = Mth.clamp((lifetime - time) / FADE, 0, 1);
        List<String> lines = wrap(text);
        float widest = 0;
        for (String line : lines) {
            widest = Math.max(widest, Hud.width(letters(line)));
        }
        float center = width / 2F;
        float top = height - 86 - (lines.size() - 1) * LINE;
        float middle = top + 4 + (lines.size() - 1) * LINE / 2F;
        Tone tone = thought.tone();

        float backdrop = 0.9F * fade * Mth.clamp(time / 8, 0, 1);
        Hud.smudge(graphics, center, middle, widest + 100, lines.size() * LINE + 28, backdrop);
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
            float x = center - Hud.width(letters(line)) / 2;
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
                x += Hud.width(letter);
            }
            index++;
            word++;
        }
        // All the shadows first, so that no shadow ever covers a neighbouring letter.
        float pixel = Hud.pixel();
        for (Letter letter : placed) {
            Hud.text(graphics, letter.text, letter.x + pixel, letter.y + pixel, Hud.alpha(0xE0000000, letter.alpha), false);
        }
        int color = brighten(color(tone), 0.4F * beat);
        for (Letter letter : placed) {
            Hud.text(graphics, letter.text, letter.x, letter.y, Hud.alpha(color, letter.alpha), false);
        }
    }

    private record Letter(Component text, float x, float y, float alpha) {
    }

    private static Component letters(String string) {
        return Fonts.text(Fonts.Face.VOICE, string);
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
        return new Letter(text, Hud.snap(x + dx), Hud.snap(y + dy), alpha);
    }

    private static int brighten(int color, float amount) {
        int result = color & 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int channel = color >> shift & 0xFF;
            result |= Math.round(channel + (255 - channel) * Mth.clamp(amount, 0, 1)) << shift;
        }
        return result;
    }

    private static int color(Tone tone) {
        return switch (tone) {
            case CALM -> Hud.WHITE;
            case COLD -> 0xFFC4E4F8;
            case HEAT -> 0xFFF7B767;
            case PAIN -> 0xFFF06A64;
            case SICK -> 0xFFC5D57E;
            case WEAK -> 0xFFC6BFAE;
            case RELIEF -> 0xFFF6E2AA;
        };
    }

    /** Snow around cold thoughts, warm motes rising around relief. */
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
            float alpha = fade * Mth.sin(progress * Mth.PI) * Mth.clamp(time / 10, 0, 1);
            if (tone == Tone.COLD) {
                float y = top - 9 + progress * height;
                if (i % 4 == 0) {
                    Hud.icon(graphics, Icon.SNOWFLAKE, x - 3, y - 3, 6, Hud.alpha(0xFFDCEFFF, alpha));
                } else {
                    Hud.disc(graphics, x, y, 1.6F, Hud.alpha(0xFFEAF6FF, alpha));
                }
            } else {
                float y = top + height - 9 - progress * height;
                Hud.disc(graphics, x, y, i % 3 == 0 ? 2.2F : 1.4F, Hud.alpha(0xFFF9CF72, alpha));
            }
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
            if (!line.isEmpty() && Hud.width(letters(longer)) > MAX_WIDTH) {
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
