package com.zimovka.item;

import com.zimovka.health.HealthCapability;
import com.zimovka.health.HealthEvents;
import com.zimovka.health.Medicine;
import com.zimovka.health.PlayerHealth;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A remedy that is drunk, swallowed or applied. */
public class MedicineItem extends Item {
    private static final int COOLDOWN_TICKS = 60;

    private final Medicine medicine;
    @Nullable
    private final Item container;

    public MedicineItem(Medicine medicine, @Nullable Item container, Properties properties) {
        super(properties);
        this.medicine = medicine;
        this.container = container;
    }

    public Medicine medicine() {
        return medicine;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        PlayerHealth health = HealthCapability.of(player);
        if (health != null && !medicine.isUseful(health)) {
            if (level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.zimovka.not_needed"), true);
            }
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return medicine == Medicine.BANDAGE || medicine == Medicine.FROSTBITE_SALVE
                || medicine == Medicine.PLANTAIN_COMPRESS || medicine == Medicine.COOLING_GEL ? 40 : 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return switch (medicine) {
            case BANDAGE, FROSTBITE_SALVE, PLANTAIN_COMPRESS, COOLING_GEL -> UseAnim.BRUSH;
            case FEVER_PILLS, ACTIVATED_CHARCOAL, COUGH_DROPS, VITAMINS, PAINKILLERS, FLU_VACCINE -> UseAnim.EAT;
            case ANTISEPTIC, HERBAL_TEA, ANTIBIOTICS, HONEY_TEA -> UseAnim.DRINK;
        };
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) {
            return stack;
        }
        HealthEvents.useMedicine(player, medicine);
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        if (player.getAbilities().instabuild) {
            return stack;
        }
        stack.shrink(1);
        if (container == null) {
            return stack;
        }
        ItemStack empty = new ItemStack(container);
        if (stack.isEmpty()) {
            return empty;
        }
        if (!player.getInventory().add(empty)) {
            player.drop(empty, false);
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.zimovka." + medicine.id()).withStyle(ChatFormatting.GRAY));
    }
}
