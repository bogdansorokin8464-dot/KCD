#!/usr/bin/env python3
"""Generate the 720-item survival catalog, item models, translations, and 16x16 pixel icons."""
from pathlib import Path
import json, math, random, struct, zlib

ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'src/main/resources/assets/zimovka'
JAVA=ROOT/'src/main/java/com/zimovka/registry/SurvivalItems.java'

weapons_adj=[('weathered','Обветшалый'),('field','Полевой'),('scout','Разведчика'),('frostbitten','Обледеневший'),('salvaged','Собранный из обломков'),('military','Военный'),('homemade','Самодельный'),('blackened','Закопчённый'),('balanced','Сбалансированный'),('notched','Зазубренный')]
weapon_types=[('hunting_knife','охотничий нож'),('hatchet','топорик'),('ice_pick','ледоруб'),('spear','копьё'),('machete','мачете'),('short_sword','короткий меч'),('hand_axe','ручной топор'),('fighting_knife','боевой нож')]
armor_sets=[('wolfhide','волчья шкура'),('deerskin','оленья кожа'),('bearhide','медвежья шкура'),('canvas','брезент'),('wool','грубая шерсть'),('quilted','стёганая ткань'),('scout','разведчик'),('ranger','лесничий'),('arctic','арктик'),('salvaged','сборная броня'),('military','военный'),('mountaineer','альпинист'),('fisher','рыбак'),('trapper','охотник'),('tundra','тундра'),('patched','латаная броня'),('reinforced','усиленная броня'),('frostguard','морозный страж'),('nomad','кочевник'),('expedition','экспедиция')]
armor_parts=[('helmet','шлем'),('chestplate','нагрудник'),('leggings','поножи'),('boots','ботинки')]
util_prefix=[('field','полевой'),('worn','потёртый'),('handmade','самодельный'),('reinforced','усиленный'),('weatherproof','непромокаемый'),('salvaged','найденный'),('military','военный'),('compact','компактный'),('insulated','утеплённый'),('folding','складной'),('patched','латаный'),('reliable','надёжный'),('antique','старый'),('emergency','аварийный'),('lightweight','лёгкий'),('heavy_duty','прочный'),('scout','разведчика'),('frostbitten','обледеневший'),('improvised','переделанный'),('expedition','экспедиционный')]
util_nouns=[('backpack','рюкзак'),('compass','компас'),('lantern','фонарь'),('canteen','фляга'),('sleeping_bag','спальный мешок'),('fishing_kit','набор для рыбалки'),('sewing_kit','набор для шитья'),('toolbox','ящик инструментов'),('radio','радиоприёмник'),('binoculars','бинокль'),('flare','сигнальная ракета'),('rope','верёвка'),('snowshoes','снегоступы'),('water_filter','фильтр для воды')]
food_base=[('smoked_trout','копчёная форель'),('dried_meat','вяленое мясо'),('bean_stew','фасолевое рагу'),('root_soup','суп из кореньев'),('berry_pie','пирог с ягодами'),('oat_bread','овсяный хлеб'),('mushroom_porridge','грибная каша'),('fish_chowder','рыбная похлёбка'),('venison_roast','жаркое из оленины'),('potato_hash','картофельная запеканка'),('herbal_biscuit','травяное печенье'),('canned_sardines','сардины'),('snowberry_jam','варенье из снежных ягод'),('pine_needle_tea','чай из хвои'),('salted_pork','солёная свинина'),('wild_greens_salad','салат из дикоросов'),('hard_cheese','твёрдый сыр'),('sweet_condensed_milk','сгущённое молоко'),('campfire_skewer','шашлык на костре'),('emergency_ration','аварийный паёк')]
food_variants=[('plain','обычный'),('salted','солёный'),('peppered','с перцем'),('smoked','копчёный'),('dried','сушёный'),('spiced','пряный'),('frozen','замороженный'),('cured','вяленый'),('herbal','с травами'),('rich','сытный'),('small','маленький'),('large','большой'),('homestyle','домашний'),('winter','зимний')]

def make_catalog():
 out=[]
 for a,ar in weapons_adj:
  for t,tr in weapon_types:
   out.append(dict(id=f'{a}_{t}',kind='weapon',en=f'{a.replace("_"," ").title()} {t.replace("_"," ").title()}',ru=f'{ar} {tr}',model='melee'))
 for i,(name,ru_name) in enumerate(armor_sets):
  for part,ru_part in armor_parts:
   out.append(dict(id=f'{name}_{part}',kind='armor',en=f'{name.replace("_"," ").title()} {part.title()}',ru=f'{ru_name}: {ru_part}',model=part,armor_set=i))
 for pre,ru_pre in util_prefix:
  for noun,ru_noun in util_nouns:
   out.append(dict(id=f'{pre}_{noun}',kind='utility',en=f'{pre.replace("_"," ").title()} {noun.replace("_"," ").title()}',ru=f'{ru_noun.title()} — {ru_pre}'))
 for base,ru_base in food_base:
  for variant,ru_variant in food_variants:
   out.append(dict(id=f'{variant}_{base}',kind='food',en=f'{variant.replace("_"," ").title()} {base.replace("_"," ").title()}',ru=f'{ru_base.title()} ({ru_variant})'))
 assert len(out)==720, len(out)
 assert len({x['id'] for x in out})==720
 return out

# tiny RGB sprite sheet writer; all pixels are generated from the item seed, yielding distinct icons.
def png(path,pixels):
 raw=b''.join(b'\0'+bytes(c for rgba in row for c in rgba) for row in pixels)
 def chunk(t,d): return struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d)&0xffffffff)
 data=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>2I5B',16,16,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw,9))+chunk(b'IEND',b'')
 path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(data)

def icon(item,n):
 rng=random.Random(n*7919+31); canv=[[(0,0,0,0) for _ in range(16)] for _ in range(16)]
 base=[(158,166,158),(131,116,91),(119,140,150),(174,139,99),(117,132,103),(183,172,142),(122,110,103),(174,155,129),(104,127,132),(148,135,112)][n%10]
 def put(x,y,c):
  if 0<=x<16 and 0<=y<16: canv[y][x]=tuple(c)+(255,) if len(c)==3 else tuple(c)
 def box(x0,y0,x1,y1,c):
  for yy in range(y0,y1+1):
   for xx in range(x0,x1+1): put(xx,yy,c)
 dark=tuple(max(0,v-65) for v in base); light=tuple(min(255,v+48) for v in base); accent=[(191,151,91),(92,135,151),(177,182,173),(127,148,113)][n%4]
 kind=item['kind']
 if kind=='weapon':
  # Diagonal blade and wrapped grip; different blade finishes and guards distinguish variants.
  for k in range(10):
   x=13-k;y=2+k;put(x,y,light if k%3 else (220,218,195));put(x-1,y,dark)
  for dx in range(-1,2):put(5+dx,10,accent)
  for k in range(4):put(4-k,11+k,dark if k%2 else base)
  put(3,14,light);put(2,15,dark)
  if n%8 in (2,3): put(13,1,accent);put(14,0,light)
 elif kind=='armor':
  part=item['model']
  if part=='helmet':
   box(4,3,11,4,dark);box(3,5,12,9,base);box(5,10,10,10,light);box(5,6,10,7,light);box(6,8,9,8,dark)
  elif part=='chestplate':
   box(5,2,10,3,dark);box(3,4,12,11,base);box(1,5,3,9,light);box(12,5,14,9,dark);box(6,4,9,10,light)
  elif part=='leggings':
   box(4,2,11,5,base);box(4,6,7,13,dark);box(8,6,11,13,light);box(5,14,6,14,accent);box(9,14,10,14,accent)
  else:
   box(4,3,11,9,base);box(3,10,7,14,dark);box(8,10,12,14,light);box(2,14,7,15,accent);box(8,14,13,15,accent)
  put(7,7,accent);put(8,7,accent)
 elif kind=='food':
  # edible packet, bowl or loaf silhouette with a category-specific garnish
  if n%4==0:
   box(4,3,11,12,base);box(5,2,10,2,light);box(5,13,10,13,dark);box(6,6,9,9,accent)
  elif n%4==1:
   box(3,6,12,11,base);box(4,4,11,5,light);box(5,12,10,12,dark);put(7,7,accent);put(8,8,accent)
  elif n%4==2:
   box(3,5,12,10,base);box(4,4,11,4,light);box(4,11,11,11,dark);box(6,7,9,8,accent)
  else:
   box(5,3,10,12,base);box(4,5,11,10,light);box(6,7,9,9,accent)
  for _ in range(3):put(rng.randrange(5,11),rng.randrange(5,11),accent)
 else:
  # survival kit icons vary among compass, lamp, rope, pouch and tools.
  shape=n%6
  if shape==0:
   box(3,3,12,12,base);box(4,4,11,11,light);put(8,5,accent);put(6,9,dark);put(9,9,dark)
  elif shape==1:
   box(5,2,10,4,dark);box(4,5,11,12,base);box(6,6,9,9,accent);box(5,13,10,13,dark)
  elif shape==2:
   for k in range(9):put(3+k,4+k,base);put(4+k,4+k,dark)
   box(2,11,6,13,accent)
  elif shape==3:
   box(3,4,12,12,base);box(5,2,10,4,dark);box(5,7,10,10,accent)
  elif shape==4:
   box(3,6,12,10,base);box(5,4,10,12,light);put(7,7,accent);put(8,8,accent)
  else:
   box(4,3,11,12,base);box(5,4,10,11,light);box(6,6,9,9,accent)
 # deterministic flecks and dark border provide crisp, aged pixel-art texture.
 for _ in range(4):
  x,y=rng.randrange(3,13),rng.randrange(3,13)
  if canv[y][x]!=(0,0,0,0): put(x,y, rng.choice((dark,light,accent)))
 return canv

def java_source(items):
 rows=[]
 for i,it in enumerate(items): rows.append(f'        register(items, "{it["id"]}", Kind.{it["kind"].upper()}, {it.get("armor_set",-1)}, {i});')
 return '''package com.zimovka.registry;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import java.util.*;

/** Additional survival catalog: exactly 80 weapons, 80 armor pieces, 280 utility items and 280 foods. */
public final class SurvivalItems {
    public enum Kind { WEAPON, ARMOR, UTILITY, FOOD }
    public record Entry(String id, Kind kind, int armorSet, int index, RegistryObject<Item> item) { }
    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static final ArmorMaterial[] ARMOR = new ArmorMaterial[20];
    private SurvivalItems() { }
    public static List<Entry> register(DeferredRegister<Item> items) {
        if (!ENTRIES.isEmpty()) return Collections.unmodifiableList(ENTRIES);
        for (int i=0;i<ARMOR.length;i++) ARMOR[i]=new SurvivalArmorMaterial(i);
'''+ '\n'.join(rows)+'''
        return Collections.unmodifiableList(ENTRIES);
    }
    private static void register(DeferredRegister<Item> register, String id, Kind kind, int armorSet, int index) {
        RegistryObject<Item> object=register.register(id, () -> create(kind, armorSet, index));
        ENTRIES.add(new Entry(id,kind,armorSet,index,object));
    }
    private static Item create(Kind kind, int armorSet, int index) {
        return switch(kind) {
            case WEAPON -> new SwordItem(switch(index % 5) { case 0 -> Tiers.WOOD; case 1 -> Tiers.STONE; case 2 -> Tiers.IRON; case 3 -> Tiers.GOLD; default -> Tiers.DIAMOND; }, 1 + index % 3, -2.4F + (index % 5)*0.12F, new Item.Properties().durability(120 + index%5*70));
            case ARMOR -> {
                ArmorItem.Type type=switch(index % 4) { case 0 -> ArmorItem.Type.HELMET; case 1 -> ArmorItem.Type.CHESTPLATE; case 2 -> ArmorItem.Type.LEGGINGS; default -> ArmorItem.Type.BOOTS; };
                yield new ArmorItem(ARMOR[armorSet],type,new Item.Properties());
            }
            case FOOD -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(2+index%7).saturationMod(0.15F+(index%6)*0.1F).build()));
            case UTILITY -> new Item(new Item.Properties().stacksTo(16 + (index % 49)));
        };
    }
    public static List<Entry> entries() { return Collections.unmodifiableList(ENTRIES); }
    private static final class SurvivalArmorMaterial implements ArmorMaterial {
        private final int tier;
        SurvivalArmorMaterial(int tier) { this.tier=tier; }
        @Override public int getDurabilityForType(ArmorItem.Type type) { return new int[]{11,16,15,13}[type.ordinal()]*(18+tier*2); }
        @Override public int getDefenseForType(ArmorItem.Type type) { return new int[]{1,3,2,1}[type.ordinal()] + tier/7; }
        @Override public int getEnchantmentValue() { return 5+tier; }
        @Override public net.minecraft.sounds.SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
        @Override public String getName() { return "zimovka:survival_armor_"+tier; }
        @Override public float getToughness() { return tier/10.0F; }
        @Override public float getKnockbackResistance() { return Math.min(.15F,tier*.007F); }
    }
}
'''

def main():
 items=make_catalog()
 (ROOT/'item_catalog.json').write_text(json.dumps(items,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
 JAVA.write_text(java_source(items),encoding='utf8')
 models=ASSETS/'models/item'; textures=ASSETS/'textures/item'
 en=json.loads((ASSETS/'lang/en_us.json').read_text(encoding='utf8'));ru=json.loads((ASSETS/'lang/ru_ru.json').read_text(encoding='utf8'))
 for i,it in enumerate(items):
  (models/(it['id']+'.json')).write_text(json.dumps({'parent':'minecraft:item/generated','textures':{'layer0':f'zimovka:item/{it["id"]}'}},indent=2)+'\n',encoding='utf8')
  png(textures/(it['id']+'.png'),icon(it,i))
  en[f'item.zimovka.{it["id"]}']=it['en']
  ru[f'item.zimovka.{it["id"]}']=it['ru']
 for path,data in [(ASSETS/'lang/en_us.json',en),(ASSETS/'lang/ru_ru.json',ru)]:path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
 print(f'Generated {len(items)} entries, {len(items)} textures, {len(items)} item models.')

if __name__=='__main__':main()
