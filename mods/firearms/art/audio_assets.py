"""Import selected user audio; synthesize cues with no supplied replacement."""
import json, math, random, struct, wave, tempfile, subprocess
from pathlib import Path

def generate(root,save):
    rate=44100;sounds={}
    source_dir=root.parents[2]/'art/audio-source'
    selection=source_dir/'selection.json'
    selected=json.loads(selection.read_text())['events'] if selection.exists() else {}
    for event, clips in selected.items():
        if not clips:raise ValueError(f'Empty audio selection: {event}')
        for clip in clips:
            if Path(clip['file']).name!=clip['file']:raise ValueError('Audio sources must be local filenames')
            if not (source_dir/clip['file']).is_file():raise FileNotFoundError(source_dir/clip['file'])
    durations={'rifle_unlock':.12,'rifle_extract':.16,'rifle_feed':.12,'rifle_lock':.13,'carbine_shot':.48,'carbine_distant':.65,'carbine_reload':.18,'mag_out':.24,'mag_in':.24,'bolt':.28,'carbine_empty':.09,'magazine_load':.1,'hit':.08,'headshot':.11}
    def pulse(t,start,decay,freq,noise,body,n):
        u=t-start
        return 0 if u<0 else (noise*n+body*math.sin(2*math.pi*freq*u))*math.exp(-u*decay)
    for name,duration in durations.items():
        clips=selected.get(name)
        variants=len(clips) if clips else (3 if name=='carbine_shot' else 1); entries=[]
        for variant in range(variants):
            rng=random.Random(name+str(variant));frames=[];lo=0;mid=0
            for i in range(int(rate*duration)):
                t=i/rate;n=rng.uniform(-1,1);lo=.96*lo+.04*n;mid=.6*mid+.4*n
                if name in ['carbine_shot','carbine_distant']:
                    # Sharp broadband crack + low blast + irregular early reflections + mechanical tail.
                    v=.72*n*math.exp(-t*180)+1.1*mid*math.exp(-t*38)+1.6*lo*math.exp(-t*11)
                    v+=.4*math.sin(2*math.pi*(117*t-80*t*t))*math.exp(-t*48)
                    for start,amp in [(.017,.27),(.034,.19),(.063,.14),(.097,.075)]:
                        if t>=start:v+=amp*mid*math.exp(-(t-start)*20)
                    v+=pulse(t,.068,95,1680,.1,.08,n)
                    if name=='carbine_distant':v=.22*v+2*lo*math.exp(-t*10)
                elif name=='carbine_reload':v=.4*mid*math.sin(math.pi*t/duration)**2
                elif name=='mag_out':v=pulse(t,0,85,1900,.35,.09,n)+pulse(t,.045,24,430,.16,.07,mid)
                elif name=='mag_in':v=pulse(t,.006,65,320,.45,.34,n)+pulse(t,.045,110,2100,.24,.12,n)
                elif name=='bolt':v=pulse(t,0,30,920,.3,.1,n)+pulse(t,.085,85,270,.6,.32,n)+pulse(t,.109,120,2400,.13,.1,n)
                elif name=='rifle_unlock':v=pulse(t,0,85,1200,.24,.12,n)+pulse(t,.025,70,410,.12,.10,mid)
                elif name=='rifle_extract':v=pulse(t,0,42,850,.22,.08,mid)+pulse(t,.016,90,2200,.28,.11,n)
                elif name=='rifle_feed':v=pulse(t,0,60,600,.25,.13,mid)+pulse(t,.03,95,1600,.13,.07,n)
                elif name=='rifle_lock':v=pulse(t,0,90,300,.42,.29,n)+pulse(t,.023,120,1850,.18,.08,n)
                elif name=='carbine_empty':v=pulse(t,0,110,1450,.33,.12,n)
                elif name=='magazine_load':v=pulse(t,0,95,2300,.27,.07,n)+pulse(t,.03,95,650,.2,.08,n)
                else:v=pulse(t,0,90,1700 if name=='headshot' else 1000,.32,.08,n)
                v=math.tanh(v*1.4)*.86*min(1,i/18)*min(1,(duration-t)/.012)
                frames.append(struct.pack('<h',round(v*32767)))
            suffix=f'_{variant+1}' if variants>1 or name=='carbine_shot' else '';filename=name+suffix
            out=root/'assets/firearms/sounds'/f'{filename}.ogg';out.parent.mkdir(parents=True,exist_ok=True)
            bases=[filename]+(['carbine_shot_1'] if name=='carbine_shot' else [])
            source=next((source_dir/(base+ext) for base in bases for ext in ['.wav','.flac','.ogg','.mp3'] if (source_dir/(base+ext)).exists()),None)
            filters=clips[variant].get('filter','') if clips else ''
            if clips:source=source_dir/clips[variant]['file']
            if source is not None:
                subprocess.run(['ffmpeg','-v','error','-y','-i',str(source),'-ac','1','-ar',str(rate),'-af',','.join(filter(None,[filters,'alimiter=limit=0.95:level=false:latency=true'])),'-fflags','+bitexact','-flags:a','+bitexact','-c:a','libvorbis','-q:a','6',str(out)],check=True)
                entries.append({'name':'firearms:'+filename,'attenuation_distance':64 if name=='carbine_distant' else 16})
                continue
            with tempfile.TemporaryDirectory() as td:
                wav=Path(td)/'sound.wav'
                with wave.open(str(wav),'wb') as w:w.setnchannels(1);w.setsampwidth(2);w.setframerate(rate);w.writeframes(b''.join(frames))
                subprocess.run(['ffmpeg','-v','error','-y','-i',str(wav),'-fflags','+bitexact','-flags:a','+bitexact','-c:a','libvorbis','-q:a','6',str(out)],check=True)
            entries.append({'name':'firearms:'+filename,'attenuation_distance':64 if name=='carbine_distant' else 16})
        sounds[name]={'sounds':entries}
        # A smaller selection must not leave obsolete randomized takes in the package.
        expected={entry['name'].split(':')[1]+'.ogg' for entry in entries}
        for old in (root/'assets/firearms/sounds').glob(name+'_*.ogg'):
            if old.name not in expected:old.unlink()
    (root/'assets/firearms/sounds/carbine_shot.ogg').unlink(missing_ok=True)
    from vulcan_audio import generate as generate_vulcan
    generate_vulcan(root, sounds)
    save('assets/firearms/sounds.json',sounds)
