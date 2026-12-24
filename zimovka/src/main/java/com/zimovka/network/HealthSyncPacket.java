package com.zimovka.network;

import com.zimovka.client.ClientHealth;
import com.zimovka.health.Surroundings;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * The state of the receiving player's own health.
 *
 * @param bodyTemp      Cold Sweat body temperature as the player feels it
 * @param exposureTemp  the same without the fever of the diseases
 * @param worldTemp     temperature of the air around, in Cold Sweat's Minecraft units
 * @param freezingPoint the coldest air the player bears unharmed, same units
 * @param burningPoint  the hottest air the player bears unharmed, same units
 */
public record HealthSyncPacket(CompoundTag health, float bodyTemp, float exposureTemp, float worldTemp,
                               float freezingPoint, float burningPoint, Surroundings surroundings,
                               boolean nearHeat) {

    void encode(FriendlyByteBuf buffer) {
        buffer.writeNbt(health);
        buffer.writeFloat(bodyTemp);
        buffer.writeFloat(exposureTemp);
        buffer.writeFloat(worldTemp);
        buffer.writeFloat(freezingPoint);
        buffer.writeFloat(burningPoint);
        buffer.writeEnum(surroundings);
        buffer.writeBoolean(nearHeat);
    }

    static HealthSyncPacket decode(FriendlyByteBuf buffer) {
        CompoundTag health = buffer.readNbt();
        return new HealthSyncPacket(health == null ? new CompoundTag() : health, buffer.readFloat(), buffer.readFloat(),
                buffer.readFloat(), buffer.readFloat(), buffer.readFloat(),
                buffer.readEnum(Surroundings.class), buffer.readBoolean());
    }

    void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHealth.accept(this));
    }
}
