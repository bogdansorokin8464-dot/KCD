package com.zimovka.client.screen;

import com.zimovka.character.CharacterPerk;
import com.zimovka.network.ZimovkaNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;

/** Cold, documentary-style survivor dossier used for the first character build. */
public final class CharacterCreationScreen extends Screen {
    private final Set<CharacterPerk> selected = EnumSet.noneOf(CharacterPerk.class);
    private boolean drawbacks;
    private int scroll;
    private CharacterPerk hovered;

    public CharacterCreationScreen() { super(Component.translatable("screen.zimovka.character_creation")); }
    private List<CharacterPerk> list() { return drawbacks ? CharacterPerk.drawbacks() : CharacterPerk.positives(); }
    private int balance() { return selected.stream().mapToInt(CharacterPerk::points).sum(); }
    @Override public boolean isPauseScreen() { return true; }

    @Override public void render(GuiGraphics g, int mx, int my, float delta) {
        renderBackground(g);
        g.fillGradient(0, 0, width, height, 0xd5091118, 0xf20b0d10);
        // Film-frame corners and cold blue lamp glow, drawn with vanilla primitives only.
        g.fillGradient(width / 2 - 2, 0, width / 2 + 2, height, 0x00223943, 0x30223943);
        int pw = Math.min(520, width - 24), ph = Math.min(420, height - 24);
        int x = (width - pw) / 2, y = (height - ph) / 2;
        g.fill(x - 3, y - 3, x + pw + 3, y + ph + 3, 0xff71828a);
        g.fill(x - 1, y - 1, x + pw + 1, y + ph + 1, 0xff11191e);
        g.fill(x, y, x + pw, y + ph, 0xe9141b1f);
        g.fillGradient(x, y, x + pw, y + 52, 0xd6233035, 0x00233035);
        g.fill(x + 18, y + 18, x + 21, y + 46, 0xffb99b69);
        g.drawString(font, Component.translatable("screen.zimovka.dossier.kicker"), x + 30, y + 16, 0xffc8b184);
        g.drawString(font, Component.translatable("screen.zimovka.dossier.title"), x + 30, y + 29, 0xfff0eadb);
        g.drawString(font, Component.translatable("screen.zimovka.dossier.subtitle"), x + 20, y + 57, 0xffb2bdc0);

        int leftX = x + 18, listY = y + 93, listW = (pw - 48) * 3 / 5;
        int rightX = leftX + listW + 14, rightW = x + pw - 18 - rightX;
        // Two dossier tabs.
        tab(g, leftX, y + 76, listW / 2 - 3, Component.translatable("screen.zimovka.strengths"), !drawbacks, mx, my);
        tab(g, leftX + listW / 2 + 3, y + 76, listW / 2 - 3, Component.translatable("screen.zimovka.drawbacks"), drawbacks, mx, my);

        int rowH = 29, visible = Math.max(1, Math.min(9, (y + ph - 76 - listY) / rowH));
        List<CharacterPerk> items = list(); hovered = null;
        for (int i = scroll; i < Math.min(items.size(), scroll + visible); i++) {
            CharacterPerk perk = items.get(i);
            int ry = listY + (i - scroll) * rowH;
            boolean active = selected.contains(perk), hot = mx >= leftX && mx < leftX + listW && my >= ry && my < ry + rowH - 3;
            if (hot) hovered = perk;
            g.fill(leftX, ry, leftX + listW, ry + rowH - 3, active ? 0xff4b4332 : hot ? 0xff29353a : 0xff1b2429);
            g.fill(leftX, ry, leftX + 2, ry + rowH - 3, active ? 0xffd3b47a : hot ? 0xff82989e : 0xff364249);
            g.drawString(font, active ? "●" : "○", leftX + 9, ry + 8, active ? 0xffffd891 : 0xff879398);
            g.drawString(font, Component.translatable(perk.titleKey()), leftX + 23, ry + 4, active ? 0xffffe1ad : 0xffe3e4df);
            g.drawString(font, Component.translatable(perk.positive() ? "screen.zimovka.tag.positive" : "screen.zimovka.tag.drawback"), leftX + 23, ry + 16, perk.positive() ? 0xff9bb6a1 : 0xffc08f83);
        }

        // Right-hand evidence card changes with hover; selected traits remain pinned when not hovering.
        CharacterPerk detail = hovered != null ? hovered : selected.stream().findFirst().orElse(null);
        int cardY = y + 76;
        g.fill(rightX, cardY, rightX + rightW, y + ph - 64, 0xff202a2e);
        g.fill(rightX, cardY, rightX + rightW, cardY + 2, 0xff75868a);
        if (detail == null) {
            g.drawString(font, Component.translatable("screen.zimovka.dossier.note"), rightX + 10, cardY + 12, 0xffd6c8a7);
            drawWrapped(g, Component.translatable("screen.zimovka.dossier.hint"), rightX + 10, cardY + 34, rightW - 20, 0xffb7c0c0);
        } else {
            g.drawString(font, Component.translatable(detail.titleKey()), rightX + 10, cardY + 12, detail.positive() ? 0xffffd891 : 0xffd99c8c);
            g.fill(rightX + 10, cardY + 29, rightX + 45, cardY + 30, detail.positive() ? 0xff9bb6a1 : 0xffc08f83);
            drawWrapped(g, Component.translatable(detail.descriptionKey()), rightX + 10, cardY + 39, rightW - 20, 0xffd1d5d2);
            g.drawString(font, Component.translatable("screen.zimovka.dossier.cost", detail.points() > 0 ? "+1" : "−1"), rightX + 10, y + ph - 84, 0xffc8b184);
        }

        int footerY = y + ph - 51;
        g.fill(x + 18, footerY, x + pw - 18, footerY + 1, 0xff465258);
        Component balanceText = Component.translatable("screen.zimovka.balance", balance(), selected.size());
        g.drawString(font, balanceText, x + 20, footerY + 10, balance() == 0 ? 0xffb8d0b8 : 0xffffc17c);
        g.drawString(font, Component.translatable("screen.zimovka.scroll_hint"), x + 20, footerY + 25, 0xff8f9b9e);
        int bx = x + pw - 132, by = footerY + 7;
        boolean ready = !selected.isEmpty() && balance() == 0;
        g.fill(bx, by, bx + 114, by + 27, ready ? 0xff9c8051 : 0xff343d41);
        g.fill(bx, by, bx + 114, by + 1, ready ? 0xffffd895 : 0xff536065);
        g.drawCenteredString(font, Component.translatable("screen.zimovka.begin"), bx + 57, by + 9, ready ? 0xff171916 : 0xff929b9d);
        super.render(g, mx, my, delta);
    }

    private void tab(GuiGraphics g, int x, int y, int w, Component label, boolean active, int mx, int my) {
        boolean hot = mx >= x && mx < x + w && my >= y && my < y + 18;
        g.fill(x, y, x + w, y + 18, active ? 0xff68583b : hot ? 0xff303d42 : 0xff20292d);
        if (active) g.fill(x, y, x + w, y + 1, 0xffffd28d);
        g.drawCenteredString(font, label, x + w / 2, y + 5, active ? 0xffffe6bc : 0xffbbc3c4);
    }

    private void drawWrapped(GuiGraphics g, Component text, int x, int y, int maxWidth, int color) {
        for (var line : font.split(text, maxWidth)) {
            g.drawString(font, line, x, y, color);
            y += 11;
        }
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        int pw = Math.min(520, width - 24), ph = Math.min(420, height - 24), x = (width - pw) / 2, y = (height - ph) / 2;
        int leftX = x + 18, listW = (pw - 48) * 3 / 5, tabY = y + 76;
        if (my >= tabY && my < tabY + 18) {
            if (mx >= leftX && mx < leftX + listW / 2 - 3) { drawbacks = false; scroll = 0; return true; }
            if (mx >= leftX + listW / 2 + 3 && mx < leftX + listW) { drawbacks = true; scroll = 0; return true; }
        }
        int listY = y + 93, rowH = 29, visible = Math.max(1, Math.min(9, (y + ph - 76 - listY) / rowH));
        List<CharacterPerk> items = list();
        for (int i = scroll; i < Math.min(items.size(), scroll + visible); i++) {
            int ry = listY + (i - scroll) * rowH;
            if (mx >= leftX && mx < leftX + listW && my >= ry && my < ry + rowH - 3) {
                CharacterPerk perk = items.get(i);
                if (!selected.remove(perk)) selected.add(perk);
                return true;
            }
        }
        int footerY = y + ph - 51, bx = x + pw - 132, by = footerY + 7;
        if (mx >= bx && mx <= bx + 114 && my >= by && my <= by + 27) {
            if (!selected.isEmpty() && balance() == 0) { ZimovkaNetwork.choosePerks(selected); onClose(); }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean mouseScrolled(double mx, double my, double amount) {
        scroll = Math.max(0, Math.min(11, scroll + (amount < 0 ? 1 : -1)));
        return true;
    }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (key == 264 || key == 265) { scroll = Math.max(0, Math.min(11, scroll + (key == 264 ? 1 : -1))); return true; }
        return super.keyPressed(key, scan, mods);
    }
}
