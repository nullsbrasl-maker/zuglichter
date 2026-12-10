# Erzeugt Texturen, Modelle, Blockstates, Sprachdateien und Rezepte der Mod.
import json, os
from PIL import Image, ImageDraw

BASIS = os.path.dirname(os.path.abspath(__file__))
A = os.path.join(BASIS, 'src/main/resources/assets/schienenwelt')
D = os.path.join(BASIS, 'src/main/resources/data/schienenwelt')
MOD = 'schienenwelt'

def schreibe(pfad, daten):
    os.makedirs(os.path.dirname(pfad), exist_ok=True)
    with open(pfad, 'w', encoding='utf-8') as f:
        json.dump(daten, f, indent=2, ensure_ascii=False)

def rgb(h):
    return ((h >> 16) & 255, (h >> 8) & 255, h & 255, 255)

def bild(pfad, img):
    os.makedirs(os.path.dirname(pfad), exist_ok=True)
    img.save(pfad)

# ---------------------------------------------------------------- Entity-Textur
img = Image.new('RGBA', (16, 16), (255, 255, 255, 255))
bild(f'{A}/textures/entity/weiss.png', img)

# ---------------------------------------------------------------- Zug-Icons (Seitenansicht, 16x16)
ZUEGE = {
    'br612':  dict(haupt=0xEC0016, unten=0xC9CED4, dach=0x7F858C, nase='schraeg', fenster=0x1E2226, streifen=None),
    'ice4':   dict(haupt=0xF4F5F6, unten=0xF4F5F6, dach=0xC4C9CE, nase='lang', fenster=0x1E2226, streifen=0xEC0016),
    'talent2':dict(haupt=0xEC0016, unten=0xC9CED4, dach=0x80868D, nase='rund', fenster=0x1E2226, streifen=None),
    'rs1':    dict(haupt=0xEC0016, unten=0xC9CED4, dach=0x7F858C, nase='flach', fenster=0x1E2226, streifen=None),
    'br146':  dict(haupt=0xEC0016, unten=0x474C52, dach=0x8A9096, nase='lok', fenster=0x1E2226, streifen=None),
    'tram':   dict(haupt=0xF5C518, unten=0xF2F3F4, dach=0x8A9096, nase='tram', fenster=0x1E2226, streifen=None),
}

def zug_icon(name, z):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    H, U, DA, F = rgb(z['haupt']), rgb(z['unten']), rgb(z['dach']), rgb(z['fenster'])
    oben, unten_y = 4, 12
    if z['nase'] == 'tram':
        oben = 5
    # Dach
    d.rectangle([1, oben, 12, oben], fill=DA)
    # Kasten
    d.rectangle([0, oben + 1, 12, unten_y], fill=H)
    d.rectangle([0, unten_y - 1, 12, unten_y], fill=U)
    if z['streifen']:
        d.rectangle([0, oben + 5, 13, oben + 5], fill=rgb(z['streifen']))
    # Fensterband
    d.rectangle([1, oben + 2, 11, oben + 4], fill=F)
    for x in (4, 8):
        d.point((x, oben + 3), fill=H)
    # Nase
    n = z['nase']
    if n == 'lang':
        d.polygon([(12, oben + 1), (13, oben + 1), (15, unten_y - 2), (15, unten_y), (12, unten_y)], fill=H)
        d.line([(13, oben + 2), (14, oben + 4)], fill=F)
    elif n in ('schraeg', 'rund'):
        d.polygon([(12, oben + 1), (13, oben + 1), (15, oben + 4), (15, unten_y), (12, unten_y)], fill=H)
        d.line([(13, oben + 2), (14, oben + 4)], fill=F)
        d.point((15, unten_y - 1), fill=U)
    elif n == 'lok':
        d.rectangle([12, oben + 1, 14, unten_y], fill=H)
        d.rectangle([13, oben + 2, 14, oben + 3], fill=F)
    else:
        d.rectangle([12, oben + 1, 14, unten_y], fill=H)
        d.rectangle([13, oben + 2, 14, oben + 4], fill=F)
    # Licht
    d.point((14 if n != 'lang' else 15, unten_y - 2), fill=(255, 250, 200, 255))
    # Raeder
    for x in (2, 4, 9, 11):
        d.point((x, unten_y + 1), fill=(40, 40, 44, 255))
        d.point((x, unten_y + 2), fill=(70, 70, 74, 255))
    # Schiene
    d.line([(0, 15), (15, 15)], fill=(110, 90, 70, 255))
    return im

for name, z in ZUEGE.items():
    bild(f'{A}/textures/item/{name}.png', zug_icon(name, z))
    schreibe(f'{A}/models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:item/{name}'}})

# ---------------------------------------------------------------- Block-Texturen
def flaeche(farbe, rand=None, groesse=16):
    im = Image.new('RGBA', (groesse, groesse), rgb(farbe))
    if rand is not None:
        ImageDraw.Draw(im).rectangle([0, 0, groesse - 1, groesse - 1], outline=rgb(rand))
    return im

mast = Image.new('RGBA', (16, 16), rgb(0x7D838A))
dm = ImageDraw.Draw(mast)
for y in range(0, 16, 4):
    dm.line([(0, y), (15, y)], fill=rgb(0x6B7177))
bild(f'{A}/textures/block/mast.png', mast)

kopf = Image.new('RGBA', (16, 16), rgb(0x16181B))
dk = ImageDraw.Draw(kopf)
dk.rectangle([0, 0, 15, 15], outline=rgb(0xE5E7EB))
dk.ellipse([5, 1, 10, 6], fill=rgb(0x3A1010))
dk.ellipse([5, 7, 10, 12], fill=rgb(0x103A18))
bild(f'{A}/textures/block/signal_kopf.png', kopf)
bild(f'{A}/textures/block/signal_seite.png', flaeche(0x16181B))

tafel = Image.new('RGBA', (16, 16), rgb(0xF7F7F2))
dt = ImageDraw.Draw(tafel)
dt.rectangle([0, 0, 15, 15], outline=rgb(0x111111))
dt.rectangle([1, 1, 14, 14], outline=rgb(0x111111))
bild(f'{A}/textures/block/tafel_vorn.png', tafel)
bild(f'{A}/textures/block/tafel_hinten.png', flaeche(0x8A9096, 0x6B7177))

pb = Image.new('RGBA', (16, 16), rgb(0xD8232A))
dp = ImageDraw.Draw(pb)
for i in range(-16, 16, 6):
    dp.polygon([(i, 16), (i + 3, 16), (i + 19, 0), (i + 16, 0)], fill=rgb(0xF2F2F2))
bild(f'{A}/textures/block/prellbock.png', pb)
bild(f'{A}/textures/block/prellbock_balken.png', flaeche(0x3A3D42, 0x2A2D31))

# ---------------------------------------------------------------- Block-Modelle
def element(von, bis, tex, seiten=None):
    seiten = seiten or {}
    faces = {}
    for f in ('north', 'south', 'east', 'west', 'up', 'down'):
        faces[f] = {'texture': seiten.get(f, tex)}
    return {'from': von, 'to': bis, 'faces': faces}

modelle = {
    'signal': {
        'textures': {'mast': f'{MOD}:block/mast', 'kopf': f'{MOD}:block/signal_kopf',
                     'seite': f'{MOD}:block/signal_seite', 'particle': f'{MOD}:block/mast'},
        'elements': [
            element([7, 0, 7], [9, 9, 9], '#mast'),
            element([5, 8, 5.5], [11, 16, 8.5], '#seite', {'north': '#kopf'}),
            element([5, 15.5, 4.5], [11, 16, 5.5], '#seite'),
        ]},
    'tempotafel': {
        'textures': {'mast': f'{MOD}:block/mast', 'vorn': f'{MOD}:block/tafel_vorn',
                     'hinten': f'{MOD}:block/tafel_hinten', 'particle': f'{MOD}:block/tafel_vorn'},
        'elements': [
            element([7, 0, 7], [9, 6, 9], '#mast'),
            element([2, 6, 6], [14, 16, 7], '#hinten', {'north': '#vorn'}),
        ]},
    'bahnhofsschild': {
        'textures': {'mast': f'{MOD}:block/mast', 'particle': f'{MOD}:block/mast'},
        'elements': [
            element([7, 0, 7], [9, 16, 9], '#mast'),
            element([5, 0, 5], [11, 1, 11], '#mast'),
        ]},
    'prellbock': {
        'textures': {'p': f'{MOD}:block/prellbock', 'b': f'{MOD}:block/prellbock_balken', 'particle': f'{MOD}:block/prellbock'},
        'elements': [
            element([1, 0, 10], [4, 12, 13], '#b'),
            element([12, 0, 10], [15, 12, 13], '#b'),
            element([0, 7, 6], [16, 12, 10], '#p'),
            element([2, 8, 3], [5, 11, 6], '#b'),
            element([11, 8, 3], [14, 11, 6], '#b'),
            element([1.5, 7.5, 2], [5.5, 11.5, 3], '#p'),
            element([10.5, 7.5, 2], [14.5, 11.5, 3], '#p'),
            element([3, 0, 13], [13, 3, 16], '#b'),
        ]},
}
for name, m in modelle.items():
    m['parent'] = 'minecraft:block/block'
    schreibe(f'{A}/models/block/{name}.json', m)
    schreibe(f'{A}/models/item/{name}.json', {'parent': f'{MOD}:block/{name}'})

DREHUNG = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
for name in ('tempotafel', 'bahnhofsschild', 'prellbock'):
    schreibe(f'{A}/blockstates/{name}.json', {'variants': {
        f'facing={f}': {'model': f'{MOD}:block/{name}', 'y': y} for f, y in DREHUNG.items()}})
varianten = {}
for f, y in DREHUNG.items():
    for fahrt in ('true', 'false'):
        for strom in ('true', 'false'):
            varianten[f'facing={f},fahrt={fahrt},strom={strom}'] = {'model': f'{MOD}:block/signal', 'y': y}
schreibe(f'{A}/blockstates/signal.json', {'variants': varianten})

# ---------------------------------------------------------------- Loot (Bloecke droppen sich selbst)
for name in ('signal', 'tempotafel', 'bahnhofsschild', 'prellbock'):
    schreibe(f'{D}/loot_table/blocks/{name}.json', {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{MOD}:{name}'}],
                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})

# ---------------------------------------------------------------- Rezepte
def rezept(name, muster, schluessel):
    schreibe(f'{D}/recipe/{name}.json', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': muster,
        'key': {k: {'item': v} for k, v in schluessel.items()},
        'result': {'id': f'{MOD}:{name}', 'count': 1}})

G, I, M, R = 'minecraft:glass_pane', 'minecraft:iron_ingot', 'minecraft:minecart', 'minecraft:redstone'
rezept('br612', ['GGG', 'IMI', 'CRC'], {'G': G, 'I': I, 'M': M, 'R': R, 'C': 'minecraft:red_dye'})
rezept('ice4', ['GGG', 'OMO', 'WRW'], {'G': G, 'O': 'minecraft:gold_ingot', 'M': M, 'R': R, 'W': 'minecraft:white_dye'})
rezept('talent2', ['GGG', 'IMI', 'CRL'], {'G': G, 'I': I, 'M': M, 'R': R, 'C': 'minecraft:red_dye', 'L': 'minecraft:light_gray_dye'})
rezept('rs1', [' G ', 'IMI', 'CRC'], {'G': G, 'I': I, 'M': M, 'R': R, 'C': 'minecraft:red_dye'})
rezept('br146', ['GIG', 'IMI', 'CBC'], {'G': G, 'I': I, 'M': M, 'B': 'minecraft:redstone_block', 'C': 'minecraft:red_dye'})
rezept('tram', ['GGG', 'IMI', 'YRY'], {'G': G, 'I': I, 'M': M, 'R': R, 'Y': 'minecraft:yellow_dye'})
rezept('signal', [' R ', ' G ', ' I '], {'R': 'minecraft:red_dye', 'G': 'minecraft:lime_dye', 'I': I})
rezept('tempotafel', ['WWW', 'WBW', ' I '], {'W': 'minecraft:white_dye', 'B': 'minecraft:black_dye', 'I': I})
rezept('bahnhofsschild', ['LLL', ' I ', ' I '], {'L': 'minecraft:blue_dye', 'I': I})
rezept('prellbock', ['RWR', 'III'], {'R': 'minecraft:red_dye', 'W': 'minecraft:white_dye', 'I': I})

# ---------------------------------------------------------------- Sprache
de = {
    'itemGroup.schienenwelt': 'Schienenwelt – Deutsche Züge',
    'entity.schienenwelt.zug': 'Zug',
    'item.schienenwelt.br612': 'BR 612 RegioSwinger',
    'item.schienenwelt.ice4': 'ICE 4 (BR 412)',
    'item.schienenwelt.talent2': 'Talent 2 (BR 1442)',
    'item.schienenwelt.rs1': 'Regio-Shuttle RS1 (BR 650)',
    'item.schienenwelt.br146': 'BR 146 mit Doppelstockwagen',
    'item.schienenwelt.tram': 'Straßenbahn NGT',
    'block.schienenwelt.signal': 'Ks-Signal',
    'block.schienenwelt.tempotafel': 'Geschwindigkeitstafel (Lf 7)',
    'block.schienenwelt.bahnhofsschild': 'Bahnhofsschild',
    'block.schienenwelt.prellbock': 'Prellbock',
    'key.categories.schienenwelt': 'Schienenwelt (Führerstand)',
    'key.schienenwelt.richtung': 'Fahrtrichtung (V / 0 / R)',
    'key.schienenwelt.tueren': 'Türen öffnen/schließen',
    'key.schienenwelt.licht': 'Spitzenlicht',
    'key.schienenwelt.horn_tief': 'Horn tief',
    'key.schienenwelt.horn_hoch': 'Horn hoch',
    'key.schienenwelt.afb': 'Tempomat (AFB)',
    'key.schienenwelt.sifa': 'Sifa bestätigen',
    'key.schienenwelt.menue': 'Zug-Menü',
    'schienenwelt.item.info': '%s Wagen · bis %s km/h',
    'schienenwelt.item.lack': 'Lackierung: %s',
    'schienenwelt.item.wagen': 'Wagenzahl: %s',
    'schienenwelt.item.hilfe1': 'Rechtsklick auf eine Schiene: Zug aufgleisen',
    'schienenwelt.item.hilfe2': 'Schleichen + Rechtsklick in die Luft: Wagenzahl',
    'schienenwelt.item.hilfe3': 'Schleichen + Rechtsklick in die Luft: Lackierung',
    'schienenwelt.signal.fahrt': 'Signal zeigt Fahrt (grün)',
    'schienenwelt.signal.halt': 'Signal zeigt Halt (rot)',
    'schienenwelt.tempo.gesetzt': 'Höchstgeschwindigkeit ab hier: %s km/h',
    'schienenwelt.richtung.1': 'Fahrtrichtung: VORWÄRTS',
    'schienenwelt.richtung.0': 'Fahrtrichtung: NEUTRAL',
    'schienenwelt.richtung.-1': 'Fahrtrichtung: RÜCKWÄRTS',
    'schienenwelt.meldung.keine_schiene': 'Klicke auf eine Schiene, um den Zug aufzugleisen.',
    'schienenwelt.meldung.zu_kurz': 'Das Gleis ist zu kurz! Der Zug braucht %s Blöcke gerades oder verbundenes Gleis hinter dem Klickpunkt.',
    'schienenwelt.meldung.gesetzt': 'Zug aufgegleist! Rechtsklick vorne in den Zug = Führerstand.',
    'schienenwelt.meldung.entfernen_hilfe': 'Schleichen + Linksklick entfernt den Zug.',
    'schienenwelt.meldung.faehrt_noch': 'Der Zug fährt noch!',
    'schienenwelt.meldung.tueren_zu': 'Die Türen sind geschlossen.',
    'schienenwelt.meldung.voll': 'Kein Platz mehr frei.',
    'schienenwelt.meldung.fuehrerstand': '§bFührerstand: §fR §7Richtung  §fW/S §7Fahrhebel  §fLeertaste §7Schnellbremse  §fO §7Türen  §fH/B §7Horn  §fG §7AFB  §fV §7Sifa  §fM §7Menü',
    'schienenwelt.meldung.erst_halten': 'Erst anhalten!',
    'schienenwelt.meldung.afb_an': 'AFB (Tempomat) an – W/S ändern die Zielgeschwindigkeit',
    'schienenwelt.meldung.afb_aus': 'AFB aus',
    'schienenwelt.meldung.lzb_zwang': '§cZwangsbremsung: Geschwindigkeit überschritten!',
    'schienenwelt.meldung.sifa_zwang': '§cZwangsbremsung: Sifa nicht bestätigt!',
    'schienenwelt.meldung.signal_zwang': '§cZwangsbremsung: Halt zeigendes Signal überfahren!',
    'schienenwelt.meldung.zwang_geloest': 'Zwangsbremsung gelöst.',
    'schienenwelt.meldung.tempo': 'Höchstgeschwindigkeit: %s km/h',
    'schienenwelt.meldung.kollision': '§cAchtung: Zusammenstoß mit einem anderen Zug!',
    'schienenwelt.meldung.gleisende': '§cDer Zug ist auf das Gleisende geprallt!',
    'schienenwelt.ansage.naechster': 'Nächster Halt:',
    'schienenwelt.ansage.ausstieg': 'Bitte beachten Sie beim Aussteigen die Lücke zwischen Zug und Bahnsteigkante.',
    'schienenwelt.ansage.endstation': 'Endstation. Bitte alle aussteigen.',
    'schienenwelt.ansage.alle_aussteigen': 'Endstation – dieser Zug endet hier. Bitte alle aussteigen.',
    'schienenwelt.ansage.nach': 'nach',
    'schienenwelt.hud.fahren': 'Fahren %s %%',
    'schienenwelt.hud.bremsen': 'Bremsen %s %%',
    'schienenwelt.hud.null': 'Fahrhebel 0',
    'schienenwelt.hud.richtung': 'Richtung',
    'schienenwelt.hud.tueren': 'TÜR',
    'schienenwelt.hud.licht': 'LICHT',
    'schienenwelt.hud.ziel': 'Ziel: %s km/h in %s m',
    'schienenwelt.hud.frei': 'Strecke frei · max. %s km/h',
    'schienenwelt.hud.halt': 'Nächster Halt: %s (%s m)',
    'schienenwelt.hud.gleisende': 'Gleisende erreicht',
    'schienenwelt.hud.hilfe': 'R = Richtung wählen (V)|W = Fahrhebel hoch, S = runter|Leertaste = Schnellbremse|O = Türen · I = Licht · H/B = Horn|G = Tempomat · V = Sifa · M = Menü',
    'schienenwelt.menue.titel': 'Zug-Menü',
    'schienenwelt.menue.linie': 'Linie',
    'schienenwelt.menue.ziel': 'Ziel',
    'schienenwelt.menue.schnellziel': 'Schnellziel',
    'schienenwelt.menue.lack': 'Lack: %s',
    'schienenwelt.menue.lzb': 'Zugbeeinflussung',
    'schienenwelt.menue.ansagen': 'Ansagen',
    'schienenwelt.menue.fertig': 'Fertig',
    'schienenwelt.menue.wagen': 'Wagen',
    'schienenwelt.menue.hinweis': 'Vorschau der Zielanzeige:',
    'schienenwelt.halt.titel': 'Name des Bahnhofs',
    'schienenwelt.halt.hinweis': 'Züge sagen diesen Namen an, wenn sie sich nähern.',
}
for s in ('horn', 'motor', 'tuer', 'gong', 'warnung'):
    de[f'subtitles.schienenwelt.{s}'] = {'horn': 'Zug hupt', 'motor': 'Zugmotor', 'tuer': 'Zugtür',
                                          'gong': 'Ansage-Gong', 'warnung': 'Warnton im Führerstand'}[s]
schreibe(f'{A}/lang/de_de.json', de)

en = dict(de)
en.update({
    'itemGroup.schienenwelt': 'Schienenwelt – German Trains',
    'entity.schienenwelt.zug': 'Train',
    'item.schienenwelt.br146': 'BR 146 with double-deck coaches',
    'item.schienenwelt.tram': 'NGT Tram',
    'block.schienenwelt.signal': 'Ks Signal',
    'block.schienenwelt.tempotafel': 'Speed Board (Lf 7)',
    'block.schienenwelt.bahnhofsschild': 'Station Sign',
    'block.schienenwelt.prellbock': 'Buffer Stop',
    'key.categories.schienenwelt': 'Schienenwelt (Cab)',
    'key.schienenwelt.richtung': 'Direction (F / 0 / R)',
    'key.schienenwelt.tueren': 'Open/close doors',
    'key.schienenwelt.licht': 'Head lights',
    'key.schienenwelt.horn_tief': 'Horn low',
    'key.schienenwelt.horn_hoch': 'Horn high',
    'key.schienenwelt.afb': 'Cruise control (AFB)',
    'key.schienenwelt.sifa': 'Acknowledge dead man switch',
    'key.schienenwelt.menue': 'Train menu',
})
schreibe(f'{A}/lang/en_us.json', en)
print('Ressourcen erzeugt')
