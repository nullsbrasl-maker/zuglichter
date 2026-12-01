# Erzeugt alle Sounds der Mod selbst (reine Synthese, keine fremden Aufnahmen).
import json, os, subprocess, tempfile, wave
import numpy as np
SR = 44100
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'src/main/resources/assets/zuglichter')

def t(sek): return np.arange(int(SR*sek))/SR
def ton(freqs, sek, obertoene, vib=0):
    x = t(sek); s = 0
    for f in freqs:
        phase = 2*np.pi*f*x + (vib*np.sin(2*np.pi*5*x) if vib else 0)
        s = s + sum(a*np.sin((i+1)*phase) for i, a in enumerate(obertoene))
    return s
def huell(s, an=0.02, aus=0.08):
    e = np.ones(len(s)); a = int(SR*an); b = int(SR*aus)
    e[:a] = np.linspace(0, 1, a); e[-b:] = np.linspace(1, 0, b)
    return s*e
def pause(sek): return np.zeros(int(SR*sek))
def speichern(name, s, pegel=0.85):
    s = s/np.max(np.abs(s))*pegel
    os.makedirs(R+'/sounds', exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix='.wav') as f:
        with wave.open(f.name, 'wb') as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
            w.writeframes((s*32767).astype('<i2').tobytes())
        subprocess.run(['ffmpeg','-y','-loglevel','error','-i',f.name,'-c:a','libvorbis','-q:a','5',f'{R}/sounds/{name}.ogg'], check=True)

# Hoerner: genau 1 Sekunde mit ganzzahligen Frequenzen, damit die Schleife nahtlos ist.
rau  = [1, .75, .6, .45, .35, .22, .15, .1]
hohl = [1, .15, .55, .1, .3, .05, .12]
weich = [1, .45, .2, .08]
HOERNER = {
 'horn_lok_tief':   ([311, 313], rau, 0),  'horn_lok_hoch':   ([420, 422], rau, 0),
 'horn_ezug_tief':  ([349], hohl, 0),      'horn_ezug_hoch':  ([466], hohl, 0),
 'horn_diesel_tief':([233, 277, 349], rau, 0), 'horn_diesel_hoch':([311, 370, 466], rau, 0),
 'horn_tram_tief':  ([392, 494], weich, 0), 'horn_tram_hoch':  ([523, 659], weich, 0),
}
for n, (f, o, v) in HOERNER.items():
    speichern(n, ton(f, 1.0, o, v), 0.8)

# Abfahrtssignale (eigene Tonfolgen)
piep = huell(ton([1850], .14, [1, .2]), .005, .02)
speichern('abfahrt_tuerpiepen', np.concatenate([np.concatenate([piep, pause(.11)]) for _ in range(8)]), 0.6)
def schlag(f, sek):
    s = ton([f], sek, [1, .35, .12]); return huell(s*np.exp(-t(sek)*3.5), .005, .05)
speichern('abfahrt_gong', np.concatenate([schlag(587, .45), schlag(740, .45), schlag(988, 1.2)]), 0.7)
def pfiff(sek):
    x = t(sek); tr = 0.55+0.45*np.sin(2*np.pi*28*x)
    rng = np.random.default_rng(7)
    return huell((ton([2350, 2410], sek, [1, .1]) + rng.normal(0, .12, len(x)))*tr, .02, .06)
speichern('abfahrt_pfiff', np.concatenate([pfiff(.3), pause(.12), pfiff(.9)]), 0.55)
speichern('abfahrt_doppelton', np.concatenate([schlag(880, .35), schlag(660, .7), pause(.15), schlag(880, .35), schlag(660, .9)]), 0.7)

namen = list(HOERNER) + ['abfahrt_tuerpiepen','abfahrt_gong','abfahrt_pfiff','abfahrt_doppelton']
json.dump({n: {'subtitle': 'subtitles.zuglichter.' + ('horn' if n.startswith('horn') else 'abfahrt'),
               'sounds': ['zuglichter:' + n]} for n in namen}, open(R+'/sounds.json','w'), indent=2)
print(len(namen), 'Sounds erzeugt')
