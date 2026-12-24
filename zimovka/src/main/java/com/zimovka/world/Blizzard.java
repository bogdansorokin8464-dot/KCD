package com.zimovka.world;

import com.zimovka.ZimovkaMod;
import com.zimovka.network.ZimovkaNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * A snowstorm rolls in now and then: the wind out in the open bites much harder and the fog
 * closes in, until it blows itself out. Roofed heads are spared the worst of it.
 */
@Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID)
public final class Blizzard {
    /** Set on the client by the sync packet; what the fog looks like there. */
    public static volatile boolean clientActive;

    private Blizzard() {
    }

    /** The storm state of one level, kept with the world. */
    static final class Data extends SavedData {
        long until;
        long next;

        static Data of(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(Data::new, Data::load, ZimovkaMod.MOD_ID + "_blizzard");
        }

        private static Data load(CompoundTag tag) {
            Data data = new Data();
            data.until = tag.getLong("until");
            data.next = tag.getLong("next");
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putLong("until", until);
            tag.putLong("next", next);
            return tag;
        }
    }

    /** Whether a storm is blowing in this level right now. */
    public static boolean isActive(Level level) {
        if (level instanceof ServerLevel server) {
            Data data = server.getDataStorage().get(Data.class, ZimovkaMod.MOD_ID + "_blizzard");
            return data != null && level.getGameTime() < data.until;
        }
        return clientActive && level.isClientSide();
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)
                || level.dimension() != Level.OVERWORLD) {
            return;
        }
        Data data = Data.of(level);
        long now = level.getGameTime();
        boolean active = now < data.until;
        if (data.next == 0 && data.until == 0) {
            data.next = now + 2400 + level.random.nextInt(3600);
            data.setDirty();
        }
        if (active && now >= data.until) {
            data.until = 0;
            data.next = now + 12000 + level.random.nextInt(12000);
            data.setDirty();
            announce(level, false);
        } else if (!active && now >= data.next) {
            if (level.random.nextFloat() < 0.18F) {
                data.until = now + 3600 + level.random.nextInt(3600);
                data.setDirty();
                announce(level, true);
            } else {
                data.next = now + 6000 + level.random.nextInt(6000);
                data.setDirty();
            }
        }
    }

    private static void announce(ServerLevel level, boolean coming) {
        for (ServerPlayer player : level.players()) {
            player.sendSystemMessage(Component.translatable(coming
                    ? "message.zimovka.blizzard_start" : "message.zimovka.blizzard_end")
                    .withStyle(ChatFormatting.AQUA));
            ZimovkaNetwork.blizzard(player, coming);
        }
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level() instanceof ServerLevel level
                && level.dimension() == Level.OVERWORLD) {
            ZimovkaNetwork.blizzard(player, isActive(level));
        }
    }
}
