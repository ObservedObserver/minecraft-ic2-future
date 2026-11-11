"""Check final packaged audio and preview the actual production OGG at game cadence."""
from pathlib import Path
import hashlib, io, itertools, json, subprocess, tempfile, wave, zipfile
import numpy as np
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
JAR=ROOT/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.4.jar'
OLD=ROOT/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.3.jar'
RATE=44100

def decode(data):
    return np.frombuffer(subprocess.check_output(['ffmpeg','-v','error','-i','pipe:0','-f','f32le','-ac','1','-ar',str(RATE),'-'],input=data),dtype='<f4').copy()

def write_preview(samples):
    with tempfile.TemporaryDirectory() as td:
        p=Path(td)/'preview.wav'
        with wave.open(str(p),'wb') as w:
            w.setnchannels(1);w.setsampwidth(2);w.setframerate(RATE);w.writeframes((samples*32767).astype('<i2').tobytes())
        subprocess.run(['ffmpeg','-v','error','-y','-i',str(p),'-codec:a','libmp3lame','-q:a','2',str(HERE/'single-and-burst.mp3')],check=True)

with zipfile.ZipFile(JAR) as jar,zipfile.ZipFile(OLD) as old:
    path='assets/firearms/sounds/'
    sounds=json.loads(jar.read('assets/firearms/sounds.json'))
    assert [s['name'] for s in sounds['carbine_shot']['sounds']]==['firearms:carbine_shot_1','firearms:carbine_shot_2']
    assert path+'carbine_shot_3.ogg' not in jar.namelist()
    assert not any('carbineverification' in n or '/test/' in n or 'carbine_probe' in n for n in jar.namelist())
    changed=[n for n in old.namelist() if not n.endswith('/') and (n not in jar.namelist() or old.read(n)!=jar.read(n))]
    expected={'META-INF/neoforge.mods.toml','assets/firearms/sounds.json'}|{path+n+'.ogg' for n in ['carbine_shot_1','carbine_shot_2','carbine_shot_3','carbine_distant']}
    assert set(changed)==expected,changed
    assert set(jar.namelist())-set(old.namelist())=={'THIRD_PARTY_AUDIO.md'}
    result={'jar_sha256':hashlib.sha256(JAR.read_bytes()).hexdigest(),'jar_size':JAR.stat().st_size,'changed_vs_local3':changed,'unchanged_class_count':sum(n.endswith('.class') for n in old.namelist()),'audio':{}}
    clips=[]
    for name in ['carbine_shot_1','carbine_shot_2','carbine_distant']:
        data=jar.read(path+name+'.ogg');x=decode(data);a=np.abs(x);active=np.flatnonzero(a>.02)
        result['audio'][name]={'sha256':hashlib.sha256(data).hexdigest(),'decoded_seconds':len(x)/RATE,'peak':float(a.max()),'onset_ms':float(active[0]*1000/RATE),'end_sample':float(x[-1])}
        assert .39<len(x)/RATE<.41 and a.max()<.95 and active[0]/RATE<.005 and abs(x[-1])<.002
        if name!='carbine_distant':clips.append(x)
    # Enumerate all overlapping take/pitch combinations at 400 RPM. Test the
    # decoded Vorbis samples, including overshoot, not just source PCM levels.
    variants=[np.interp(np.arange(0,len(c),pitch),np.arange(len(c)),c)*.85 for c in clips for pitch in [.985,1,1.015]]
    worst=0
    for picks in itertools.product(variants,repeat=3):
        mix=np.zeros(RATE)
        for i,c in enumerate(picks):
            offset=round(.15*i*RATE);mix[offset:offset+len(c)]+=c
        worst=max(worst,float(np.abs(mix).max()))
    assert worst<.95,worst
    result['worst_three_shot_overlap_peak']=worst
    preview=np.zeros(round(4.5*RATE))
    for index,start in enumerate([.1,1.0]+[2.0+i*.15 for i in range(10)]):
        c=clips[index%2]*.85;offset=round(start*RATE);preview[offset:offset+len(c)]+=c
    assert abs(preview).max()<.95
    write_preview(preview)
    (HERE/'artifact.json').write_text(json.dumps(result,indent=2)+'\n')
    print(json.dumps(result,indent=2))
