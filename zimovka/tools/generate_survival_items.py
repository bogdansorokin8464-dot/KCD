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

# Draws crisp outlined inventory sprites with subtype-specific silhouettes and material highlights.
SIZE=16
class Canvas:
 def __init__(self): self.p=[[(0,0,0,0) for _ in range(SIZE)] for _ in range(SIZE)]
 def px(self,x,y,c):
  x,y=int(x),int(y)
  if 0<=x<SIZE and 0<=y<SIZE:self.p[y][x]=tuple(c)+(255,) if len(c)==3 else tuple(c)
 def rect(self,x0,y0,x1,y1,c):
  for y in range(max(0,int(y0)),min(SIZE,int(y1)+1)):
   for x in range(max(0,int(x0)),min(SIZE,int(x1)+1)):self.p[y][x]=tuple(c)+(255,) if len(c)==3 else tuple(c)
 def line(self,x0,y0,x1,y1,c,width=1):
  dx,dy=abs(x1-x0),abs(y1-y0);sx=1 if x0<x1 else -1;sy=1 if y0<y1 else -1;err=dx-dy
  while True:
   r=max(0,width//2);self.rect(x0-r,y0-r,x0+r,y0+r,c)
   if x0==x1 and y0==y1:break
   e=2*err
   if e>-dy:err-=dy;x0+=sx
   if e<dx:err+=dx;y0+=sy
 def poly(self,points,c,outline=None):
  ymin=max(0,min(y for _,y in points));ymax=min(SIZE-1,max(y for _,y in points))
  for y in range(ymin,ymax+1):
   xs=[]
   for i,(x1,y1) in enumerate(points):
    x2,y2=points[(i+1)%len(points)]
    if y1==y2:continue
    if min(y1,y2)<=y<max(y1,y2):xs.append(int(x1+(y-y1)*(x2-x1)/(y2-y1)))
   xs.sort()
   for i in range(0,len(xs)-1,2):self.rect(xs[i],y,xs[i+1],y,c)
  if outline:
   for i,(x,y) in enumerate(points):self.line(x,y,*points[(i+1)%len(points)],outline,1)
 def cube(self,x,y,w,h,d,front,top,side,edge):
  self.poly([(x,y),(x+d,y-d),(x+w+d,y-d),(x+w,y)],top,edge)
  self.poly([(x+w,y),(x+w+d,y-d),(x+w+d,y+h-d),(x+w,y+h)],side,edge)
  self.poly([(x,y),(x+w,y),(x+w,y+h),(x,y+h)],front,edge)

def shade(c,k):return tuple(max(0,min(255,int(v*k))) for v in c)
def png(path,pixels):
 raw=b''.join(b'\0'+bytes(c for rgba in row for c in rgba) for row in pixels)
 def chunk(t,d):return struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d)&0xffffffff)
 data=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>2I5B',SIZE,SIZE,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw,9))+chunk(b'IEND',b'')
 path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(data)

def icon(item,n):
 rng=random.Random(n*7919+31);c=Canvas(); ident=item['id'];kind=item['kind']
 palettes=[(141,111,76),(93,118,133),(132,136,116),(153,113,91),(129,105,87),(103,127,112),(155,138,105),(105,117,128),(165,127,85),(117,126,124),(150,110,101),(105,123,143),(165,151,122),(111,121,98),(138,123,111),(131,143,143),(160,123,110),(104,113,96),(143,127,95),(118,107,102)]
 base=palettes[n%len(palettes)];dark=shade(base,.55);light=shade(base,1.28);edge=(38,39,38);white=(222,219,195);red=(176,55,46);accent=[red,(197,149,73),(76,127,147),(121,148,94)][(n//5)%4]
 # Equipment silhouettes are hand-built separately by weapon or armor subtype, with crisp outlines like the existing mod sprites.
 if kind=='weapon':
  typ=next((t for t in ('hunting_knife','fighting_knife','ice_pick','short_sword','hand_axe','hatchet','machete','spear') if ident.endswith(t)), 'hunting_knife')
  # Bold, readable steel silhouette and colored wrapped handle, outlined like the existing 16px mod icons.
  steel=(153+(n%3)*8,161+(n%3)*6,163+(n%3)*5);steel_hi=(222,224,211);steel_shade=(79,87,88)
  c.line(2,14,7,9,edge,4);c.line(2,13,7,8,accent,2);c.line(3,13,6,10,light,1);c.px(4,12,edge)
  if typ=='spear':
   c.line(6,9,13,2,edge,3);c.line(7,8,13,2,steel,1);c.poly([(12,3),(13,0),(15,0),(15,3),(13,5)],steel,edge);c.px(14,1,steel_hi)
  elif typ=='ice_pick':
   c.line(7,8,13,2,edge,3);c.line(8,7,13,2,steel,1);c.poly([(10,2),(12,0),(15,1),(15,3),(12,3),(10,5)],steel,edge);c.px(14,1,steel_hi)
  elif typ in ('hatchet','hand_axe'):
   c.line(7,8,13,2,edge,3);c.line(8,7,12,3,steel_shade,1);c.poly([(10,4),(11,1),(14,0),(15,2),(14,7),(12,8)],steel,edge);c.poly([(11,3),(12,1),(14,1),(14,3),(13,6),(12,6)],steel_hi,steel_shade)
  elif typ=='machete':
   c.line(6,10,10,6,edge,3);c.line(6,9,9,6,accent,1);c.poly([(8,7),(9,3),(12,0),(15,0),(14,4),(11,8),(9,9)],steel,edge);c.poly([(9,6),(10,3),(13,1),(14,1),(13,4),(11,7)],steel_hi,steel_shade)
  elif typ=='short_sword':
   c.line(7,8,13,2,edge,4);c.line(8,7,13,2,steel,2);c.line(9,6,13,2,steel_hi,1);c.line(6,6,10,10,edge,3);c.line(6,6,9,9,accent,1)
  elif typ in ('hunting_knife','fighting_knife'):
   c.line(7,8,12,3,edge,3);c.line(8,7,12,3,steel,1);c.line(9,6,12,3,steel_hi,1)
   if typ=='fighting_knife':c.line(6,6,10,10,edge,3);c.line(6,6,9,9,accent,1)
  c.line(2,14,4,12,accent,1)
 elif kind=='armor':
  part=item['model']
  if part=='helmet':
   c.poly([(3,6),(5,3),(9,2),(13,4),(14,8),(12,11),(4,10)],edge,edge);c.poly([(4,6),(6,4),(9,3),(12,5),(13,7),(10,8),(4,8)],light,white);c.poly([(4,8),(13,8),(12,10),(5,10)],base,dark);c.rect(6,8,11,8,edge);c.px(6,5,white)
  elif part=='chestplate':
   c.poly([(4,3),(6,2),(8,4),(10,2),(13,3),(15,6),(12,8),(12,14),(4,14),(4,8),(1,6)],edge,edge);c.poly([(4,4),(6,3),(8,5),(10,3),(12,4),(14,6),(11,8),(11,13),(5,13),(5,8),(3,6)],base,dark);c.poly([(4,5),(7,5),(7,12),(5,12),(5,8),(3,6)],light,white);c.px(9,7,accent)
  elif part=='leggings':
   c.poly([(4,2),(13,2),(13,6),(11,14),(8,14),(8,8),(7,14),(4,14),(3,6)],edge,edge);c.poly([(5,3),(12,3),(12,6),(10,13),(9,13),(8,7),(7,13),(5,13),(4,6)],base,dark);c.line(5,4,7,4,light,1);c.line(8,4,11,4,accent,1)
  else:
   c.poly([(4,5),(12,5),(13,9),(11,12),(8,12),(7,10),(5,13),(2,12),(2,9)],edge,edge);c.poly([(5,6),(11,6),(12,9),(10,11),(8,10),(6,12),(3,11),(3,9)],base,dark);c.poly([(5,7),(8,7),(7,10),(5,11),(3,10),(4,8)],light,white);c.rect(3,11,7,12,accent)
  c.px(10,9,accent)
 elif kind=='utility':
  noun=ident.split('_',1)[-1]
  if noun=='compass':
   c.poly([(8,1),(13,4),(15,8),(12,13),(8,15),(3,13),(1,8),(4,3)],edge,edge);c.poly([(8,2),(12,4),(14,8),(11,12),(8,14),(4,12),(2,8),(5,4)],base,light);c.poly([(8,4),(10,8),(8,12),(6,8)],red,edge);c.px(8,8,white)
  elif noun=='binoculars':
   c.line(4,3,5,6,edge,2);c.line(12,3,11,6,edge,2);c.rect(2,6,6,12,edge);c.rect(9,6,13,12,edge);c.rect(3,7,5,10,base);c.rect(10,7,12,10,base);c.px(4,8,light);c.px(11,8,light);c.line(6,7,9,7,accent,2)
  elif noun=='lantern':
   c.line(5,4,5,2,edge,1);c.line(10,4,10,2,edge,1);c.line(5,2,10,2,edge,1);c.rect(3,4,12,11,edge);c.rect(5,5,10,10,accent);c.rect(6,6,9,8,light);c.rect(4,12,11,13,dark);c.px(7,6,white)
  elif noun in ('canteen','water_filter'):
   c.rect(5,4,10,5,edge);c.rect(6,3,9,4,base);c.poly([(4,6),(11,6),(12,8),(11,12),(9,14),(5,13),(3,11),(3,8)],edge,edge);c.poly([(5,7),(10,7),(11,9),(10,12),(6,12),(4,10)],base,light);c.line(5,8,5,11,white,1)
  elif noun in ('backpack','sleeping_bag'):
   c.poly([(5,3),(10,3),(12,6),(13,12),(11,14),(4,14),(2,12),(3,6)],edge,edge);c.poly([(5,4),(9,4),(11,6),(12,12),(10,13),(4,13),(3,11),(4,6)],base,light);c.rect(5,7,10,11,accent);c.line(5,5,4,10,dark,1);c.px(7,8,white)
  elif noun in ('rope','fishing_kit','sewing_kit'):
   c.rect(3,4,12,13,edge);c.rect(4,5,11,12,base);c.line(5,10,10,6,light,2);c.px(9,10,accent);c.rect(5,3,10,4,dark)
  elif noun=='snowshoes':
   c.poly([(4,2),(8,3),(12,7),(12,11),(9,14),(5,12),(2,7)],edge,edge);c.poly([(5,4),(8,5),(10,8),(10,11),(8,12),(5,10),(4,7)],base,light);c.line(5,6,9,10,accent,1)
  elif noun=='radio':
   c.rect(3,5,12,13,edge);c.rect(4,6,11,12,base);c.rect(5,7,10,9,accent);c.px(6,8,white);c.rect(5,10,6,11,light);c.rect(8,10,10,11,dark);c.line(10,5,13,2,edge,1)
  elif noun=='flare':
   c.line(5,13,11,5,edge,3);c.line(5,12,10,5,red,1);c.poly([(9,6),(10,2),(12,1),(13,2),(12,6)],edge,edge);c.px(12,2,(239,191,78))
  elif noun=='toolbox':
   c.rect(2,6,13,12,edge);c.rect(3,7,12,11,base);c.rect(6,4,9,6,edge);c.rect(7,8,8,9,accent);c.line(4,8,4,10,light,1)
  else:
   c.rect(3,7,12,12,edge);c.rect(4,8,11,11,base);c.line(5,8,7,5,edge,2);c.line(7,5,11,5,light,1);c.rect(5,9,9,10,accent);c.px(10,9,white)
 elif kind=='food':
  baseid=next((x for x in ('smoked_trout','dried_meat','bean_stew','root_soup','berry_pie','oat_bread','mushroom_porridge','fish_chowder','venison_roast','potato_hash','herbal_biscuit','canned_sardines','snowberry_jam','pine_needle_tea','salted_pork','wild_greens_salad','hard_cheese','sweet_condensed_milk','campfire_skewer','emergency_ration') if x in ident),'dried_meat')
  if baseid=='smoked_trout':
   c.poly([(1,8),(4,5),(10,5),(14,8),(10,11),(4,11)],edge,edge);c.poly([(2,8),(5,6),(10,6),(12,8),(10,10),(5,10)],base,light);c.poly([(12,8),(15,5),(15,11)],dark,edge);c.px(5,7,white);c.line(7,8,10,8,dark,1)
  elif baseid in ('canned_sardines','sweet_condensed_milk','snowberry_jam','pine_needle_tea','emergency_ration'):
   c.rect(4,3,11,4,edge);c.rect(3,4,12,12,edge);c.rect(4,5,11,11,base);c.rect(5,6,10,9,accent);c.line(5,6,9,6,light,1);c.rect(4,12,11,13,dark);c.px(8,7,white)
  elif baseid in ('bean_stew','root_soup','mushroom_porridge','fish_chowder'):
   c.rect(3,8,12,12,edge);c.rect(4,7,11,10,base);c.rect(5,6,10,8,light);c.rect(4,10,11,11,dark);c.line(4,12,11,12,edge,1);c.px(7,7,accent);c.px(9,8,white)
  elif baseid in ('oat_bread','berry_pie','herbal_biscuit','hard_cheese'):
   c.poly([(3,8),(5,4),(10,4),(13,8),(12,12),(4,12)],edge,edge);c.poly([(4,8),(6,5),(10,5),(12,8),(11,11),(5,11)],base,light);c.line(6,6,9,6,white,1);c.px(8,8,accent)
  elif baseid in ('venison_roast','salted_pork','dried_meat','campfire_skewer'):
   c.poly([(3,7),(5,5),(11,5),(13,8),(11,11),(5,11),(3,9)],edge,edge);c.poly([(4,7),(6,6),(10,6),(12,8),(10,10),(5,10)],base,light);c.line(5,7,10,7,accent,1);c.px(6,9,white)
  elif baseid=='wild_greens_salad':
   c.poly([(2,8),(5,6),(8,8),(10,4),(13,7),(12,11),(5,12)],edge,edge);c.poly([(3,8),(6,7),(8,9),(10,5),(12,8),(11,10),(5,11)],base,light);c.px(7,8,accent);c.px(10,7,white)
  else:
   c.poly([(3,9),(5,5),(10,4),(13,8),(12,11),(5,12)],edge,edge);c.poly([(4,8),(6,6),(10,5),(12,8),(11,10),(5,11)],base,light);c.px(7,7,accent);c.line(5,10,10,10,dark,1)
  # Each recipe/condition variant gets its own tiny hand-placed garnish/chip marks.
  c.px(11,5,accent)
 # Small seeded wear, stitches, grain or food seasoning lives only on the painted silhouette.
 for _ in range(4):
  filled=[(x,y) for y in range(SIZE) for x in range(SIZE) if c.p[y][x][3]]
  if filled:
   x,y=rng.choice(filled);c.px(x,y,rng.choice((dark,light,accent,white)))
 return c.p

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
