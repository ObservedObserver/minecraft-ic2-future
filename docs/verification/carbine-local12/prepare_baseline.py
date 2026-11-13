"""Prepare a disposable instance using only the released local11 production JARs."""
from pathlib import Path
import hashlib,json,shutil,zipfile
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent;BASE=ROOT/'.local/carbine-local12'
old=json.loads((HERE/'base.lock.json').read_text());assert old['package']=='Minecraft26.3-Mods-Firearms-local11.zip' and old['mod_count']==15
source=ROOT/'.local/releases'/old['package'];assert hashlib.sha256(source.read_bytes()).hexdigest()==old['package_sha256']
row=next(x for x in old['mods'] if '/firearms-' in x['file'])
with zipfile.ZipFile(source) as z:data=z.read(old['package'][:-4]+'/'+row['file'])
assert hashlib.sha256(data).hexdigest()==row['sha256']
(BASE/'baseline').mkdir(exist_ok=True);(BASE/'baseline'/Path(row['file']).name).write_bytes(data)
run=BASE/'before';run.mkdir(exist_ok=True)
if not (run/'saves').exists():shutil.copytree(ROOT/'.local/carbine-local11/after/saves',run/'saves')
(HERE/'baseline-artifact.json').write_text(json.dumps({'package':old['package'],'jar':row,'copied_world':'isolated copy of local11 verification world; fixture constructed with this released JAR'},indent=2)+'\n')
print('Prepared isolated local11 baseline; next: UTILITY_PHASE=before python3 '+str(HERE/'client.py')+' start')
