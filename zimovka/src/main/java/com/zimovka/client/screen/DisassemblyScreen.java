package com.zimovka.client.screen;

import com.zimovka.client.hud.Hud;
import com.zimovka.client.hud.Icon;
import com.zimovka.disassembly.Disassembly;
import com.zimovka.disassembly.DisassemblyMenu;
import com.zimovka.disassembly.ToolKind;
import com.zimovka.network.DisassemblyPlanPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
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
public class DisassemblyScreen extends TabScreen<DisassemblyMenu> {
    /** The middle of the column between the slots and the parts, and its width. */
    private static final int COLUMN = 74;
    private static final int COLUMN_WIDTH = 78;
    private static final int BUTTON_X = 39;
    private static final int BUTTON_Y = 58;
    private static final int BUTTON_WIDTH = 70;
    private static final int BUTTON_HEIGHT = 16;
    private static final int PARTS_X = 116;
    private static final int PARTS_Y = 18;

    private Button action;

    public DisassemblyScreen(DisassemblyMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, Tabs.Tab.DISASSEMBLY);
    }

    public static void accept(DisassemblyPlanPacket packet) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.containerMenu instanceof DisassemblyMenu menu
                && menu.containerId == packet.containerId()) {
            menu.setPlan(packet.plan());
        }
    }

    @Override
    protected void init() {
        super.init();
        action = addRenderableWidget(Button.builder(Component.empty(), button -> press())
                .bounds(leftPos + BUTTON_X, topPos + BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT)
                .build());
        updateButton();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButton();
    }

    /** Starts the work, or cancels it. */
    private void updateButton() {
        boolean working = menu.total() > 0;
        action.visible = working || menu.plan().status() == Disassembly.Status.READY;
        action.setMessage(Component.translatable(working ? "disassembly.zimovka.cancel" : "disassembly.zimovka.start"));
    }

    private void press() {
        boolean working = menu.total() > 0;
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                working ? DisassemblyMenu.BUTTON_CANCEL : DisassemblyMenu.BUTTON_START);
    }

    @Override
    boolean clickControl(double mouseX, double mouseY, int button) {
        return action.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        updateButton();
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (menu.getCarried().isEmpty() && (hoveredSlot == null || !hoveredSlot.hasItem())) {
            List<Component> lines = hint(mouseX, mouseY);
            if (lines != null) {
                Hud.tooltip(graphics, lines, mouseX, mouseY);
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawWindow(graphics);
        Hud.text(graphics, title, leftPos + 8, topPos + 6, Hud.TEXT);

        Disassembly.Plan plan = menu.plan();
        boolean ready = plan.status() == Disassembly.Status.READY;
        if (menu.getSlot(DisassemblyMenu.TOOL).getItem().isEmpty()) {
            ghost(graphics, new ItemStack(ready ? example(plan.tool()) : Items.IRON_PICKAXE), leftPos + 16,
                    topPos + 50);
        }
        if (!ready) {
            String key = "disassembly.zimovka." + plan.status().name().toLowerCase(Locale.ROOT);
            column(graphics, Component.translatable(key), topPos + 30,
                    plan.status() == Disassembly.Status.EMPTY ? Hud.FAINT : Hud.WARN);
            return;
        }
        numbers(graphics, plan);
        if (menu.total() > 0) {
            float done = Mth.clamp((menu.progress() + partialTick) / menu.total(), 0, 1);
            Hud.experienceBar(graphics, leftPos + BUTTON_X, topPos + 76, BUTTON_WIDTH, done);
        }
        if (partsFree()) {
            preview(graphics, plan);
        }
    }

    private void numbers(GuiGraphics graphics, Disassembly.Plan plan) {
        ItemStack tool = menu.getSlot(DisassemblyMenu.TOOL).getItem();
        String name = Component.translatable(plan.tool().translationKey()).getString();
        if (plan.tool().suits(tool)) {
            // A check mark and the tool.
            Component fits = Component.translatable("disassembly.zimovka.fits",
                    name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1));
            int x = leftPos + COLUMN - (font.width(fits) + 11) / 2;
            Hud.icon(graphics, Icon.CHECK, x, topPos + 18);
            Hud.text(graphics, fits, x + 11, topPos + 19, Hud.GOOD);
        } else {
            column(graphics, Component.translatable("disassembly.zimovka.best", name), topPos + 19, Hud.WARN);
        }
        column(graphics, Component.translatable("disassembly.zimovka.share", Math.round(plan.share() * 100)),
                topPos + 29, Hud.TEXT);
        int ticks = menu.total() > 0 ? menu.total() - menu.progress() : plan.ticks();
        column(graphics, Component.translatable("disassembly.zimovka.seconds", Mth.ceil(ticks / 20F)),
                topPos + 39, Hud.FAINT);
        if (menu.getSlot(DisassemblyMenu.INPUT).getItem().isEnchanted()) {
            column(graphics, Component.translatable("disassembly.zimovka.enchanted"), topPos + 48, Hud.BAD);
        }
    }

    /** Centred lines of the middle column. */
    private void column(GuiGraphics graphics, Component text, int y, int color) {
        for (FormattedCharSequence line : font.split(text, COLUMN_WIDTH)) {
            graphics.drawString(font, line, leftPos + COLUMN - font.width(line) / 2, y, color, false);
            y += 10;
        }
    }

    private boolean partsFree() {
        for (int i = 0; i < DisassemblyMenu.OUTPUTS; i++) {
            if (menu.getSlot(DisassemblyMenu.OUTPUT + i).hasItem()) {
                return false;
            }
        }
        return true;
    }

    /** The parts to come, with how many: "2", or "1-2" when the last one is a matter of luck. */
    private void preview(GuiGraphics graphics, Disassembly.Plan plan) {
        List<Disassembly.Yield> yields = plan.yields();
        for (int i = 0; i < shown(yields); i++) {
            Disassembly.Yield yield = yields.get(i);
            int x = partX(i);
            int y = partY(i);
            ghost(graphics, yield.item(), x, y);
            corner(graphics, count(yield), x, y);
        }
        if (yields.size() > shown(yields)) {
            corner(graphics, "+" + (yields.size() - shown(yields)), partX(DisassemblyMenu.OUTPUTS - 1),
                    partY(DisassemblyMenu.OUTPUTS - 1));
        }
    }

    /** A range when it fits the slot, else the sure amount and a plus. */
    private String count(Disassembly.Yield yield) {
        if (yield.chance() <= 0) {
            return Integer.toString(yield.sure());
        }
        String range = yield.sure() + "-" + (yield.sure() + 1);
        return font.width(range) <= 18 ? range : yield.sure() + "+";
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

    /** An item that is not there, faded into its slot. */
    private static void ghost(GuiGraphics graphics, ItemStack stack, int x, int y) {
        graphics.renderFakeItem(stack, x, y);
        graphics.fill(RenderType.guiGhostRecipeOverlay(), x, y, x + 16, y + 16, 0x808B8B8B);
    }

    /** A count in the corner of a slot, as on stacks. */
    private void corner(GuiGraphics graphics, String text, int x, int y) {
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        graphics.drawString(font, text, x + 17 - font.width(text), y + 9, Hud.WHITE, true);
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
            return List.of(Component.translatable("disassembly.zimovka.hint.input"));
        }
        if (isHovering(16, 50, 16, 16, mouseX, mouseY)) {
            return List.of(Component.translatable("disassembly.zimovka.hint.tool"));
        }
        if (plan.status() != Disassembly.Status.READY) {
            return null;
        }
        for (int i = 0; i < shown(plan.yields()); i++) {
            if (partsFree() && isHovering(partX(i) - leftPos, partY(i) - topPos, 16, 16, mouseX, mouseY)) {
                Disassembly.Yield yield = plan.yields().get(i);
                List<Component> lines = new ArrayList<>();
                lines.add(yield.item().getHoverName());
                if (yield.sure() > 0) {
                    lines.add(Component.translatable("disassembly.zimovka.sure", yield.sure()));
                }
                if (yield.chance() > 0) {
                    lines.add(Component.translatable("disassembly.zimovka.chance", Math.round(yield.chance() * 100)));
                }
                return lines;
            }
        }
        if (isHovering(COLUMN - COLUMN_WIDTH / 2, 18, COLUMN_WIDTH, 36, mouseX, mouseY)) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("disassembly.zimovka.hint.share"));
            if (Disassembly.condition(menu.getSlot(DisassemblyMenu.INPUT).getItem()) < 1) {
                lines.add(Component.translatable("disassembly.zimovka.worn"));
            }
            return lines;
        }
        return null;
    }
}
