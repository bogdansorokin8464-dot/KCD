package com.zimovka.network;

import com.zimovka.client.screen.DisassemblyScreen;
import com.zimovka.disassembly.Disassembly;
import com.zimovka.disassembly.ToolKind;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** What the server will make of the item in the disassembly menu, to show it to the player. */
public record DisassemblyPlanPacket(int containerId, Disassembly.Plan plan) {
    void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(containerId);
        buffer.writeEnum(plan.status());
        buffer.writeEnum(plan.tool());
        buffer.writeFloat(plan.share());
        buffer.writeVarInt(plan.ticks());
        buffer.writeVarInt(plan.wear());
        buffer.writeVarInt(plan.yields().size());
        for (Disassembly.Yield yield : plan.yields()) {
            buffer.writeItem(yield.item());
            buffer.writeFloat(yield.expected());
        }
    }

    static DisassemblyPlanPacket decode(FriendlyByteBuf buffer) {
        int containerId = buffer.readVarInt();
        Disassembly.Status status = buffer.readEnum(Disassembly.Status.class);
        ToolKind tool = buffer.readEnum(ToolKind.class);
        float share = buffer.readFloat();
        int ticks = buffer.readVarInt();
        int wear = buffer.readVarInt();
        int size = buffer.readVarInt();
        List<Disassembly.Yield> yields = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            yields.add(new Disassembly.Yield(buffer.readItem(), buffer.readFloat()));
        }
        return new DisassemblyPlanPacket(containerId, new Disassembly.Plan(status, tool, share, ticks, wear, yields));
    }

    void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DisassemblyScreen.accept(this));
    }
}
