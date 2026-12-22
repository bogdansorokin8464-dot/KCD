package com.zimovka.client.screen;

import com.zimovka.client.hud.Fonts;
import com.zimovka.client.hud.Hud;
import com.zimovka.disassembly.Disassembly;
import com.zimovka.disassembly.DisassemblyMenu;
import com.zimovka.disassembly.ToolKind;
import com.zimovka.network.DisassemblyPlanPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The disassembly tab. The slots sit where the server's menu puts them; the middle column tells what
 * will come back and how long it takes, and the parts show as ghosts until they are made.
 */
public class DisassemblyScreen extends AbstractContainerScreen<DisassemblyMenu> {
    private static final int MARGIN = 6;
    /** The middle of the column between the slots and the parts, and its width. */
    private static final int COLUMN = 75;
    private static final int COLUMN_WIDTH = 74;
    private static final int BUTTON_X = 40;
    private static final int BUTTON_Y = 58;
    private static final int BUTTON_WIDTH = 70;
    private static final int BUTTON_HEIGHT = 14;
    private static final int PARTS_X = 116;
    private static final int PARTS_Y = 18;

    /** A press on a tab or the button, whose release must not reach the slots. */
    private boolean pressed;

    public DisassemblyScreen(DisassemblyMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    public static void accept(DisassemblyPlanPacket packet) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.containerMenu instanceof DisassemblyMenu menu
                && menu.containerId == packet.containerId()) {
            menu.setPlan(packet.plan());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (menu.getCarried().isEmpty() && (hoveredSlot == null || !hoveredSlot.hasItem())) {
            List<Component> lines = hint(mouseX, mouseY);
            if (lines != null) {
                Hud.tooltip(graphics, lines, mouseX, mouseY, width, height);
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        Hud.image(graphics, Hud.DISASSEMBLY, leftPos - MARGIN, topPos - MARGIN, imageWidth + 2 * MARGIN,
                imageHeight + 2 * MARGIN);
        Tabs.draw(graphics, leftPos, topPos, Tabs.Tab.DISASSEMBLY, mouseX, mouseY);
        Hud.text(graphics, Fonts.caps(Fonts.Face.TITLE, title), leftPos + 8, topPos + 5, Hud.WHITE, false);

        Disassembly.Plan plan = menu.plan();
        boolean ready = plan.status() == Disassembly.Status.READY;
        if (menu.getSlot(DisassemblyMenu.TOOL).getItem().isEmpty()) {
            ghost(graphics, new ItemStack(ready ? example(plan.tool()) : Items.IRON_PICKAXE), leftPos + 16,
                    topPos + 50);
        }
        if (!ready) {
            String key = "disassembly.zimovka." + plan.status().name().toLowerCase(Locale.ROOT);
            wrapped(graphics, Component.translatable(key), topPos + 30,
                    plan.status() == Disassembly.Status.EMPTY ? Hud.GRAY : Hud.YELLOW);
            return;
        }
        numbers(graphics, plan);
        button(graphics, partialTick, mouseX, mouseY);
        if (partsFree()) {
            preview(graphics, plan);
        }
    }

    /** The title is drawn with the panel; the inventory needs no label. */
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    private void numbers(GuiGraphics graphics, Disassembly.Plan plan) {
        ItemStack tool = menu.getSlot(DisassemblyMenu.TOOL).getItem();
        String name = Component.translatable(plan.tool().translationKey()).getString();
        boolean suits = plan.tool().suits(tool);
        Component advice = suits
                ? Component.translatable("disassembly.zimovka.fits",
                        name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1))
                : Component.translatable("disassembly.zimovka.best", name);
        wrapped(graphics, advice, topPos + 19, suits ? Hud.GOOD : Hud.YELLOW);
        wrapped(graphics, Component.translatable("disassembly.zimovka.share", Math.round(plan.share() * 100)),
                topPos + 29, Hud.WHITE);
        int ticks = menu.total() > 0 ? menu.total() - menu.progress() : plan.ticks();
        wrapped(graphics, Component.translatable("disassembly.zimovka.seconds", Mth.ceil(ticks / 20F)),
                topPos + 39, Hud.GRAY);
        if (menu.getSlot(DisassemblyMenu.INPUT).getItem().isEnchanted()) {
            wrapped(graphics, Component.translatable("disassembly.zimovka.enchanted"), topPos + 48, Hud.RED);
        }
    }

    /** Centred lines of the middle column. */
    private void wrapped(GuiGraphics graphics, Component text, int y, int color) {
        MutableComponent styled = Fonts.hud(text.getString());
        for (FormattedCharSequence line : font.split(styled, COLUMN_WIDTH)) {
            graphics.drawString(font, line, leftPos + COLUMN - font.width(line) / 2, y, color, false);
            y += 10;
        }
    }

    /** Start and cancel; fills up as the work goes on. */
    private void button(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos + BUTTON_X;
        int y = topPos + BUTTON_Y;
        boolean working = menu.total() > 0;
        boolean hovered = overButton(mouseX, mouseY);
        graphics.fill(x, y, x + BUTTON_WIDTH, y + BUTTON_HEIGHT, hovered ? 0xFF33353B : 0xFF222327);
        if (working) {
            float done = Mth.clamp((menu.progress() + partialTick) / menu.total(), 0, 1);
            graphics.fill(x, y, x + Math.round(BUTTON_WIDTH * done), y + BUTTON_HEIGHT, 0xFF3F6E60);
        }
        graphics.renderOutline(x, y, BUTTON_WIDTH, BUTTON_HEIGHT, hovered ? 0xFFC8C4BA : 0xFF74767C);
        String key = working ? "disassembly.zimovka.cancel" : "disassembly.zimovka.start";
        Hud.centered(graphics, Fonts.caps(Fonts.Face.HUD, key), x + BUTTON_WIDTH / 2F, y + 4, Hud.WHITE, false);
    }

    private boolean overButton(double mouseX, double mouseY) {
        return mouseX >= leftPos + BUTTON_X && mouseX < leftPos + BUTTON_X + BUTTON_WIDTH
                && mouseY >= topPos + BUTTON_Y && mouseY < topPos + BUTTON_Y + BUTTON_HEIGHT;
    }

    private boolean partsFree() {
        for (int i = 0; i < DisassemblyMenu.OUTPUTS; i++) {
            if (menu.getSlot(DisassemblyMenu.OUTPUT + i).hasItem()) {
                return false;
            }
        }
        return true;
    }

    /** The parts to come, with how many: "2", or "1–2" when the last one is a matter of luck. */
    private void preview(GuiGraphics graphics, Disassembly.Plan plan) {
        List<Disassembly.Yield> yields = plan.yields();
        for (int i = 0; i < shown(yields); i++) {
            Disassembly.Yield yield = yields.get(i);
            int x = partX(i);
            int y = partY(i);
            ghost(graphics, yield.item(), x, y);
            corner(graphics, yield.chance() > 0 ? yield.sure() + "–" + (yield.sure() + 1)
                    : Integer.toString(yield.sure()), x, y);
        }
        if (yields.size() > shown(yields)) {
            corner(graphics, "+" + (yields.size() - shown(yields)), partX(DisassemblyMenu.OUTPUTS - 1),
                    partY(DisassemblyMenu.OUTPUTS - 1));
        }
    }

    /** With more kinds of parts than places, the last place counts the rest. */
    private static int shown(List<Disassembly.Yield> yields) {
        return yields.size() > DisassemblyMenu.OUTPUTS ? DisassemblyMenu.OUTPUTS - 1 : yields.size();
    }

    private int partX(int index) {
        return leftPos + PARTS_X + 18 * (index % 3);
    }

    private int partY(int index) {
        return topPos + PARTS_Y + 18 * (index / 3);
    }

    /** An item that is not there, darkened. */
    private static void ghost(GuiGraphics graphics, ItemStack stack, int x, int y) {
        graphics.renderFakeItem(stack, x, y);
        graphics.fill(RenderType.guiGhostRecipeOverlay(), x, y, x + 16, y + 16, 0x90141518);
    }

    private static void corner(GuiGraphics graphics, String text, int x, int y) {
        MutableComponent label = Fonts.hud(text);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        Hud.shadowed(graphics, label, x + 17 - Hud.width(label), y + 9, Hud.WHITE);
        graphics.pose().popPose();
    }

    private static Item example(ToolKind kind) {
        return switch (kind) {
            case AXE -> Items.IRON_AXE;
            case PICKAXE -> Items.IRON_PICKAXE;
            case SHEARS -> Items.SHEARS;
            case SHOVEL -> Items.IRON_SHOVEL;
        };
    }

    /** What the empty slots, ghosts and numbers mean. */
    @Nullable
    private List<Component> hint(int mouseX, int mouseY) {
        Disassembly.Plan plan = menu.plan();
        if (isHovering(16, 24, 16, 16, mouseX, mouseY)) {
            return List.of(text("disassembly.zimovka.hint.input"));
        }
        if (isHovering(16, 50, 16, 16, mouseX, mouseY)) {
            return List.of(text("disassembly.zimovka.hint.tool"));
        }
        if (plan.status() != Disassembly.Status.READY) {
            return null;
        }
        for (int i = 0; i < shown(plan.yields()); i++) {
            if (partsFree() && isHovering(partX(i) - leftPos, partY(i) - topPos, 16, 16, mouseX, mouseY)) {
                Disassembly.Yield yield = plan.yields().get(i);
                List<Component> lines = new ArrayList<>();
                lines.add(Fonts.hud(yield.item().getHoverName().getString()));
                if (yield.sure() > 0) {
                    lines.add(text("disassembly.zimovka.sure", yield.sure()));
                }
                if (yield.chance() > 0) {
                    lines.add(text("disassembly.zimovka.chance", Math.round(yield.chance() * 100)));
                }
                return lines;
            }
        }
        if (isHovering(COLUMN - COLUMN_WIDTH / 2, 18, COLUMN_WIDTH, 36, mouseX, mouseY)) {
            List<Component> lines = new ArrayList<>();
            lines.add(text("disassembly.zimovka.hint.share"));
            if (Disassembly.condition(menu.getSlot(DisassemblyMenu.INPUT).getItem()) < 1) {
                lines.add(text("disassembly.zimovka.worn"));
            }
            return lines;
        }
        return null;
    }

    private static Component text(String key, Object... args) {
        return Fonts.hud(Component.translatable(key, args).getString());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        pressed = false;
        Tabs.Tab tab = Tabs.at(mouseX, mouseY, leftPos, topPos);
        if (tab != null) {
            pressed = true;
            if (tab == Tabs.Tab.INVENTORY && button == 0) {
                Tabs.click();
                showInventory();
            }
            return true;
        }
        boolean working = menu.total() > 0;
        if (overButton(mouseX, mouseY) && (working || menu.plan().status() == Disassembly.Status.READY)) {
            pressed = true;
            if (button == 0) {
                Tabs.click();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                        working ? DisassemblyMenu.BUTTON_CANCEL : DisassemblyMenu.BUTTON_START);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (pressed) {
            pressed = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        return super.hasClickedOutside(mouseX, mouseY, left, top, button) && Tabs.at(mouseX, mouseY, left, top) == null;
    }

    /**
     * Back to the inventory without closing to the world first, which would move the pointer to the
     * middle of the screen. The server gets the usual close and returns what lies in the slots.
     */
    private void showInventory() {
        LocalPlayer player = minecraft.player;
        player.connection.send(new ServerboundContainerClosePacket(menu.containerId));
        player.containerMenu = player.inventoryMenu;
        player.inventoryMenu.setCarried(ItemStack.EMPTY);
        minecraft.setScreen(new InventoryScreen(player));
    }
}
