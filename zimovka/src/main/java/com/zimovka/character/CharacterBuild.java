package com.zimovka.character;

import com.zimovka.ZimovkaMod;
import com.zimovka.network.ZimovkaNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.*;

/** Persistent character creation choices and their live gameplay modifiers. */
@Mod.EventBusSubscriber(modid=ZimovkaMod.MOD_ID)
public final class CharacterBuild {
    private static final String ROOT="zimovka_character";
    private static final String DONE="created";
    private static final String CHOICES="perks";
    private static final String OPEN_DELAY="zimovka_character_open_delay";
    private static final Map<CharacterPerk, Map<Attribute,Double>> EFFECTS=new EnumMap<>(CharacterPerk.class);
    private static final UUID BASE=UUID.fromString("1b1d5a17-145f-41e6-9822-4d4ec5c20000");
    static {
        add(CharacterPerk.STRONG,Attributes.ATTACK_DAMAGE,.15); add(CharacterPerk.WEAK,Attributes.ATTACK_DAMAGE,-.15);
        add(CharacterPerk.RUNNER,Attributes.MOVEMENT_SPEED,.12); add(CharacterPerk.SLOW,Attributes.MOVEMENT_SPEED,-.12);
        add(CharacterPerk.TOUGH,Attributes.MAX_HEALTH,4); add(CharacterPerk.FRAIL,Attributes.MAX_HEALTH,-4); add(CharacterPerk.BAD_BACK,Attributes.MAX_HEALTH,-2);
        add(CharacterPerk.SWIFT_HANDS,Attributes.ATTACK_SPEED,.10); add(CharacterPerk.SLOW_HANDS,Attributes.ATTACK_SPEED,-.10); add(CharacterPerk.SHAKY,Attributes.ATTACK_SPEED,-.08);
        add(CharacterPerk.PACK_MULE,Attributes.ARMOR,1);
        add(CharacterPerk.LUCKY,Attributes.LUCK,1); add(CharacterPerk.UNLUCKY,Attributes.LUCK,-1);
        add(CharacterPerk.STURDY,Attributes.ARMOR_TOUGHNESS,1); add(CharacterPerk.FRAGILE,Attributes.ARMOR_TOUGHNESS,-1);
        add(CharacterPerk.LIGHTWEIGHT,Attributes.KNOCKBACK_RESISTANCE,-.15);
    }
    private CharacterBuild(){}
    private static void add(CharacterPerk perk, Attribute attribute, double amount){EFFECTS.computeIfAbsent(perk,k->new HashMap<>()).merge(attribute,amount,Double::sum);}
    public static boolean created(Player p){return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT).getBoolean(DONE);}
    public static Set<CharacterPerk> perks(Player p){Set<CharacterPerk> out=EnumSet.noneOf(CharacterPerk.class); ListTag list=p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT).getList(CHOICES,8); for(int i=0;i<list.size();i++)CharacterPerk.byName(list.getString(i)).ifPresent(out::add); return out;}
    public static void set(Player p, Collection<CharacterPerk> perks){CompoundTag persisted=p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG); CompoundTag data=persisted.getCompound(ROOT); ListTag list=new ListTag(); perks.stream().sorted(Comparator.comparing(CharacterPerk::name)).forEach(x->list.add(StringTag.valueOf(x.name()))); data.put(CHOICES,list); data.putBoolean(DONE,true); persisted.put(ROOT,data); p.getPersistentData().put(Player.PERSISTED_NBT_TAG,persisted); apply(p);}
    public static boolean isCreated(Player p){return created(p);}
    public static boolean isBalanced(Collection<CharacterPerk> perks){return !perks.isEmpty() && perks.stream().mapToInt(CharacterPerk::points).sum()==0;}
    private static void apply(Player p){
        for(var entry:EFFECTS.entrySet()) for(var effect:entry.getValue().entrySet()){
            AttributeInstance instance=p.getAttribute(effect.getKey()); if(instance==null)continue;
            UUID id=UUID.nameUUIDFromBytes((BASE+":"+entry.getKey().name()+":"+effect.getKey().getDescriptionId()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            instance.removeModifier(id);
            if(perks(p).contains(entry.getKey())) {
                AttributeModifier.Operation operation = entry.getKey() == CharacterPerk.TOUGH || entry.getKey() == CharacterPerk.FRAIL || entry.getKey() == CharacterPerk.BAD_BACK || entry.getKey() == CharacterPerk.PACK_MULE || entry.getKey() == CharacterPerk.STURDY || entry.getKey() == CharacterPerk.FRAGILE || entry.getKey() == CharacterPerk.LUCKY || entry.getKey() == CharacterPerk.UNLUCKY ? AttributeModifier.Operation.ADDITION : AttributeModifier.Operation.MULTIPLY_BASE;
                instance.addTransientModifier(new AttributeModifier(id,"zimovka perk: "+entry.getKey().name(),effect.getValue(),operation));
            }
        }
        // Cold Sweat attributes are optional at runtime but required by this mod.
        for(String key:List.of("cold_dampening","heat_dampening")){
            Attribute attribute=ForgeRegistries.ATTRIBUTES.getValue(new ResourceLocation("cold_sweat",key));
            if(attribute==null)continue; AttributeInstance instance=p.getAttribute(attribute); if(instance==null)continue;
            boolean cold=key.startsWith("cold"); CharacterPerk good=cold?CharacterPerk.COLD_HARDY:CharacterPerk.HEAT_HARDY; CharacterPerk bad=cold?CharacterPerk.COLD_SENSITIVE:CharacterPerk.HEAT_SENSITIVE;
            UUID goodId=UUID.nameUUIDFromBytes((BASE+":"+good.name()).getBytes(java.nio.charset.StandardCharsets.UTF_8)); UUID badId=UUID.nameUUIDFromBytes((BASE+":"+bad.name()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            instance.removeModifier(goodId);instance.removeModifier(badId);
            if(perks(p).contains(good))instance.addTransientModifier(new AttributeModifier(goodId,"zimovka "+good.name(),.25,AttributeModifier.Operation.MULTIPLY_BASE));
            if(perks(p).contains(bad))instance.addTransientModifier(new AttributeModifier(badId,"zimovka "+bad.name(),-.25,AttributeModifier.Operation.MULTIPLY_BASE));
        }
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event){
        if(event.phase!=TickEvent.Phase.END || event.player.level().isClientSide)return;
        Player player=event.player;
        if(!created(player)){
            CompoundTag persisted=player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
            if(persisted.contains(OPEN_DELAY)){
                int ticks=persisted.getInt(OPEN_DELAY)-1;
                if(ticks<=0){persisted.remove(OPEN_DELAY);ZimovkaNetwork.openCharacterCreation((net.minecraft.server.level.ServerPlayer)player);}
                else persisted.putInt(OPEN_DELAY,ticks);
                player.getPersistentData().put(Player.PERSISTED_NBT_TAG,persisted);
            }
            return;
        }
        Set<CharacterPerk> p=perks(player);
        if(p.contains(CharacterPerk.HUNGRY)&&player.tickCount%100==0)player.causeFoodExhaustion(.1f);
        if(player.tickCount%20==0){apply(player);float factor=p.contains(CharacterPerk.LIGHTFOOT)?.10f:0f;if(player.isCrouching()&&p.contains(CharacterPerk.HEAVY_FOOTED))factor-=.10f;setCrouchModifier(player,factor);if(p.contains(CharacterPerk.NIGHT_EYES)&&player.level().getMaxLocalRawBrightness(player.blockPosition())<7&&!player.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION))player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION,240,0,true,false));}
    }
    private static void setCrouchModifier(Player p,double amount){AttributeInstance speed=p.getAttribute(Attributes.MOVEMENT_SPEED);if(speed==null)return;UUID id=UUID.nameUUIDFromBytes((BASE+":crouch").getBytes(java.nio.charset.StandardCharsets.UTF_8));speed.removeModifier(id);if(amount!=0)speed.addTransientModifier(new AttributeModifier(id,"zimovka crouch trait",amount,AttributeModifier.Operation.MULTIPLY_BASE));}
    @SubscribeEvent public static void experience(PlayerXpEvent.XpChange event){Player player=event.getEntity();if(perks(player).contains(CharacterPerk.QUICK_LEARNER))event.setAmount(Math.round(event.getAmount()*1.15f));}
    @SubscribeEvent public static void hurt(LivingHurtEvent event){if(event.getEntity() instanceof Player player){Set<CharacterPerk> p=perks(player);float amount=event.getAmount();if(event.getSource().getEntity() instanceof Player attacker){Set<CharacterPerk> attack=perks(attacker);if(attack.contains(CharacterPerk.MARKSMAN))amount*=1.10f;if(attack.contains(CharacterPerk.POOR_AIM))amount*=.85f;}if(p.contains(CharacterPerk.FRAGILE))amount*=1.15f;if(p.contains(CharacterPerk.STURDY))amount*=.90f;event.setAmount(amount);}}
    @SubscribeEvent public static void mining(PlayerEvent.BreakSpeed event){Set<CharacterPerk> p=perks(event.getEntity());float speed=event.getNewSpeed();if(p.contains(CharacterPerk.HANDY))speed*=1.15f;if(p.contains(CharacterPerk.CLUMSY))speed*=.85f;if(p.contains(CharacterPerk.SHAKY))speed*=.92f;event.setNewSpeed(speed);}
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event){if(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player && !created(player)){CompoundTag persisted=player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);persisted.putInt(OPEN_DELAY,60);player.getPersistentData().put(Player.PERSISTED_NBT_TAG,persisted);}}
    @SubscribeEvent public static void clone(PlayerEvent.Clone event){CompoundTag old=event.getOriginal().getPersistentData().getCompound(Player.PERSISTED_NBT_TAG); if(old.contains(ROOT))event.getEntity().getPersistentData().put(Player.PERSISTED_NBT_TAG,old.copy());}
}
