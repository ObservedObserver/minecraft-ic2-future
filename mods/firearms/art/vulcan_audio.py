"""Build the Vulcan's two positional loops from the locally archived player samples."""
import array
import json
import math
from pathlib import Path
import subprocess


def generate(root, sounds):
    source = Path(__file__).parent / 'audio-source'
    destination = root / 'assets/firearms/sounds'
    # Each clip wraps inside a sustained region. Overlap its tail with its head
    # and put the seam in the interior of the original waveform.
    layers = (
        ('vulcan_motor_loop', 'spl_minigun_player_1.mp3', .56, 1.23, .08, 1.1, 24),
        ('vulcan_fire_loop', 'spl_minigun_player_3.mp3', .14, 2.66, .10, .75, 48),
    )
    for event, clip, start, end, fade, gain, distance in layers:
        pcm = array.array('f', subprocess.check_output([
            'ffmpeg', '-v', 'error', '-i', str(source / clip), '-ac', '1', '-ar', '44100',
            '-af', f'highpass=f=36,volume={gain}', '-f', 'f32le', '-']))
        take = pcm[round(start * 44100):round(end * 44100)]
        overlap = round(fade * 44100)
        loop = take[overlap:-overlap]
        for i in range(overlap):
            angle = i * math.pi / (2 * (overlap - 1))
            loop.append(take[i - overlap] * math.cos(angle) + take[i] * math.sin(angle))
        # Place the encoder boundary at a quiet zero crossing.
        cut = min(range(1, overlap), key=lambda i: abs(loop[i-1]) + abs(loop[i]))
        loop = loop[cut:] + loop[:cut]
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', '44100',
                        '-ac', '1', '-i', '-', '-map_metadata', '-1',
                        '-fflags', '+bitexact', '-flags:a', '+bitexact', '-c:a', 'libvorbis',
                        '-q:a', '6', str(destination / (event + '.ogg'))], input=loop.tobytes(), check=True)
        sounds[event] = {'subtitle': 'subtitle.firearms.' + event,
                         'sounds': [{'name': 'firearms:' + event, 'attenuation_distance': distance}]}


if __name__ == '__main__':
    root = Path(__file__).resolve().parents[1] / 'src/main/resources'
    manifest = root / 'assets/firearms/sounds.json'
    sounds = json.loads(manifest.read_text())
    generate(root, sounds)
    manifest.write_text(json.dumps(sounds, ensure_ascii=False, indent=2) + '\n')
