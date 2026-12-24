package com.zimovka.clothing;

import com.zimovka.ZimovkaMod;
import com.zimovka.network.ZimovkaNetwork;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Keeps the clothes through saving, death and travel, and tells the clients who wears what. */
@Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID)
public final class ClothingEvents {
    private static final ResourceLocation CAPABILITY_ID = new ResourceLocation(ZimovkaMod.MOD_ID, "clothing");

    private ClothingEvents() {
    }

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            ClothingCapability.Provider provider = new ClothingCapability.Provider();
            event.addCapability(CAPABILITY_ID, provider);
            event.addListener(provider::invalidate);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
            Wardrobe wardrobe = ClothingCapability.of(player);
            if (wardrobe != null && wardrobe.takeChanged()) {
                ZimovkaNetwork.syncClothing(player, wardrobe);
            }
        }
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        sync(event.getEntity());
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        sync(event.getEntity());
    }

    @SubscribeEvent
    public static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        sync(event.getEntity());
    }

    /** Someone comes into view: show what they wear. */
    @SubscribeEvent
    public static void startTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer wearer && event.getEntity() instanceof ServerPlayer watcher) {
            Wardrobe wardrobe = ClothingCapability.of(wearer);
            if (wardrobe != null) {
                ZimovkaNetwork.showClothing(watcher, wearer, wardrobe);
            }
        }
    }

    private static void sync(Player player) {
        if (player instanceof ServerPlayer server) {
            Wardrobe wardrobe = ClothingCapability.of(server);
            if (wardrobe != null) {
                wardrobe.takeChanged();
                ZimovkaNetwork.syncClothing(server, wardrobe);
            }
        }
    }

    /** The new body gets what the old one still wears: everything, unless it was dropped on death. */
    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        Wardrobe old = ClothingCapability.of(event.getOriginal());
        Wardrobe copy = ClothingCapability.of(event.getEntity());
        if (old != null && copy != null) {
            copy.load(old.save());
        }
        event.getOriginal().invalidateCaps();
    }

    /** Clothes drop on death with everything else, unless the inventory is kept. */
    @SubscribeEvent
    public static void drop(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            return;
        }
        Wardrobe wardrobe = ClothingCapability.of(player);
        if (wardrobe == null) {
            return;
        }
        for (int i = 0; i < Wardrobe.SIZE; i++) {
            ItemStack stack = wardrobe.items().getStackInSlot(i);
            if (stack.isEmpty()) {
                continue;
            }
            wardrobe.items().setStackInSlot(i, ItemStack.EMPTY);
            if (!EnchantmentHelper.hasVanishingCurse(stack)) {
                event.getDrops().add(scattered(player, stack));
            }
        }
    }

    /** Thrown around the body the way vanilla scatters the inventory. */
    private static ItemEntity scattered(ServerPlayer player, ItemStack stack) {
        ItemEntity item = new ItemEntity(player.level(), player.getX(), player.getEyeY() - 0.3, player.getZ(), stack);
        item.setPickUpDelay(40);
        float speed = player.getRandom().nextFloat() * 0.5F;
        float angle = player.getRandom().nextFloat() * Mth.TWO_PI;
        item.setDeltaMovement(-Mth.sin(angle) * speed, 0.2, Mth.cos(angle) * speed);
        return item;
    }
}
