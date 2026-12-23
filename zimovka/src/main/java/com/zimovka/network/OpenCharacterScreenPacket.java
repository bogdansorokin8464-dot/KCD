package com.zimovka.network;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;
public record OpenCharacterScreenPacket(){
 public static void encode(OpenCharacterScreenPacket p,FriendlyByteBuf b){}
 public static OpenCharacterScreenPacket decode(FriendlyByteBuf b){return new OpenCharacterScreenPacket();}
 public static void handle(OpenCharacterScreenPacket p,Supplier<NetworkEvent.Context> c){c.get().enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->OpenCharacterScreenPacket::open));c.get().setPacketHandled(true);}
 private static void open(){net.minecraft.client.Minecraft minecraft=net.minecraft.client.Minecraft.getInstance();if(minecraft.screen==null)minecraft.setScreen(new com.zimovka.client.screen.CharacterCreationScreen());}
}
