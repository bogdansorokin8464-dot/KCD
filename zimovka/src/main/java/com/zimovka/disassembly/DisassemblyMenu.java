package com.zimovka.disassembly;

import com.zimovka.config.ZimovkaConfig;
import com.zimovka.menu.InventoryTab;
import com.zimovka.menu.TabSwitch;
import com.zimovka.network.ZimovkaNetwork;
import com.zimovka.registry.ModMenus;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The disassembly tab of the inventory: a slot for the item, a slot for the tool and nine for the
 * parts, above the player's inventory. The server does the work, one tick at a time, while the tab
 * stays open; closing it gives everything back.
 */
public class DisassemblyMenu extends AbstractContainerMenu implements InventoryTab {
    public static final int INPUT = 0;
    public static final int TOOL = 1;
    public static final int OUTPUT = 2;
    public static final int OUTPUTS = 9;
    private static final int INVENTORY = OUTPUT + OUTPUTS;
    private static final int HOTBAR = INVENTORY + 27;
    private static final int END = HOTBAR + 9;

    public static final int BUTTON_START = 0;
    public static final int BUTTON_CANCEL = 1;

    /** Ticks between two sounds of work. */
    private static final int RHYTHM = 10;

    private final SimpleContainer work = new SimpleContainer(2);
    private final SimpleContainer output = new SimpleContainer(OUTPUTS);
    /** Ticks done and ticks needed; nothing is being worked on while the second is zero. */
    private final ContainerData progress = new SimpleContainerData(2);
    /** Worked out by the server and sent to the client to show. */
    private Disassembly.Plan plan = Disassembly.Plan.EMPTY;
    private ItemStack plannedInput = ItemStack.EMPTY;
    private ItemStack plannedTool = ItemStack.EMPTY;

    public DisassemblyMenu(int id, Inventory inventory) {
        super(ModMenus.DISASSEMBLY.get(), id);
        addSlot(new Slot(work, INPUT, 16, 24));
        addSlot(new Slot(work, TOOL, 16, 50) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                // Forge tool actions cover most modded tools; the slot also accepts unusual
                // modded tools that expose neither actions nor durability.
                return !stack.isEmpty();
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int i = 0; i < OUTPUTS; i++) {
            addSlot(new Slot(output, i, 116 + 18 * (i % 3), 18 + 18 * (i / 3)) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + 18 * column, 84 + 18 * row));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + 18 * column, 142));
        }
        addDataSlots(progress);
    }

    /** Switches the player from the inventory to this tab, with whatever the pointer carries. */
    public static void open(ServerPlayer player) {
        if (!ZimovkaConfig.DISASSEMBLY.get()) {
            player.displayClientMessage(Component.translatable("message.zimovka.disassembly_off"), true);
            return;
        }
        TabSwitch.open(player, DisassemblyMenu::new, Component.translatable("container.zimovka.disassembly"));
    }

    public Disassembly.Plan plan() {
        return plan;
    }

    /** For the client, when the server sends its plan. */
    public void setPlan(Disassembly.Plan plan) {
        this.plan = plan;
    }

    public int progress() {
        return progress.get(0);
    }

    public int total() {
        return progress.get(1);
    }

    /** Called every tick on the server while the menu is open. */
    public void serverTick(ServerPlayer player) {
        if (changed()) {
            replan(player);
            return;
        }
        if (total() == 0) {
            return;
        }
        int done = progress() + 1;
        if (done >= total()) {
            finish(player);
            return;
        }
        progress.set(0, done);
        if (done % RHYTHM == 0) {
            sound(player, workSound(), 0.6F);
        }
    }

    private boolean changed() {
        return !ItemStack.matches(work.getItem(INPUT), plannedInput)
                || !ItemStack.matches(work.getItem(TOOL), plannedTool);
    }

    /** Works out the plan for what lies in the slots now; any work under way starts over. */
    private void replan(ServerPlayer player) {
        plannedInput = work.getItem(INPUT).copy();
        plannedTool = work.getItem(TOOL).copy();
        plan = Disassembly.plan(player.level(), plannedInput, plannedTool);
        progress.set(0, 0);
        progress.set(1, 0);
        ZimovkaNetwork.sendPlan(player, containerId, plan);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer server)) {
            return false;
        }
        if (changed()) {
            replan(server);
        }
        if (button == BUTTON_START && total() == 0 && plan.status() == Disassembly.Status.READY) {
            progress.set(0, 0);
            progress.set(1, plan.ticks());
            sound(server, workSound(), 0.6F);
            return true;
        }
        if (button == BUTTON_CANCEL && total() > 0) {
            progress.set(0, 0);
            progress.set(1, 0);
            return true;
        }
        return false;
    }

    private void finish(ServerPlayer player) {
        Disassembly.Plan done = Disassembly.plan(player.level(), work.getItem(INPUT), work.getItem(TOOL));
        if (done.status() == Disassembly.Status.READY) {
            work.removeItemNoUpdate(INPUT);
            ItemStack tool = work.getItem(TOOL);
            if (tool.isEmpty()) {
                // Taking things apart bare-handed is risky: most attempts cut or bruise the player.
                if (player.getRandom().nextFloat() < 0.85F) {
                    player.hurt(player.damageSources().generic(), 1.0F);
                    int line = player.getRandom().nextInt(3) + 1;
                    player.displayClientMessage(Component.translatable("voice.zimovka.disassembly_hands." + line), true);
                }
            } else if (done.wear() > 0) {
                tool.hurtAndBreak(done.wear(), player,
                        breaker -> sound(player, SoundEvents.ITEM_BREAK, 0.8F));
            }
            done.roll(player.getRandom()).forEach(stack -> store(player, stack));
            work.setChanged();
            sound(player, SoundEvents.ITEM_PICKUP, 0.6F);
        }
        replan(player);
    }

    /** Puts parts into the output slots, or into the inventory when those are full. */
    private void store(ServerPlayer player, ItemStack stack) {
        for (int i = 0; i < OUTPUTS && !stack.isEmpty(); i++) {
            ItemStack there = output.getItem(i);
            if (!there.isEmpty() && ItemStack.isSameItemSameTags(there, stack)) {
                int moved = Math.min(stack.getCount(), there.getMaxStackSize() - there.getCount());
                there.grow(moved);
                stack.shrink(moved);
            }
        }
        for (int i = 0; i < OUTPUTS && !stack.isEmpty(); i++) {
            if (output.getItem(i).isEmpty()) {
                output.setItem(i, stack.copy());
                stack.setCount(0);
            }
        }
        if (!stack.isEmpty()) {
            player.getInventory().placeItemBackInInventory(stack);
        }
        output.setChanged();
    }

    private SoundEvent workSound() {
        return switch (plan.tool()) {
            case AXE -> SoundEvents.WOOD_HIT;
            case PICKAXE -> SoundEvents.STONE_HIT;
            case SHEARS -> SoundEvents.SHEEP_SHEAR;
            case SHOVEL -> SoundEvents.GRAVEL_HIT;
        };
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float volume) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS,
                volume, 0.9F + player.getRandom().nextFloat() * 0.2F);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        clearContainer(player, work);
        clearContainer(player, output);
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive() && !player.isSpectator();
    }

    /** Shift-click: a tool goes to the tool slot, anything else to the item slot, and back again. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved;
        if (index < INVENTORY) {
            moved = moveItemStackTo(stack, INVENTORY, END, true);
        } else if (ToolKind.isTool(stack) && !slots.get(TOOL).hasItem()) {
            moved = moveItemStackTo(stack, TOOL, TOOL + 1, false);
        } else {
            moved = moveItemStackTo(stack, INPUT, INPUT + 1, false)
                    || (index < HOTBAR ? moveItemStackTo(stack, HOTBAR, END, false)
                    : moveItemStackTo(stack, INVENTORY, HOTBAR, false));
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }
}
