"""Encode actual per-tick captures as a silent 20 FPS preview; no interpolated frames."""
from pathlib import Path
import subprocess,json
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
SHOTS=ROOT/'.local/carbine-local5/after/screenshots'
clips=[('empty-reload',69),('hip-burst-60fps',44),('aim-burst-30fps',44),('tactical-reload',54)]
args=['ffmpeg','-v','error','-y']
for name,frames in clips:args+=['-framerate','20','-start_number','1','-i',str(SHOTS/f'{name}-%04d.png')]
filters=[]
for i,(_,frames) in enumerate(clips):filters.append(f'[{i}:v]trim=end_frame={frames},setpts=PTS-STARTPTS[v{i}]')
filters.append(''.join(f'[v{i}]' for i in range(len(clips)))+'concat=n=4:v=1:a=0[out]')
args+=['-filter_complex',';'.join(filters),'-map','[out]','-an','-c:v','libx264','-preset','fast','-crf','21','-pix_fmt','yuv420p','-movflags','+faststart',str(HERE/'reload-and-recoil.mp4')]
subprocess.run(args,check=True)
print('Encoded native captures: empty reload, hip burst, ADS burst, tactical reload')
