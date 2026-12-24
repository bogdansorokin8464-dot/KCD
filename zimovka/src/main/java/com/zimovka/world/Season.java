package com.zimovka.world;

import com.zimovka.ZimovkaMod;
import com.zimovka.config.ZimovkaConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The year turns in this world: it starts as mild autumn, winter comes in on the third day,
 * and every day after that the frost deepens further, until the deepest winter settles in
 * and stays. The drop is subtracted from the temperature the health system and the interface
 * read; Cold Sweat itself keeps counting its own weather.
 */
@Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID)
public final class Season {
    /** Ticks in a day. */
    private static final long DAY = 24000L;
    /** The drop the frost deepens towards, in Cold Sweat's units. */
    private static final double DEEPEST = 120.0;
    /** How fast the frost deepens, in days. */
    private static final double RATE = 4.0;

    private Season() {
    }

    /** Whether the turning of the year is on. */
    public static boolean enabled() {
        return ZimovkaConfig.WINTER.get();
    }

    /** Whole days gone by since the world began; the first day is day 0. */
    public static long day(Level level) {
        return level.getGameTime() / DAY;
    }

    /**
     * How many degrees below the weather of the day the air has sunk: nothing at the very
     * start, a noticeable chill by the second day, hard frost when winter comes in on the
     * third, and the deepest winter after a few weeks. Other dimensions are left alone.
     */
    public static double drop(Level level) {
        if (!enabled() || level.dimension() != Level.OVERWORLD) {
            return 0;
        }
        double days = level.getGameTime() / (double) DAY;
        if (days <= 0) {
            return 0;
        }
        return DEEPEST * (1 - Math.exp(-days / RATE));
    }

    /** Whether winter has come in: the third day has begun. */
    public static boolean winterHasCome(Level level) {
        return day(level) >= 2;
    }

    /** The announcement of winter, kept with the world so it is said once. */
    static final class Data extends SavedData {
        boolean announced;

        static Data of(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(Data::new, Data::load, ZimovkaMod.MOD_ID + "_season");
        }

        private static Data load(CompoundTag tag) {
            Data data = new Data();
            data.announced = tag.getBoolean("announced");
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putBoolean("announced", announced);
            return tag;
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)
                || level.dimension() != Level.OVERWORLD || !enabled()) {
            return;
        }
        Data data = Data.of(level);
        if (!data.announced && winterHasCome(level)) {
            data.announced = true;
            data.setDirty();
            for (ServerPlayer player : level.players()) {
                player.sendSystemMessage(Component.translatable("message.zimovka.winter_arrived")
                        .withStyle(ChatFormatting.AQUA));
            }
        }
    }
}
