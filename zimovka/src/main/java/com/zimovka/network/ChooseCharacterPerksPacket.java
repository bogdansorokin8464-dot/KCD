package com.zimovka.network;
import com.zimovka.character.CharacterBuild;
import com.zimovka.character.CharacterPerk;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import java.util.*;
import java.util.function.Supplier;
public record ChooseCharacterPerksPacket(List<String> selected){
 public ChooseCharacterPerksPacket{selected=List.copyOf(selected);}
 public static void encode(ChooseCharacterPerksPacket p,FriendlyByteBuf b){b.writeVarInt(p.selected.size());p.selected.forEach(b::writeUtf);}
 public static ChooseCharacterPerksPacket decode(FriendlyByteBuf b){int n=b.readVarInt();if(n<0||n>40)throw new IllegalArgumentException("invalid perk count");List<String> out=new ArrayList<>();for(int i=0;i<n;i++)out.add(b.readUtf(40));return new ChooseCharacterPerksPacket(out);}
 public static void handle(ChooseCharacterPerksPacket p,Supplier<NetworkEvent.Context> c){var ctx=c.get();ctx.enqueueWork(()->{if(!(ctx.getSender() instanceof ServerPlayer player)||CharacterBuild.created(player))return;Set<CharacterPerk> perks=EnumSet.noneOf(CharacterPerk.class);for(String id:p.selected)CharacterPerk.byName(id).ifPresent(perks::add);if(perks.size()!=p.selected.size()||!CharacterBuild.isBalanced(perks))return;CharacterBuild.set(player,perks);});ctx.setPacketHandled(true);}
}
