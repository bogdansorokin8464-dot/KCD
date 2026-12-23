import gzip, struct, os, json
base=os.path.abspath(os.path.join(os.path.dirname(__file__), '../src/main/resources/data/zimovka'))

def utf(s):
 b=s.encode('utf8'); return struct.pack('>H',len(b))+b
def tag(t,n,p): return bytes([t])+utf(n)+p
def compound(v):
 out=b''
 for t,n,p in v: out+=tag(t,n,p)
 return out+b'\0'
def string(s): return utf(s)
def integer(i): return struct.pack('>i',i)
def listtag(typ, values): return bytes([typ])+struct.pack('>i',len(values))+b''.join(values)
def named_compound(v): return compound(v)
def write_nbt(path,size,blocks):
 palette=[]; indexes={}; records=[]
 for pos,state in blocks:
  key=(state[0],tuple(sorted(state[1].items())))
  if key not in indexes:
   indexes[key]=len(palette); palette.append(state)
  records.append((pos,indexes[key]))
 pal=[]
 for state in palette:
  name,props=state
  vals=[(8,'Name',string(name))]
  if props: vals.append((10,'Properties',compound([(8,k,string(v)) for k,v in props.items()])))
  pal.append(named_compound(vals))
 btags=[]
 for (x,y,z),ix in records:
  btags.append(named_compound([(9,'pos',listtag(3,[integer(x),integer(y),integer(z)])),(3,'state',integer(ix))]))
 root=compound([(3,'DataVersion',integer(3465)),(9,'size',listtag(3,[integer(v) for v in size])),(9,'palette',listtag(10,pal)),(9,'blocks',listtag(10,btags)),(9,'entities',listtag(10,[]))])
 os.makedirs(os.path.dirname(path),exist_ok=True)
 with open(path,'wb') as f: f.write(gzip.compress(b'\x0a'+utf('')+root,mtime=0))

class Build:
 def __init__(self,x,z): self.x=x;self.z=z;self.b=[]
 def add(self,x,y,z,b,props=None): self.b.append(((x,y,z),(b,props or {})))
 def fill(self,x1,y1,z1,x2,y2,z2,b):
  for x in range(x1,x2+1):
   for y in range(y1,y2+1):
    for z in range(z1,z2+1): self.add(x,y,z,b)
 def line(self,a,b,c,d,y,block):
  for x in range(a,b+1):
   for z in range(c,d+1): self.add(x,y,z,block)

def build(name,kind,variant):
 farm=kind=='farm'; w=13 if farm else 11; d=11 if farm else 9; b=Build(w,d)
 spruce='minecraft:spruce_planks'; log='minecraft:stripped_spruce_log'; cob='minecraft:cobblestone'; stone='minecraft:cobblestone'; woodstair='minecraft:spruce_stairs'; slab='minecraft:spruce_slab'; glass='minecraft:glass_pane'; fence='minecraft:spruce_fence'; air='minecraft:air'
 # raised plank foundation and porch (the characteristic weather-beaten, elevated veranda)
 b.fill(1,0,1,w-2,0,d-2,'minecraft:stone_bricks' if variant==2 else cob)
 b.fill(0,0,d-3,w-1,0,d-1,spruce)
 for x in range(0,w):
  for z in range(0,d):
   if (x+z)%5==0 and (x==0 or x==w-1 or z==0 or z==d-1): b.add(x,0,z,'minecraft:air')
 # house body on raised floor
 for y in range(1,5):
  for x in range(1,w-1):
   for z in range(1,d-2):
    wall=x in (1,w-2) or z in (1,d-3)
    if not wall: continue
    # window openings alternating by variant
    win=(y in (2,3) and ((z==1 and x in ((4,5) if variant!=1 else (3,4,7))) or (x in (1,w-2) and z in (4,5))))
    if win: b.add(x,y,z,glass if y==2 else 'minecraft:air')
    elif y==4: b.add(x,y,z,log if (x in (1,w-2) and z in (1,d-3)) else spruce)
    elif (x in (1,w-2) and z in (1,d-3)): b.add(x,y,z,log)
    else: b.add(x,y,z,spruce if (variant==0 or y%2==0) else 'minecraft:spruce_log')
 # door at front facing outward
 doorx=w//2
 for y in (1,2): b.add(doorx,y,d-3,'minecraft:spruce_door',{'half':'lower','facing':'south','hinge':'left','open':'false','powered':'false'}) if y==1 else b.add(doorx,y,d-3,'minecraft:spruce_door',{'half':'upper','facing':'south','hinge':'left','open':'false','powered':'false'})
 # porch rail, posts, pitched roof with deep overhang
 for x in range(w):
  b.add(x,5,0,log if x%3==0 else spruce); b.add(x,5,d-1,fence)
 for z in range(0,d):
  b.add(0,5,z,log if z%3==0 else spruce); b.add(w-1,5,z,log if z%3==0 else spruce)
 for x in range(w):
  b.add(x,6,0,log); b.add(x,6,d-1,log)
 for z in range(d):
  b.add(0,6,z,log); b.add(w-1,6,z,log)
 # layered gable roof, broad eaves
 for row in range(0,5):
  for x in range(w):
   z0=1+row; z1=d-2-row
   y=7+row//2
   if z0<=z1:
    b.add(x,y,z0,woodstair,{'facing':'south','half':'bottom','shape':'straight','waterlogged':'false'})
    b.add(x,y,z1,woodstair,{'facing':'north','half':'bottom','shape':'straight','waterlogged':'false'})
    for z in range(z0+1,z1): b.add(x,y,z,slab,{'type':'bottom','waterlogged':'false'})
 # interior dividing wall and ruined spots
 b.fill(2,1,4,w-3,1,d-4,'minecraft:spruce_planks')
 if variant==1:
  for x,y,z in [(2,3,2),(w-3,2,1),(1,2,2),(w-2,3,d-4),(w//2,4,1)]: b.add(x,y,z,air)
 # wrecked boarded window / scattered debris
 if variant==2:
  for x in (2,3,w-4): b.add(x,2,1,'minecraft:oak_planks')
 # furniture as required dependency, spruce color makes plausible northern interior
 b.add(3,1,2,'refurbished_furniture:spruce_chair'); b.add(4,1,2,'refurbished_furniture:spruce_table')
 b.add(w-4,1,2,'refurbished_furniture:spruce_desk'); b.add(w-3,1,2,'refurbished_furniture:spruce_storage_cabinet')
 b.add(doorx,1,d-4,'minecraft:crafting_table')
 b.add(2,1,d-4,'minecraft:barrel')
 # lights and clutter
 b.add(doorx,6,d//2,'minecraft:lantern',{'hanging':'true','waterlogged':'false'})
 if farm:
  # outer fenced yard, crop beds, well and rough animal pen
  for x in range(w+4):
   b.add(x,0,d+1,fence); b.add(x,0,d+7,fence)
  for z in range(d+1,d+8): b.add(0,0,z,fence); b.add(w+3,0,z,fence)
  for x in range(2,w+2):
   for z in range(d+2,d+7):
    if (x%3)!=0: b.add(x,0,z,'minecraft:farmland'); b.add(x,1,z,'minecraft:wheat',{'age':'7' if (x+z)%2 else '3'})
  b.add(w+1,0,d+4,'minecraft:composter'); b.add(w+2,0,d+4,'minecraft:hay_block')
  b.add(w+1,0,d+2,'minecraft:water'); b.add(w+1,1,d+2,'minecraft:oak_fence')
  b.add(2,0,d+1,'minecraft:oak_fence_gate',{'facing':'south','in_wall':'false','open':'false','powered':'false'})
  b.add(w+3,0,d+4,'minecraft:hay_block')
 return (w+4 if farm else w, 10, d+8 if farm else d), b.b

# six authored original builds, three farmsteads and three weather-beaten cabins/houses
for category,kind in [('farm','farm'),('house','house')]:
 for variant in range(3):
  name=f'{category}_{variant+1}'
  size,blocks=build(name,kind,variant)
  write_nbt(f'{base}/structures/{category}/{name}.nbt',size,blocks)

# worldgen JSON helpers
def writej(path,obj):
 os.makedirs(os.path.dirname(path),exist_ok=True)
 with open(path,'w') as f: json.dump(obj,f,indent=2); f.write('\n')
for group in ('farm','house'):
 entries=[]
 for i in range(1,4): entries.append({'weight':1,'element':{'element_type':'minecraft:single_pool_element','location':f'zimovka:{group}/{group}_{i}','processors':'minecraft:empty','projection':'rigid'}})
 writej(f'{base}/worldgen/template_pool/{group}/main.json',{'name':f'zimovka:{group}/main','fallback':'minecraft:empty','elements':entries})
 biomes='#zimovka:has_structure/farm' if group=='farm' else '#zimovka:has_structure/house'
 writej(f'{base}/worldgen/structure/{group}.json',{'type':'minecraft:jigsaw','biomes':biomes,'step':'surface_structures','start_pool':f'zimovka:{group}/main','size':0,'start_height':{'absolute':0},'project_start_to_heightmap':'WORLD_SURFACE_WG','max_distance_from_center':80,'use_expansion_hack':False,'terrain_adaptation':'beard_thin','spawn_overrides':{}})
 salt=148302 if group=='farm' else 729104
 writej(f'{base}/worldgen/structure_set/{group}.json',{'structures':[{'structure':f'zimovka:{group}','weight':1}],'placement':{'type':'minecraft:random_spread','spacing':34 if group=='farm' else 28,'separation':11 if group=='farm' else 9,'salt':salt}})
# biome inclusion tags
tags={
 'farm':['minecraft:plains','minecraft:sunflower_plains','minecraft:meadow','minecraft:taiga','minecraft:snowy_taiga','minecraft:old_growth_pine_taiga'],
 'house':['minecraft:taiga','minecraft:snowy_taiga','minecraft:old_growth_pine_taiga','minecraft:grove','minecraft:snowy_plains','minecraft:snowy_slopes']}
for group,biomes in tags.items(): writej(f'{base}/tags/worldgen/biome/has_structure/{group}.json',{'replace':False,'values':biomes})
