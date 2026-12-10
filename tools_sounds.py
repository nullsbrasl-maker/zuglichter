# Erzeugt alle Sounds der Mod selbst (reine Synthese, keine fremden Aufnahmen).
import json, os, subprocess, tempfile, wave
import numpy as np
SR = 44100
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'src/main/resources/assets/schienenwelt')
rng = np.random.default_rng(12)

def t(sek): return np.arange(int(SR * sek)) / SR
def ton(freqs, sek, obertoene, vib=0):
    x = t(sek); s = 0
    for f in freqs:
        phase = 2 * np.pi * f * x + (vib * np.sin(2 * np.pi * 5 * x) if vib else 0)
        s = s + sum(a * np.sin((i + 1) * phase) for i, a in enumerate(obertoene))
    return s
def huell(s, an=0.02, aus=0.08):
    e = np.ones(len(s)); a = max(1, int(SR * an)); b = max(1, int(SR * aus))
    e[:a] = np.linspace(0, 1, a); e[-b:] = np.linspace(1, 0, b)
    return s * e
def pause(sek): return np.zeros(int(SR * sek))
def tiefpass(s, k):
    # einfacher gleitender Mittelwert als Tiefpass
    return np.convolve(s, np.ones(k) / k, mode='same')
def nahtlos(s, ueber=0.25):
    # Ende in den Anfang ueberblenden, damit die Schleife nicht knackt
    n = int(SR * ueber)
    kopf, rumpf, schwanz = s[:n], s[n:-n], s[-n:]
    f = np.linspace(0, 1, n)
    return np.concatenate([schwanz * (1 - f) + kopf * f, rumpf])
def speichern(name, s, pegel=0.85):
    s = s / (np.max(np.abs(s)) + 1e-9) * pegel
    os.makedirs(R + '/sounds', exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix='.wav') as f:
        with wave.open(f.name, 'wb') as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
            w.writeframes((s * 32767).astype('<i2').tobytes())
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', f.name, '-c:a', 'libvorbis', '-q:a', '5',
                        f'{R}/sounds/{name}.ogg'], check=True)

# ---------------- Hoerner: genau 1 Sekunde mit ganzzahligen Frequenzen -> nahtlose Schleife
rau = [1, .75, .6, .45, .35, .22, .15, .1]
hohl = [1, .15, .55, .1, .3, .05, .12]
weich = [1, .45, .2, .08]
HOERNER = {
    'horn_lok_tief': ([311, 313], rau), 'horn_lok_hoch': ([420, 422], rau),
    'horn_ezug_tief': ([349, 350], hohl), 'horn_ezug_hoch': ([466, 467], hohl),
    'horn_diesel_tief': ([233, 277, 349], rau), 'horn_diesel_hoch': ([311, 370, 466], rau),
    'horn_tram_tief': ([392, 494], weich), 'horn_tram_hoch': ([523, 659], weich),
}
for n, (f, o) in HOERNER.items():
    speichern(n, ton(f, 1.0, o), 0.8)

# ---------------- Motoren (Schleifen, 2 s)
x = t(2.25)
# Diesel: tiefes Brummen mit Zuendtakt
takt = 0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 26 * x))
diesel = (np.sin(2 * np.pi * 52 * x) * 0.8 + np.sin(2 * np.pi * 104 * x) * 0.35 + np.sin(2 * np.pi * 78 * x) * 0.3)
diesel = diesel * (0.65 + 0.35 * tiefpass(takt, 200)) + tiefpass(rng.normal(0, 0.5, len(x)), 30) * 0.5
speichern('motor_diesel', nahtlos(diesel), 0.7)
# Elektro: Umrichter-Pfeifen mit Brummen
el = np.sin(2 * np.pi * 330 * x) * 0.35 + np.sin(2 * np.pi * 660 * x) * 0.18 + np.sin(2 * np.pi * 110 * x) * 0.4
el += np.sin(2 * np.pi * 990 * x + 0.3 * np.sin(2 * np.pi * 3 * x)) * 0.12 + tiefpass(rng.normal(0, 0.3, len(x)), 12) * 0.25
speichern('motor_elektro', nahtlos(el), 0.6)
# ICE: hoeheres, saubereres Singen
ice = np.sin(2 * np.pi * 440 * x) * 0.3 + np.sin(2 * np.pi * 880 * x) * 0.22 + np.sin(2 * np.pi * 1320 * x) * 0.1
ice += np.sin(2 * np.pi * 147 * x) * 0.3 + tiefpass(rng.normal(0, 0.3, len(x)), 6) * 0.2
speichern('motor_ice', nahtlos(ice), 0.55)
# Lok: kraeftiger mit Luefter
lok = np.sin(2 * np.pi * 100 * x) * 0.6 + np.sin(2 * np.pi * 200 * x) * 0.3 + np.sin(2 * np.pi * 370 * x) * 0.2
lok += tiefpass(rng.normal(0, 0.6, len(x)), 18) * 0.45
speichern('motor_lok', nahtlos(lok), 0.65)
# Tram: Summen und Klappern
tram = np.sin(2 * np.pi * 240 * x) * 0.35 + np.sin(2 * np.pi * 480 * x) * 0.15 + np.sin(2 * np.pi * 120 * x) * 0.3
tram += tiefpass(rng.normal(0, 0.4, len(x)), 10) * 0.3
speichern('motor_tram', nahtlos(tram), 0.55)

# ---------------- Rollgeraeusch und Bremse
roll = tiefpass(rng.normal(0, 1, len(x)), 40) * 0.8 + tiefpass(rng.normal(0, 1, len(x)), 8) * 0.25
roll += np.sin(2 * np.pi * 63 * x) * 0.2
speichern('rollen', nahtlos(roll), 0.6)
br = np.sin(2 * np.pi * 2350 * x + 4 * np.sin(2 * np.pi * 7 * x)) * 0.5 + np.sin(2 * np.pi * 3100 * x) * 0.2
br += tiefpass(rng.normal(0, 0.4, len(x)), 4) * 0.2
speichern('bremse', nahtlos(br), 0.4)

# ---------------- Schienenstoss: zwei dumpfe Schlaege (Drehgestell)
def schlag(f, sek, abkling=30):
    s = (ton([f], sek, [1, .5, .2]) + rng.normal(0, 0.6, int(SR * sek))) * np.exp(-t(sek) * abkling)
    return huell(tiefpass(s, 6), .002, .02)
stoss = np.concatenate([schlag(90, .16), pause(.07), schlag(85, .16), pause(.28), schlag(92, .16), pause(.07), schlag(88, .18)])
speichern('schienenstoss', stoss, 0.8)

# ---------------- Tueren
zisch = huell(tiefpass(rng.normal(0, 1, int(SR * .6)), 3) * np.exp(-t(.6) * 4), .01, .1)
speichern('tuer_auf', np.concatenate([zisch, schlag(140, .2, 18)]), 0.6)
speichern('tuer_zu', np.concatenate([zisch[:int(SR * .3)], schlag(120, .25, 14)]), 0.7)
piep = huell(ton([1850], .14, [1, .2]), .005, .02)
speichern('tuer_piepen', np.concatenate([np.concatenate([piep, pause(.11)]) for _ in range(7)]), 0.55)

# ---------------- Gong, Warnungen, Richtung, Prellbock
def glocke(f, sek):
    s = ton([f], sek, [1, .35, .12]); return huell(s * np.exp(-t(sek) * 3.5), .005, .05)
speichern('gong', np.concatenate([glocke(659, .45), glocke(523, .45), glocke(784, 1.1)]), 0.6)
sifa = np.concatenate([huell(ton([1000], .45, [1, .1]), .01, .02), pause(.15)])
speichern('sifa', sifa, 0.55)
zw = np.concatenate([huell(ton([1000, 1004], .5, [1, .3]), .01, .02), pause(.05), huell(ton([700], .5, [1, .3]), .01, .02)] * 2)
speichern('zwangsbremsung', zw, 0.7)
speichern('lzb_warnung', np.concatenate([huell(ton([2000], .12, [1]), .005, .02), pause(.06), huell(ton([2000], .12, [1]), .005, .02)]), 0.5)
speichern('richtung', np.concatenate([schlag(400, .08, 60), pause(.04), schlag(300, .1, 50)]), 0.6)
speichern('prellbock', np.concatenate([schlag(55, .6, 6), schlag(70, .4, 10)]), 0.9)

# ---------------- sounds.json
REICHWEITE = {'horn': 128, 'motor': 48, 'rollen': 48, 'bremse': 40, 'schienenstoss': 40, 'tuer': 24,
              'gong': 16, 'sifa': 8, 'zwangsbremsung': 8, 'lzb': 8, 'richtung': 8, 'prellbock': 48}
UNTERTITEL = {'horn': 'horn', 'motor': 'motor', 'rollen': 'motor', 'bremse': 'motor', 'schienenstoss': 'motor',
              'tuer': 'tuer', 'gong': 'gong', 'sifa': 'warnung', 'zwangsbremsung': 'warnung', 'lzb': 'warnung',
              'richtung': 'warnung', 'prellbock': 'motor'}
namen = sorted(f[:-4] for f in os.listdir(R + '/sounds') if f.endswith('.ogg'))
daten = {}
for n in namen:
    k = n.split('_')[0]
    daten[n] = {'subtitle': 'subtitles.schienenwelt.' + UNTERTITEL.get(k, 'motor'),
                'sounds': [{'name': 'schienenwelt:' + n, 'attenuation_distance': REICHWEITE.get(k, 32)}]}
json.dump(daten, open(R + '/sounds.json', 'w'), indent=2)
print(len(namen), 'Sounds erzeugt')
