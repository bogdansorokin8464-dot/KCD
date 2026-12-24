package com.zimovka.disassembly;

import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.ToolActions;

import java.util.List;
import java.util.Locale;

/** The kinds of tools an item is taken apart with. Modded tools count by their Forge tool actions. */
public enum ToolKind {
    AXE, PICKAXE, SHEARS, SHOVEL;

    /** When two materials make up an item equally, the first of these wins. */
    private static final ToolKind[] PRIORITY = {PICKAXE, AXE, SHEARS, SHOVEL};

    public String translationKey() {
        return "disassembly.zimovka.tool." + name().toLowerCase(Locale.ROOT);
    }

    /** Whether this tool is the proper one for this kind of material. */
    public boolean suits(ItemStack tool) {
        return switch (this) {
            case AXE -> tool.canPerformAction(ToolActions.AXE_DIG);
            case PICKAXE -> tool.canPerformAction(ToolActions.PICKAXE_DIG);
            case SHOVEL -> tool.canPerformAction(ToolActions.SHOVEL_DIG);
            // Cloth and leather are cut: shears, or a blade.
            case SHEARS -> tool.getItem() instanceof ShearsItem || tool.canPerformAction(ToolActions.SHEARS_DIG)
                    || tool.canPerformAction(ToolActions.SWORD_DIG);
        };
    }

    public static boolean isTool(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        // Forge tool actions are used by vanilla and most modded tools. Some mods do not
        // register actions, so allow any durable/tiered item as a tool as a fallback.
        if (stack.getItem() instanceof TieredItem || stack.isDamageableItem()) {
            return true;
        }
        for (ToolKind kind : values()) {
            if (kind.suits(stack)) {
                return true;
            }
        }
        return false;
    }

    /** How good a tool is: 0 for wood and gold, 1 stone, 2 iron, 3 diamond, 4 netherite. */
    @SuppressWarnings("deprecation")
    public static int level(ItemStack tool) {
        if (tool.getItem() instanceof TieredItem tiered) {
            return tiered.getTier().getLevel();
        }
        // Shears are the best there is for cloth.
        return tool.getItem() instanceof ShearsItem ? 3 : 2;
    }

    /** The tool for the material the item is made of. */
    public static ToolKind forPart(ItemStack part) {
        Item item = part.getItem();
        if (part.is(ItemTags.PLANKS) || part.is(ItemTags.LOGS) || part.is(ItemTags.WOODEN_SLABS)
                || part.is(ItemTags.BOATS) || part.is(Tags.Items.RODS_WOODEN) || part.is(Tags.Items.CHESTS_WOODEN)
                || item == Items.BOWL) {
            return AXE;
        }
        // Cloth, leather, plants and the soft things of the kitchen.
        if (part.is(ItemTags.WOOL) || part.is(ItemTags.WOOL_CARPETS) || part.is(ItemTags.LEAVES)
                || part.is(ItemTags.FLOWERS) || part.is(Tags.Items.STRING) || part.is(Tags.Items.LEATHER)
                || part.is(Tags.Items.FEATHERS) || part.is(Tags.Items.SEEDS) || part.is(Tags.Items.CROPS)
                || part.is(Tags.Items.DYES) || part.is(Tags.Items.EGGS) || part.is(Tags.Items.MUSHROOMS)
                || part.is(Tags.Items.SLIMEBALLS) || item.isEdible() || item == Items.SUGAR || item == Items.PAPER
                || item == Items.BOOK || item == Items.SUGAR_CANE || item == Items.BAMBOO || item == Items.RABBIT_HIDE
                || item == Items.HONEYCOMB || item == Items.PHANTOM_MEMBRANE) {
            return SHEARS;
        }
        if (part.is(Tags.Items.SAND) || part.is(Tags.Items.GRAVEL) || item == Items.CLAY_BALL || item == Items.SNOWBALL) {
            return SHOVEL;
        }
        if (item instanceof BlockItem blockItem) {
            BlockState state = blockItem.getBlock().defaultBlockState();
            if (state.is(BlockTags.MINEABLE_WITH_AXE)) {
                return AXE;
            }
            if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
                return SHOVEL;
            }
            if (state.is(BlockTags.MINEABLE_WITH_HOE)) {
                return SHEARS;
            }
        }
        // Metal, gems, dust, stone and whatever else.
        return PICKAXE;
    }

    /** The tool for most of the parts. */
    static ToolKind forParts(List<Disassembly.Yield> parts) {
        float[] weight = new float[values().length];
        for (Disassembly.Yield part : parts) {
            weight[forPart(part.item()).ordinal()] += part.expected();
        }
        ToolKind best = PRIORITY[0];
        for (ToolKind kind : PRIORITY) {
            if (weight[kind.ordinal()] > weight[best.ordinal()]) {
                best = kind;
            }
        }
        return best;
    }
}
