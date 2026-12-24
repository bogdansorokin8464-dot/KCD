package com.zimovka.item;

import com.zimovka.clothing.ClothingCapability;
import com.zimovka.clothing.Garment;
import com.zimovka.clothing.Wardrobe;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Underwear or clothing, worn under the armor. Deliberately not {@code Equipable}: the vanilla armor
 * slots refuse it, it has its own place in the wardrobe. How warm it is comes from Cold Sweat's
 * insulator data, which also puts it into the tooltip.
 */
public class ClothingItem extends Item {
    /** How worn the garment is, 0 (new) to 100 (threadbare), kept on the stack itself. */
    public static final String WEAR_TAG = "zimovka_wear";

    private final Garment garment;

    public ClothingItem(Garment garment, Properties properties) {
        super(properties);
        this.garment = garment;
    }

    public Garment garment() {
        return garment;
    }

    /** The wear of a stack: years of cold and sickness eat the insulation down. */
    public static int wearOf(ItemStack stack) {
        var tag = stack.getTag();
        return tag == null ? 0 : Math.min(100, Math.max(0, tag.getInt(WEAR_TAG)));
    }

    /** Adds wear; true when it grew. Repair is a crafting recipe with wool or leather. */
    public static boolean addWear(ItemStack stack, int amount) {
        int wear = wearOf(stack);
        int next = Math.min(100, wear + amount);
        if (next == wear) {
            return false;
        }
        stack.getOrCreateTag().putInt(WEAR_TAG, next);
        return true;
    }

    /** Puts the garment on; what was worn in its place comes into the hand. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        Wardrobe wardrobe = ClothingCapability.of(player);
        if (wardrobe == null) {
            return InteractionResultHolder.pass(held);
        }
        ItemStack worn = wardrobe.get(garment.layer(), garment.part());
        if (ItemStack.matches(held, worn)) {
            return InteractionResultHolder.fail(held);
        }
        ItemStack taken = worn.copy();
        if (!level.isClientSide) {
            wardrobe.set(garment.layer(), garment.part(), held.copyWithCount(1));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER,
                    player.getSoundSource(), 1, 1);
        }
        return InteractionResultHolder.sidedSuccess(taken, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.zimovka.worn_as", Component.translatable(garment.layer().translationKey()))
                .withStyle(ChatFormatting.GRAY));
        int wear = wearOf(stack);
        if (wear > 0) {
            tooltip.add(Component.translatable("tooltip.zimovka.wear", wear).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
