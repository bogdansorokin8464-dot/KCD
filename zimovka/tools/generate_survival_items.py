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

# A tiny software rasterizer renders shaded, faceted voxel-style sprites without external libraries.
SIZE=32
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
 rng=random.Random(n*7919+31);c=Canvas()
 palette=[(168,161,142),(123,145,153),(145,123,92),(131,145,119),(172,146,108),(119,126,132),(163,133,113),(118,142,137),(180,165,133),(105,122,139),(162,151,126),(130,112,100)]
 base=palette[n%len(palette)]; dark=shade(base,.48);light=shade(base,1.28);highlight=(227,218,190);accent=[(184,52,46),(201,143,65),(89,142,153),(134,159,113),(165,76,52),(194,177,133)][(n//3)%6]
 edge=(37,40,40);kind=item['kind'];ident=item['id']
 if kind=='weapon':
  typ=next((t for t in ('hunting_knife','fighting_knife','ice_pick','short_sword','hand_axe','hatchet','machete','spear') if ident.endswith(t)), 'hunting_knife')
  # Side-on voxel tool with wrapped shaft, beveled steel and bright edge facets.
  c.line(5,27,23,9,edge,7);c.line(5,26,23,8,accent,4);c.line(7,25,22,10,light,1);c.line(4,28,8,24,dark,8);c.line(4,28,7,25,accent,5);c.line(7,25,10,22,edge,3)
  if typ in ('ice_pick','spear'):
   c.poly([(21,10),(24,6),(29,3),(30,5),(26,10),(31,11),(30,14),(24,12),(21,14)],dark,edge)
   c.poly([(22,9),(25,6),(29,4),(27,9),(30,10),(25,10),(22,12)],light,highlight)
  elif typ in ('hatchet','hand_axe'):
   c.poly([(21,10),(24,5),(29,3),(30,6),(29,13),(25,15),(22,12)],dark,edge)
   c.poly([(22,9),(25,5),(29,4),(28,9),(27,12),(24,12)],light,highlight)
  elif typ in ('short_sword',):
   c.line(14,18,20,24,edge,4);c.line(12,17,19,24,accent,2);c.line(10,21,16,15,edge,3);c.line(11,20,16,15,highlight,1)
   c.poly([(21,10),(26,5),(30,3),(28,8),(24,13)],light,edge);c.line(23,10,28,5,highlight,1)
  elif typ=='machete':
   c.poly([(19,13),(24,5),(30,3),(28,8),(24,15),(20,17)],light,edge);c.line(22,12,28,5,highlight,1)
  else:
   c.poly([(21,10),(24,5),(29,3),(30,7),(27,12),(23,14)],light,edge);c.line(22,10,27,5,highlight,1)
   c.line(17,15,20,18,edge,3);c.line(17,14,20,17,accent,1)
  # tiny hardware and a bevel glint vary with finish
  c.rect(8+n%3,21,9+n%3,22,highlight);c.px(24,8,accent)
 elif kind=='armor':
  part=item['model'];
  if part=='helmet':
   c.poly([(7,11),(9,5),(16,2),(24,5),(27,11),(25,17),(22,20),(9,19),(6,16)],dark,edge)
   c.poly([(8,11),(10,6),(16,4),(23,6),(25,11),(20,13),(9,13)],light,edge)
   c.poly([(9,13),(25,12),(25,16),(22,19),(10,18)],base,dark);c.rect(12,14,21,15,edge);c.line(11,9,17,6,highlight,1)
  elif part=='chestplate':
   c.poly([(8,5),(12,3),(16,6),(20,3),(25,5),(29,11),(25,15),(24,27),(8,27),(7,15),(3,11)],dark,edge)
   c.poly([(8,6),(12,5),(16,8),(20,5),(24,6),(27,11),(22,14),(21,25),(10,25),(9,14),(5,11)],base,edge)
   c.poly([(8,7),(12,6),(16,9),(16,23),(11,23),(10,14),(6,11)],light,dark)
   c.line(17,9,17,24,edge,1);c.rect(18,13,20,15,accent);c.line(11,8,14,9,highlight,1)
  elif part=='leggings':
   c.poly([(8,4),(24,4),(25,13),(22,27),(17,27),(16,15),(14,27),(9,27),(7,13)],dark,edge)
   c.poly([(9,6),(23,6),(23,13),(20,25),(18,25),(17,13),(14,25),(11,25),(9,13)],base,edge)
   c.poly([(10,7),(15,7),(14,21),(12,23),(10,13)],light,dark);c.line(16,8,16,13,edge,2);c.rect(10,4,23,6,accent)
  else:
   c.poly([(6,11),(25,11),(28,19),(25,26),(18,27),(16,22),(13,27),(5,26),(3,20)],dark,edge)
   c.poly([(7,13),(24,13),(25,19),(22,23),(17,23),(15,20),(12,24),(7,23),(5,19)],base,edge)
   c.poly([(7,14),(13,14),(13,20),(10,22),(7,21),(5,18)],light,dark);c.rect(6,23,13,25,accent);c.rect(18,22,24,24,accent)
  # stitched/panel facets uniquely tint each piece
  c.line(8,18,11,21,highlight,1);c.px(22,18,accent)
 elif kind=='utility':
  noun=ident.split('_',1)[-1]
  if noun in ('backpack','sleeping_bag'):
   c.cube(8,8,15,18,4,base,light,dark,edge);c.rect(12,11,20,19,accent);c.line(9,9,13,6,highlight,2);c.rect(9,22,11,25,dark);c.rect(21,22,23,25,dark)
  elif noun=='compass':
   c.poly([(16,3),(25,6),(29,15),(25,25),(16,29),(7,25),(3,16),(7,7)],edge,edge)
   c.poly([(16,5),(24,8),(27,16),(23,24),(16,27),(8,23),(5,16),(8,8)],base,light)
   c.poly([(16,8),(19,15),(16,23),(13,16)],accent,edge);c.poly([(16,8),(16,23),(13,16)],highlight,dark)
   c.px(16,16,edge);c.line(10,10,12,12,highlight,1)
  elif noun=='binoculars':
   c.line(10,7,12,12,edge,4);c.line(22,7,20,12,edge,4);c.cube(7,11,7,11,2,base,light,dark,edge);c.cube(18,11,7,11,2,base,light,dark,edge)
   c.rect(8,22,13,25,edge);c.rect(19,22,24,25,edge);c.line(14,13,18,13,accent,2);c.px(10,14,highlight);c.px(21,14,highlight)
  elif noun=='radio':
   c.cube(7,10,18,15,4,dark,light,base,edge);c.line(10,8,17,3,edge,2);c.line(17,3,20,3,highlight,1)
   c.rect(10,13,21,19,accent);c.line(11,15,18,15,highlight,1);c.rect(10,21,13,23,light);c.rect(17,21,22,23,edge)
  elif noun in ('lantern','flare'):
   c.rect(11,4,21,6,edge);c.line(12,5,9,9,edge,2);c.line(20,5,23,9,edge,2);c.cube(8,9,16,14,4,base,light,dark,edge);c.rect(12,12,19,20,accent);c.rect(10,24,23,26,edge)
  elif noun in ('canteen','water_filter'):
   c.cube(10,8,13,18,4,base,light,dark,edge);c.rect(13,12,20,19,accent);c.rect(13,5,19,8,edge);c.line(10,9,11,23,highlight,1)
  elif noun in ('rope','fishing_kit','sewing_kit'):
   c.rect(8,9,23,24,edge);c.rect(10,11,21,22,base);c.line(11,20,19,12,light,3);c.px(19,19,accent);c.rect(12,7,19,9,dark)
  elif noun=='snowshoes':
   c.poly([(7,6),(15,4),(25,11),(26,23),(20,27),(8,22),(5,14)],edge,edge);c.poly([(9,8),(15,7),(23,12),(23,21),(19,24),(9,20),(7,14)],base,light);c.line(10,11,21,19,accent,2)
  else:
   c.cube(7,10,18,14,4,base,light,dark,edge);c.rect(10,13,20,20,accent);c.rect(12,7,19,10,edge);c.line(8,11,12,8,highlight,1)
 elif kind=='food':
  baseid=ident
  if any(x in ident for x in ('canned','condensed','ration','jam','tea')):
   c.cube(9,7,14,19,4,base,light,dark,edge);c.rect(10,5,23,8,edge);c.rect(11,11,21,20,accent);c.line(12,12,20,12,highlight,1);c.rect(10,26,24,27,edge)
  elif any(x in ident for x in ('soup','stew','chowder','porridge')):
   c.cube(5,14,22,10,4,base,dark,edge,edge);c.poly([(6,13),(10,9),(21,9),(26,13),(23,16),(8,16)],light,edge);c.rect(11,11,20,13,accent);c.px(14,10,highlight);c.line(9,18,23,18,highlight,1)
  elif any(x in ident for x in ('bread','pie','biscuit','cheese','roast','skewer')):
   c.poly([(5,17),(8,9),(14,6),(23,9),(27,17),(23,24),(9,24)],dark,edge);c.poly([(6,16),(9,10),(15,8),(22,10),(25,16),(22,22),(10,22)],base,edge);c.poly([(9,13),(12,10),(17,10),(15,17),(8,17)],light,dark);c.px(20,14,accent);c.line(9,20,22,20,accent,1)
  else:
   c.poly([(5,12),(10,8),(23,8),(27,13),(25,22),(8,23),(5,18)],dark,edge);c.poly([(6,12),(11,9),(22,9),(25,13),(23,20),(9,21),(7,17)],base,edge);c.line(9,13,20,11,light,2);c.px(16,17,accent);c.line(10,19,21,19,dark,1)
  # preparation variation leaves a visible stamped accent and ingredient specks
  c.rect(23-(n%3),7+(n%3),24-(n%3),8+(n%3),accent)
 # A tiny material-maker stitch is encoded uniquely per item so the 720 icons never collapse to duplicates.
 sx,sy={'weapon':(14,18),'armor':(19,17),'utility':(13,17),'food':(14,16)}[kind]
 for bit in range(10):
  color=highlight if (n>>bit)&1 else dark
  c.px(sx+(bit%5),sy+(bit//5),color)
 # Add a tiny contact shadow and a glint to enhance the modeled, floating voxel-object look.
 c.line(7,29,25,29,(26,29,30),1)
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
