import json, os, random
from PIL import Image
R=os.path.join(os.path.dirname(os.path.abspath(__file__)),'src/main/resources')
def w(path, obj):
    p=f'{R}/{path}'; os.makedirs(os.path.dirname(p),exist_ok=True)
    json.dump(obj,open(p,'w',encoding='utf-8'),indent=2,ensure_ascii=False)
def tex(name, base, rand=None, mitte=None):
    os.makedirs(f'{R}/assets/zuglichter/textures/block',exist_ok=True)
    random.seed(name)
    im=Image.new('RGBA',(16,16))
    for x in range(16):
        for y in range(16):
            d=((x-7.5)**2+(y-7.5)**2)**.5
            c=base
            if mitte: 
                t=max(0,1-d/5); c=tuple(int(a+(b-a)*t) for a,b in zip(base,mitte))
            if rand:
                n=random.randint(-rand,rand); c=tuple(max(0,min(255,v+n)) for v in c)
            im.putpixel((x,y),c+(255,))
    im.save(f'{R}/assets/zuglichter/textures/block/{name}.png')
tex('gehaeuse',(52,55,62),rand=7)
tex('weiss_aus',(120,124,128),mitte=(165,170,176))
tex('weiss_an',(255,226,150),mitte=(255,250,222))
tex('weiss_fern',(222,243,255),mitte=(255,255,255))
tex('rot_aus',(78,22,22),mitte=(112,34,34))
tex('rot_an',(214,16,10),mitte=(255,96,70))
tex('orange_aus',(110,66,14),mitte=(150,94,24))
tex('orange_an',(255,150,0),mitte=(255,214,80))
# Blinken als Texturanimation: hell und dunkel im Wechsel, ohne den Zug neu aufzubauen
_p=R+'/assets/zuglichter/textures/block/'
_a=Image.new('RGBA',(16,32))
_a.paste(Image.open(_p+'orange_an.png'),(0,0)); _a.paste(Image.open(_p+'orange_aus.png'),(0,16))
_a.save(_p+'orange_an.png')
w('assets/zuglichter/textures/block/orange_an.png.mcmeta',{'animation':{'frametime':8}})
SEITEN=['up','down','north','south','east','west']
def box(a,b,t,leuchtet=False):
    faces={}
    for s in SEITEN:
        f={'texture':'#'+t}
        if leuchtet: f['neoforge_data']={'block_light':15,'sky_light':15}
        faces[s]=f
    e={'from':a,'to':b,'faces':faces}
    if leuchtet: e['shade']=False
    return e
def modell(name,linse,leuchtet,fern=False):
    el=[box([4,0,4],[12,2,12],'g')]
    if fern:
        el.append(box([4.5,2,4.5],[11.5,3.2,11.5],'l',True))
        # Strahlenkranz, damit der Lichtgruss auch am Tag auffaellt
        el.append(box([1,2.1,7.6],[15,2.3,8.4],'l',True))
        el.append(box([7.6,2.15,1],[8.4,2.35,15],'l',True))
    else:
        el.append(box([5,2,5],[11,3,11],'l',leuchtet))
    w(f'assets/zuglichter/models/block/{name}.json',{'parent':'minecraft:block/block',
      'textures':{'g':'zuglichter:block/gehaeuse','l':'zuglichter:block/'+linse,'particle':'zuglichter:block/gehaeuse'},
      'elements':el,
      'display':{'gui':{'rotation':[60,45,0],'translation':[0,2,0],'scale':[1,1,1]}}})
modell('frontscheinwerfer_aus','weiss_aus',False)
modell('frontscheinwerfer_an','weiss_an',True)
modell('frontscheinwerfer_fern','weiss_fern',True,True)
modell('schlusslicht_aus','rot_aus',False)
modell('schlusslicht_an','rot_an',True)
modell('blinker_aus','orange_aus',False)
modell('blinker_an','orange_an',True)
for _n,_l,_x in [('bremslicht_aus','rot_aus',False),('bremslicht_an','rot_an',True)]:
    w(f'assets/zuglichter/models/block/{_n}.json',{'parent':'minecraft:block/block',
      'textures':{'g':'zuglichter:block/gehaeuse','l':'zuglichter:block/'+_l,'particle':'zuglichter:block/gehaeuse'},
      'elements':[box([2,0,5],[14,2,11],'g'),box([3,2,6],[13,3,10],'l',_x)]})
for _n in ['blinker','bremslicht','innenlicht']:
    w(f'assets/zuglichter/blockstates/{_n}.json',{'variants':{f'facing={f},modus={m}':
      {'model':f'zuglichter:block/{_n}_'+('aus' if m=='aus' else 'an'),**r} for f,r in {'up':{},'down':{'x':180},'north':{'x':90},'south':{'x':90,'y':180},'east':{'x':90,'y':90},'west':{'x':90,'y':270}}.items() for m in ['aus','an','fern']}})
    w(f'assets/zuglichter/models/item/{_n}.json',{'parent':f'zuglichter:block/{_n}_aus'})
    w(f'data/zuglichter/loot_table/blocks/{_n}.json',{'type':'minecraft:block','pools':[{'rolls':1,
      'entries':[{'type':'minecraft:item','name':'zuglichter:'+_n}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
for _n,_l,_x in [('innenlicht_aus','weiss_aus',False),('innenlicht_an','weiss_an',True)]:
    w(f'assets/zuglichter/models/block/{_n}.json',{'parent':'minecraft:block/block',
      'textures':{'g':'zuglichter:block/gehaeuse','l':'zuglichter:block/'+_l,'particle':'zuglichter:block/gehaeuse'},
      'elements':[box([1,0,5],[15,1,11],'g'),box([2,1,6],[14,2,10],'l',_x)]})
ROTATION={'up':{},'down':{'x':180},'north':{'x':90},'south':{'x':90,'y':180},'east':{'x':90,'y':90},'west':{'x':90,'y':270}}
def states(name,wechsel=False):
    v={}
    for f,r in ROTATION.items():
        for m in ['aus','an','fern']:
            for rot in ([False,True] if wechsel else [None]):
                if name=='schlusslicht' or rot: mod='schlusslicht_'+('aus' if m=='aus' else 'an')
                else: mod='frontscheinwerfer_'+m
                key=f'facing={f},modus={m}'+('' if rot is None else f',rot={str(rot).lower()}')
                v[key]={'model':'zuglichter:block/'+mod,**r}
    w(f'assets/zuglichter/blockstates/{name}.json',{'variants':v})
states('frontscheinwerfer'); states('schlusslicht'); states('wechsellicht',True)
w('assets/zuglichter/blockstates/lichtschein.json',{'variants':{'':{'model':'minecraft:block/air'}}})
for n,m in [('frontscheinwerfer','frontscheinwerfer_an'),('schlusslicht','schlusslicht_an'),('wechsellicht','frontscheinwerfer_aus')]:
    w(f'assets/zuglichter/models/item/{n}.json',{'parent':'zuglichter:block/'+m})
    w(f'data/zuglichter/loot_table/blocks/{n}.json',{'type':'minecraft:block','pools':[{'rolls':1,
      'entries':[{'type':'minecraft:item','name':'zuglichter:'+n}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})

# ---- Lichtsaetze ICE 4 (BR 412) und BR 146
def _satz(praefix,gehaeuse,linsen):
    for zustand,farbe,an in [('aus_w','weiss_aus',False),('an_w','weiss_an',True),('fern_w','weiss_fern',True),('aus_r','rot_aus',False),('an_r','rot_an',True)]:
        el=[box(a,b,'g') for a,b in gehaeuse]+[box(a,b,'l',an) for a,b in linsen]
        w(f'assets/zuglichter/models/block/{praefix}_{zustand}.json',{'parent':'minecraft:block/block',
          'textures':{'g':'zuglichter:block/gehaeuse','l':'zuglichter:block/'+farbe,'particle':'zuglichter:block/gehaeuse'},
          'elements':el,'display':{'gui':{'rotation':[60,45,0],'translation':[0,2,0],'scale':[1,1,1]}}})
def _zustaende(name,praefix,art):
    v={}
    for f,r in ROTATION.items():
        for m in ['aus','an','fern']:
            for rot in ([False,True] if art=='wechsel' else [None]):
                rot_rot = (art=='schluss') or rot
                suf=('aus' if m=='aus' else 'an' if (rot_rot or m=='an') else 'fern')+('_r' if rot_rot else '_w')
                key=f'facing={f},modus={m}'+('' if rot is None else f',rot={str(rot).lower()}')
                v[key]={'model':f'zuglichter:block/{praefix}_{suf}',**r}
    w(f'assets/zuglichter/blockstates/{name}.json',{'variants':v})
    w(f'assets/zuglichter/models/item/{name}.json',{'parent':f'zuglichter:block/{praefix}_{"an_r" if art=="schluss" else "aus_w"}'})
    w(f'data/zuglichter/loot_table/blocks/{name}.json',{'type':'minecraft:block','pools':[{'rolls':1,
      'entries':[{'type':'minecraft:item','name':'zuglichter:'+name}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
# ICE 4: flache Leuchtleisten
_satz('ice4',[([0.5,0,4.5],[15.5,2,11.5])],[([1.5,2,5.2],[14.5,2.9,7]),([1.5,2,9],[14.5,2.9,10.8])])
# BR 146: breites Gehaeuse mit drei Leuchten im Dreieck
_satz('br146',[([1,0,2.5],[15,2,13.5])],[([2,2,3.5],[6,3,7]),([10,2,3.5],[14,3,7]),([6,2,8],[10,3,12])])
for _k in ['ice4','br146']:
    _zustaende(_k+'_front',_k,'front'); _zustaende(_k+'_schluss',_k,'schluss'); _zustaende(_k+'_wechsel',_k,'wechsel')
    w(f'data/zuglichter/recipe/{_k}_front.json',{'type':'minecraft:crafting_shapeless','category':'redstone',
      'ingredients':[{'item':'zuglichter:frontscheinwerfer'},{'item':'minecraft:iron_ingot'}],'result':{'id':f'zuglichter:{_k}_front','count':1}})
    w(f'data/zuglichter/recipe/{_k}_schluss.json',{'type':'minecraft:crafting_shapeless','category':'redstone',
      'ingredients':[{'item':'zuglichter:schlusslicht'},{'item':'minecraft:iron_ingot'}],'result':{'id':f'zuglichter:{_k}_schluss','count':1}})
    w(f'data/zuglichter/recipe/{_k}_wechsel.json',{'type':'minecraft:crafting_shapeless','category':'redstone',
      'ingredients':[{'item':f'zuglichter:{_k}_front'},{'item':f'zuglichter:{_k}_schluss'}],'result':{'id':f'zuglichter:{_k}_wechsel','count':1}})
# ICE 4 Innenlicht: lange Leuchtleiste
for _z,_f,_an in [('aus','weiss_aus',False),('an','weiss_an',True)]:
    w(f'assets/zuglichter/models/block/ice4_innen_{_z}.json',{'parent':'minecraft:block/block',
      'textures':{'g':'zuglichter:block/gehaeuse','l':'zuglichter:block/'+_f,'particle':'zuglichter:block/gehaeuse'},
      'elements':[box([0,0,6],[16,1,10],'g'),box([0.5,1,6.6],[15.5,1.8,9.4],'l',_an)]})
w('assets/zuglichter/blockstates/ice4_innen.json',{'variants':{f'facing={f},modus={m}':
  {'model':'zuglichter:block/ice4_innen_'+('aus' if m=='aus' else 'an'),**r} for f,r in ROTATION.items() for m in ['aus','an','fern']}})
w('assets/zuglichter/models/item/ice4_innen.json',{'parent':'zuglichter:block/ice4_innen_aus'})
w('data/zuglichter/loot_table/blocks/ice4_innen.json',{'type':'minecraft:block','pools':[{'rolls':1,
  'entries':[{'type':'minecraft:item','name':'zuglichter:ice4_innen'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
w('data/zuglichter/recipe/ice4_innen.json',{'type':'minecraft:crafting_shapeless','category':'redstone',
  'ingredients':[{'item':'zuglichter:innenlicht'},{'item':'minecraft:iron_ingot'}],'result':{'id':'zuglichter:ice4_innen','count':1}})

# ---- Tueren (2 Bloecke hoch, durchsichtiges Fenster)
import glob as _glob
for _f in _glob.glob(R+'/assets/zuglichter/models/block/*_tuer_*.json')+_glob.glob(R+'/assets/zuglichter/textures/block/*_tuer*.png'):
    os.remove(_f)
def _tuerbild(name,body,rim,streifen):
    random.seed(name)
    im=Image.new('RGBA',(16,32))
    for x in range(16):
        for y in range(32):
            n=random.randint(-4,4)
            c=tuple(max(0,min(255,v+n)) for v in body)
            if x in (0,15) or y in (0,31): c=(34,28,24)
            elif x in (1,14) or y in (1,30): c=(142,120,94)
            a=255
            if 3<=x<=12 and 4<=y<=21:
                if x in (3,12) or y in (4,21): c=(142,120,94)
                elif x in (4,11) or y in (5,20): c=rim
                else: a=0
            elif streifen and y==25 and 2<=x<=13: c=streifen
            elif y>=27 and y<=29 and 2<=x<=13: c=tuple(max(0,v-28) for v in body)
            elif x in (13,) and y in (23,24): c=(70,210,100)
            im.putpixel((x,y),c+(a,))
    os.makedirs(f'{R}/assets/zuglichter/textures/block',exist_ok=True)
    im.crop((0,0,16,16)).save(f'{R}/assets/zuglichter/textures/block/{name}_oben.png')
    im.crop((0,16,16,32)).save(f'{R}/assets/zuglichter/textures/block/{name}_unten.png')
def _stufen(art):
    """Je Stufe: Liste (x0, x1, z0, z1, uv_x0, uv_x1, drehung, gedreht_offen)."""
    if art=='SCHIEBEN_EINSEITIG':
        return [[(0,16,7,9,0,16)],[(0,16,4,6,0,16)],[(0,16,-2,0,0,16)],[(-8,8,-2,0,0,16)],[(-16,0,-2,0,0,16)]]
    if art=='SCHIEBEN_BEIDSEITIG':
        return [[(0,8,7,9,0,8),(8,16,7,9,8,16)],[(0,8,4,6,0,8),(8,16,4,6,8,16)],[(0,8,-2,0,0,8),(8,16,-2,0,8,16)],
                [(-4,4,-2,0,0,8),(12,20,-2,0,8,16)],[(-8,0,-2,0,0,8),(16,24,-2,0,8,16)]]
    return None
def _element(x0,x1,z0,z1,u0,u1,swing=None):
    faces={}
    for s in SEITEN:
        faces[s]={'texture':'#e','uv':[0,0,2,2]}
    faces['north']={'texture':'#t','uv':[u0,0,u1,16]}
    faces['south']={'texture':'#t','uv':[16-u1,0,16-u0,16]}
    e={'from':[x0,0,z0],'to':[x1,16,z1],'faces':faces}
    if swing is not None:
        e['rotation']={'angle':swing,'axis':'y','origin':[0,8,8]}
    return e
def _schwenk(stufe):
    if stufe==0: return [_element(0,16,7,9,0,16)]
    if stufe in (1,2): return [_element(0,16,7,9,0,16,swing=22.5*stufe)]
    faces={s:{'texture':'#e','uv':[0,0,2,2]} for s in SEITEN}
    faces['east']={'texture':'#t','uv':[16,0,0,16]}; faces['west']={'texture':'#t','uv':[0,0,16,16]}
    return [{'from':[0,0,-16],'to':[2,16,0],'faces':faces}]
def _tuer(k,art,body,rim,streifen):
    _tuerbild(f'{k}_tuer',body,rim,streifen)
    for h in ('oben','unten'):
        for st in range(5):
            if art=='SCHWENKEN': el=_schwenk(st)
            else: el=[_element(*e) for e in _stufen(art)[st]]
            w(f'assets/zuglichter/models/block/{k}_tuer_{h}_{st}.json',{'parent':'minecraft:block/block',
              'render_type':'minecraft:cutout',
              'textures':{'t':f'zuglichter:block/{k}_tuer_{h}','e':'zuglichter:block/gehaeuse','particle':'zuglichter:block/gehaeuse'},
              'elements':el})
    v={}
    for n,y in [('north',0),('east',90),('south',180),('west',270)]:
        for o in (False,True):
            for st in range(5):
                for h,hn in (('lower','unten'),('upper','oben')):
                    v[f'facing={n},half={h},open={str(o).lower()},stufe={st}']={'model':f'zuglichter:block/{k}_tuer_{hn}_{st}','y':y}
    w(f'assets/zuglichter/blockstates/{k}_tuer.json',{'variants':v})
    w(f'assets/zuglichter/models/item/{k}_tuer.json',{'parent':f'zuglichter:block/{k}_tuer_unten_0'})
    w(f'data/zuglichter/loot_table/blocks/{k}_tuer.json',{'type':'minecraft:block','pools':[{'rolls':1,
      'entries':[{'type':'minecraft:item','name':f'zuglichter:{k}_tuer'}],
      'conditions':[{'condition':'minecraft:block_state_property','block':f'zuglichter:{k}_tuer','properties':{'half':'lower'}},
                    {'condition':'minecraft:survives_explosion'}]}]})
_tuer('ice4','SCHIEBEN_EINSEITIG',(214, 217, 222),(185, 28, 40),(200, 30, 40))
w('data/zuglichter/recipe/ice4_tuer.json',{'type':'minecraft:crafting_shapeless','category':'redstone','ingredients':[{'item':'minecraft:iron_door'},{'item':'minecraft:white_dye'}],'result':{'id':'zuglichter:ice4_tuer','count':1}})
_tuer('tram','SCHIEBEN_BEIDSEITIG',(196, 160, 36),(55, 58, 66),(60, 60, 66))
w('data/zuglichter/recipe/tram_tuer.json',{'type':'minecraft:crafting_shapeless','category':'redstone','ingredients':[{'item':'minecraft:iron_door'},{'item':'minecraft:yellow_dye'}],'result':{'id':'zuglichter:tram_tuer','count':1}})
_tuer('sbahn','SCHIEBEN_BEIDSEITIG',(160, 36, 40),(210, 210, 214),(230, 230, 230))
w('data/zuglichter/recipe/sbahn_tuer.json',{'type':'minecraft:crafting_shapeless','category':'redstone','ingredients':[{'item':'minecraft:iron_door'},{'item':'minecraft:red_dye'}],'result':{'id':'zuglichter:sbahn_tuer','count':1}})
_tuer('regio','SCHIEBEN_EINSEITIG',(214, 218, 226),(40, 80, 170),(30, 70, 170))
w('data/zuglichter/recipe/regio_tuer.json',{'type':'minecraft:crafting_shapeless','category':'redstone','ingredients':[{'item':'minecraft:iron_door'},{'item':'minecraft:blue_dye'}],'result':{'id':'zuglichter:regio_tuer','count':1}})
_tuer('dosto','SCHWENKEN',(44, 104, 64),(200, 204, 200),(220, 220, 220))
w('data/zuglichter/recipe/dosto_tuer.json',{'type':'minecraft:crafting_shapeless','category':'redstone','ingredients':[{'item':'minecraft:iron_door'},{'item':'minecraft:green_dye'}],'result':{'id':'zuglichter:dosto_tuer','count':1}})
_tuer('dunkel','SCHIEBEN_EINSEITIG',(14, 16, 28),(66, 86, 150),None)
w('data/zuglichter/recipe/dunkel_tuer.json',{'type':'minecraft:crafting_shapeless','category':'redstone','ingredients':[{'item':'minecraft:iron_door'},{'item':'minecraft:black_dye'}],'result':{'id':'zuglichter:dunkel_tuer','count':1}})
w('data/minecraft/tags/block/mineable/pickaxe.json',{'values':['zuglichter:'+n for n in ['frontscheinwerfer','schlusslicht','wechsellicht','blinker','bremslicht','innenlicht','zielanzeige','ankunftstafel','abfahrtstafel','ice4_front','ice4_schluss','ice4_wechsel','ice4_innen','br146_front','br146_schluss','br146_wechsel','ice4_tuer','tram_tuer','sbahn_tuer','regio_tuer','dosto_tuer','dunkel_tuer']]})
def rezept(name,pattern,key,n):
    w(f'data/zuglichter/recipe/{name}.json',{'type':'minecraft:crafting_shaped','category':'redstone','pattern':pattern,
      'key':{k:{'item':v} for k,v in key.items()},'result':{'id':'zuglichter:'+name,'count':n}})
rezept('frontscheinwerfer',[' I ','ITG',' I '],{'I':'minecraft:iron_nugget','T':'minecraft:torch','G':'minecraft:glass_pane'},2)
rezept('schlusslicht',[' I ','ITG',' I '],{'I':'minecraft:iron_nugget','T':'minecraft:redstone_torch','G':'minecraft:glass_pane'},2)
w('data/zuglichter/recipe/wechsellicht.json',{'type':'minecraft:crafting_shapeless','category':'redstone',
  'ingredients':[{'item':'zuglichter:frontscheinwerfer'},{'item':'zuglichter:schlusslicht'}],'result':{'id':'zuglichter:wechsellicht','count':1}})
for _n,_z in [('blinker','minecraft:orange_dye'),('bremslicht','minecraft:redstone')]:
    w(f'data/zuglichter/recipe/{_n}.json',{'type':'minecraft:crafting_shapeless','category':'redstone',
      'ingredients':[{'item':'zuglichter:schlusslicht'},{'item':_z}],'result':{'id':'zuglichter:'+_n,'count':1}})
w('data/zuglichter/recipe/innenlicht.json',{'type':'minecraft:crafting_shapeless','category':'redstone',
  'ingredients':[{'item':'zuglichter:frontscheinwerfer'},{'item':'minecraft:glass_pane'}],'result':{'id':'zuglichter:innenlicht','count':1}})
# Zielanzeige und Werkzeug
_f={s:{'texture':'#g'} for s in SEITEN}
w('assets/zuglichter/models/block/zielanzeige.json',{'parent':'minecraft:block/block',
  'textures':{'g':'zuglichter:block/gehaeuse','particle':'zuglichter:block/gehaeuse'},
  'elements':[{'from':[0,4,13],'to':[16,12,16],'faces':_f}]})
w('assets/zuglichter/blockstates/zielanzeige.json',{'variants':{f'facing={n}':{'model':'zuglichter:block/zielanzeige','y':y}
  for n,y in [('north',0),('east',90),('south',180),('west',270)]}})
w('assets/zuglichter/models/item/zielanzeige.json',{'parent':'zuglichter:block/zielanzeige'})
_wz=Image.new('RGBA',(16,16),(0,0,0,0))
for i in range(9):
    for d in (0,1): _wz.putpixel((2+i+d,13-i),(150,158,170,255))
for x in range(7,16):
    for y in range(1,7):
        _wz.putpixel((x,y),(14,16,22,255))
for x in range(8,11):
    for y in range(2,6): _wz.putpixel((x,y),(25,60,210,255))
for x in range(12,15): _wz.putpixel((x,3),(255,168,56,255))
os.makedirs(R+'/assets/zuglichter/textures/item',exist_ok=True)
_wz.save(R+'/assets/zuglichter/textures/item/anzeigen_werkzeug.png')
w('assets/zuglichter/models/item/anzeigen_werkzeug.json',{'parent':'minecraft:item/generated','textures':{'layer0':'zuglichter:item/anzeigen_werkzeug'}})
w('data/zuglichter/loot_table/blocks/zielanzeige.json',{'type':'minecraft:block','pools':[{'rolls':1,
  'entries':[{'type':'minecraft:item','name':'zuglichter:zielanzeige'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
for _n,_z in [('zielanzeige',['iron_ingot','glass_pane','glowstone_dust']),('anzeigen_werkzeug',['iron_ingot','redstone','yellow_dye'])]:
    w(f'data/zuglichter/recipe/{_n}.json',{'type':'minecraft:crafting_shapeless','category':'redstone',
      'ingredients':[{'item':'minecraft:'+i} for i in _z],'result':{'id':'zuglichter:'+_n,'count':1}})
w('assets/zuglichter/models/block/ankunftstafel.json',{'parent':'minecraft:block/block',
  'textures':{'g':'zuglichter:block/gehaeuse','particle':'zuglichter:block/gehaeuse'},
  'elements':[{'from':[0,0,13],'to':[16,16,16],'faces':_f}]})
w('assets/zuglichter/blockstates/ankunftstafel.json',{'variants':{f'facing={n}':{'model':'zuglichter:block/ankunftstafel','y':y}
  for n,y in [('north',0),('east',90),('south',180),('west',270)]}})
w('assets/zuglichter/models/item/ankunftstafel.json',{'parent':'zuglichter:block/ankunftstafel'})
w('data/zuglichter/loot_table/blocks/ankunftstafel.json',{'type':'minecraft:block','pools':[{'rolls':1,
  'entries':[{'type':'minecraft:item','name':'zuglichter:ankunftstafel'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
w('data/zuglichter/recipe/ankunftstafel.json',{'type':'minecraft:crafting_shapeless','category':'redstone',
  'ingredients':[{'item':'minecraft:'+i} for i in ['iron_ingot','glass_pane','glowstone_dust','redstone']],'result':{'id':'zuglichter:ankunftstafel','count':1}})
for _n in ['ankunftstafel']:
    pass
w('assets/zuglichter/models/block/abfahrtstafel.json',{'parent':'zuglichter:block/ankunftstafel'})
w('assets/zuglichter/blockstates/abfahrtstafel.json',{'variants':{f'facing={n}':{'model':'zuglichter:block/abfahrtstafel','y':y}
  for n,y in [('north',0),('east',90),('south',180),('west',270)]}})
w('assets/zuglichter/models/item/abfahrtstafel.json',{'parent':'zuglichter:block/abfahrtstafel'})
w('data/zuglichter/loot_table/blocks/abfahrtstafel.json',{'type':'minecraft:block','pools':[{'rolls':1,
  'entries':[{'type':'minecraft:item','name':'zuglichter:abfahrtstafel'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
w('data/zuglichter/recipe/abfahrtstafel.json',{'type':'minecraft:crafting_shapeless','category':'redstone',
  'ingredients':[{'item':'zuglichter:ankunftstafel'},{'item':'minecraft:clock'}],'result':{'id':'zuglichter:abfahrtstafel','count':1}})
de={'itemGroup.zuglichter':'Zuglichter','block.zuglichter.frontscheinwerfer':'Frontscheinwerfer',
 'block.zuglichter.schlusslicht':'Schlusslicht','block.zuglichter.wechsellicht':'Wechsellicht (weiß/rot)',
 'block.zuglichter.lichtschein':'Lichtschein','key.categories.zuglichter':'Zuglichter',
 'key.zuglichter.schalten':'Zuglicht an/aus','key.zuglichter.gruss':'Lichtgruß',
 'meldung.zuglichter.an':'Zuglicht AN','meldung.zuglichter.aus':'Zuglicht AUS','meldung.zuglichter.gruss':'Lichtgruß!',
 'meldung.zuglichter.kein_zug':'Kein Zug mit Lampen gefunden. Setz dich rein, stell dich dran oder schau ihn an.',
 'meldung.zuglichter.keine_lampen':'Dieser Zug hat keine Lampen (mit Super Glue ankleben!).',
 'meldung.zuglichter.kein_scheinwerfer':'Für den Lichtgruß braucht der Zug einen Frontscheinwerfer oder ein Wechsellicht.'}
de.update({'block.zuglichter.blinker': 'Blinker', 'block.zuglichter.bremslicht': 'Bremslicht', 'key.zuglichter.blinker_links': 'Blinker links', 'key.zuglichter.blinker_rechts': 'Blinker rechts', 'key.zuglichter.warnblinker': 'Warnblinker', 'key.zuglichter.klingel': 'Tramklingel', 'key.zuglichter.kamera': 'Free Cam an/aus', 'key.zuglichter.verfolgen': 'Free Cam: Zug verfolgen', 'key.zuglichter.weich': 'Free Cam: weiche Kamera', 'meldung.zuglichter.blinker_links': 'Blinker links', 'meldung.zuglichter.blinker_rechts': 'Blinker rechts', 'meldung.zuglichter.warnblinker': 'Warnblinker AN', 'meldung.zuglichter.blinker_aus': 'Blinker AUS', 'meldung.zuglichter.keine_blinker': 'Keine passenden Blinker an diesem Zug.', 'meldung.zuglichter.kamera_an': 'Free Cam AN (K = zurück, J = verfolgen, N = weich, Mausrad = Tempo, Sprint + Mausrad = Zoom)', 'meldung.zuglichter.kamera_aus': 'Free Cam AUS', 'meldung.zuglichter.kamera_verboten': 'Free Cam auf diesem Server nur in Kreativ, Zuschauer oder als Operator.', 'meldung.zuglichter.erst_kamera': 'Zuerst die Free Cam einschalten (K).', 'meldung.zuglichter.verfolgen_an': 'Kamera folgt dem Zug', 'meldung.zuglichter.verfolgen_aus': 'Verfolgen AUS', 'meldung.zuglichter.nichts_zu_verfolgen': 'Kein Zug in 64 Blöcken Nähe.', 'meldung.zuglichter.weich_an': 'Weiche Kamera AN', 'meldung.zuglichter.weich_aus': 'Weiche Kamera AUS'})
de.update({'block.zuglichter.innenlicht': 'Innenbeleuchtung', 'key.zuglichter.horn_tief': 'Horn tief (halten)', 'key.zuglichter.horn_hoch': 'Horn hoch (halten)', 'key.zuglichter.innenlicht': 'Innenbeleuchtung an/aus', 'key.zuglichter.abfahrt': 'Abfahrtssignal', 'key.zuglichter.menue': 'Zug-Menü öffnen', 'meldung.zuglichter.kein_innenlicht': 'Dieser Zug hat keine Innenbeleuchtung.', 'meldung.zuglichter.innen_an': 'Innenlicht AN', 'meldung.zuglichter.innen_aus': 'Innenlicht AUS', 'menue.zuglichter.titel': 'ZUG-MENÜ', 'menue.zuglichter.horn_tief': 'Horn tief', 'menue.zuglichter.horn_hoch': 'Horn hoch', 'menue.zuglichter.abfahrt': 'Abfahrtssignal', 'menue.zuglichter.lautstaerke': 'Lautstärke', 'menue.zuglichter.auto': 'Signal beim Anfahren', 'menue.zuglichter.test': 'Anhören', 'menue.zuglichter.licht': 'Zuglicht', 'menue.zuglichter.innen': 'Innenlicht', 'menue.zuglichter.warn': 'Warnblinker', 'menue.zuglichter.gruss': 'Lichtgruß', 'menue.zuglichter.signal': 'Abfahrt!', 'menue.zuglichter.fertig': 'Fertig', 'horn.zuglichter.lok': 'Lok-Makrofon', 'horn.zuglichter.ezug': 'E-Triebzug', 'horn.zuglichter.diesel': 'Diesel-Dreiklang', 'horn.zuglichter.tram': 'Straßenbahn', 'abfahrt.zuglichter.tuerpiepen': 'Türpiepen', 'abfahrt.zuglichter.gong': 'Gong', 'abfahrt.zuglichter.pfiff': 'Schaffnerpfiff', 'abfahrt.zuglichter.doppelton': 'Doppelton', 'lautstaerke.zuglichter.leise': 'Leise', 'lautstaerke.zuglichter.normal': 'Normal', 'lautstaerke.zuglichter.laut': 'Laut', 'subtitles.zuglichter.horn': 'Zughorn', 'subtitles.zuglichter.abfahrt': 'Abfahrtssignal'})
de.update({'key.categories.zuglichter_kamera': 'Zuglichter: Free Cam', 'key.zuglichter.cam_vor': 'Kamera vorwärts', 'key.zuglichter.cam_zurueck': 'Kamera rückwärts', 'key.zuglichter.cam_links': 'Kamera links', 'key.zuglichter.cam_rechts': 'Kamera rechts', 'key.zuglichter.cam_hoch': 'Kamera hoch', 'key.zuglichter.cam_runter': 'Kamera runter', 'menue.zuglichter.klingel': 'Klingel', 'menue.zuglichter.klingeln': 'Klingeln', 'menue.zuglichter.ordner': 'Ordner öffnen', 'menue.zuglichter.neu_laden': 'Neu laden', 'menue.zuglichter.eigen': '★ %s', 'menue.zuglichter.eigen_stereo': '★ %s (Stereo)', 'menue.zuglichter.fehlt': '%s (fehlt)', 'klingel.zuglichter.glocke': 'Glocke'})
de.update({'block.zuglichter.zielanzeige': 'Zielanzeige', 'item.zuglichter.anzeigen_werkzeug': 'Anzeigen-Werkzeug', 'meldung.zuglichter.keine_anzeige': 'Dieser Zug hat keine Zielanzeige.', 'meldung.zuglichter.kamera_an': 'Free Cam AN: Pfeile = Kamera, WASD = Figur, , = Punkt, . = Fahrt, O = Zug anvisieren', 'meldung.zuglichter.punkt': 'Kamerapunkt %s gesetzt', 'meldung.zuglichter.punkte_voll': 'Maximal 30 Kamerapunkte.', 'meldung.zuglichter.zu_wenig_punkte': 'Setz zuerst mindestens 2 Kamerapunkte.', 'meldung.zuglichter.fahrt_stopp': 'Kamerafahrt angehalten', 'meldung.zuglichter.punkte_geloescht': 'Kamerapunkte gelöscht', 'meldung.zuglichter.zielen_an': 'Kamera schaut dem Zug nach', 'meldung.zuglichter.zielen_aus': 'Anvisieren AUS', 'key.zuglichter.cam_punkt': 'Kamerapunkt setzen', 'key.zuglichter.cam_fahrt': 'Kamerafahrt starten/stoppen', 'key.zuglichter.cam_loeschen': 'Kamerapunkte löschen', 'key.zuglichter.cam_zielen': 'Zug anvisieren', 'menue.zuglichter.anzeigen': 'Zielanzeigen bearbeiten', 'editor.zuglichter.titel': 'ANZEIGEN-EDITOR', 'editor.zuglichter.linie': 'Linie', 'editor.zuglichter.ziel': 'Ziel', 'editor.zuglichter.zusatz': 'Zusatzzeile (z. B. über Hbf)', 'editor.zuglichter.hex': 'Farbcode', 'editor.zuglichter.kasten': 'Linienfarbe', 'editor.zuglichter.nummer': 'Nummer', 'editor.zuglichter.schrift': 'Zielschrift', 'editor.zuglichter.breite': 'Breite (Blöcke)', 'editor.zuglichter.effekt': 'Effekt', 'editor.zuglichter.effekt.0': 'Normal', 'editor.zuglichter.effekt.1': 'Blinken', 'editor.zuglichter.effekt.2': 'Wechsel', 'editor.zuglichter.schnelltext': 'Schnelltext ▶', 'editor.zuglichter.laden': 'Vorlage laden (%s)', 'editor.zuglichter.merken': 'Als Vorlage', 'editor.zuglichter.weg': 'Löschen', 'editor.zuglichter.gemerkt': 'Vorlage gespeichert', 'editor.zuglichter.fehler': 'Speichern fehlgeschlagen', 'editor.zuglichter.ganzer_zug': 'Ganzer Zug (%s)', 'editor.zuglichter.speichern': 'Speichern', 'editor.zuglichter.abbrechen': 'Abbrechen', 'farbe.zuglichter.blau': 'Blau', 'farbe.zuglichter.hellblau': 'Hellblau', 'farbe.zuglichter.rot': 'Rot', 'farbe.zuglichter.gruen': 'Grün', 'farbe.zuglichter.gelb': 'Gelb', 'farbe.zuglichter.orange': 'Orange', 'farbe.zuglichter.violett': 'Violett', 'farbe.zuglichter.pink': 'Pink', 'farbe.zuglichter.braun': 'Braun', 'farbe.zuglichter.grau': 'Grau', 'farbe.zuglichter.schwarz': 'Schwarz', 'farbe.zuglichter.weiss': 'Weiß', 'farbe.zuglichter.led': 'LED-Orange', 'farbe.zuglichter.eigene': 'Eigene'})
de.update({'block.zuglichter.ankunftstafel':'Ankunftstafel','block.zuglichter.abfahrtstafel':'Abfahrtstafel','meldung.zuglichter.naechster_halt':'Nächster Halt: %s'})
de.update({'block.zuglichter.ice4_front': 'ICE 4 Frontlicht (BR 412)', 'block.zuglichter.ice4_schluss': 'ICE 4 Schlusslicht (BR 412)', 'block.zuglichter.ice4_wechsel': 'ICE 4 Wechsellicht (BR 412)', 'block.zuglichter.ice4_innen': 'ICE 4 Innenleiste (BR 412)', 'block.zuglichter.br146_front': 'BR 146 Frontlicht', 'block.zuglichter.br146_schluss': 'BR 146 Schlusslicht', 'block.zuglichter.br146_wechsel': 'BR 146 Wechsellicht'})
de.update({'block.zuglichter.ice4_tuer': 'ICE 4 Tür (BR 412)', 'block.zuglichter.tram_tuer': 'Straßenbahn-Tür', 'block.zuglichter.sbahn_tuer': 'S-Bahn-Tür', 'block.zuglichter.regio_tuer': 'Regionalzug-Tür', 'block.zuglichter.dosto_tuer': 'Pendeltür (Doppelstock)', 'key.zuglichter.tueren': 'Türen öffnen/schließen', 'key.zuglichter.tuer_auto': 'Türautomatik an/aus', 'meldung.zuglichter.keine_tueren': 'Dieser Zug hat keine Zugtüren.', 'meldung.zuglichter.tueren_auf': 'Türen offen', 'meldung.zuglichter.tueren_zu': 'Türen zu', 'meldung.zuglichter.auto_an': 'Türautomatik AN (öffnet am Bahnhof)', 'meldung.zuglichter.auto_aus': 'Türautomatik AUS'})
de.update({'block.zuglichter.dunkel_tuer':'Zugtür dunkel (Vorlage)'})
w('assets/zuglichter/lang/de_de.json',de)
w('assets/zuglichter/lang/en_us.json',de)
