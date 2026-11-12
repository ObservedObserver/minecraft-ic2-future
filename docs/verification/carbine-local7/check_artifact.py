"""Verify that workshop art did not change gun behavior, sound, recipes or inventories."""
from pathlib import Path
import hashlib,json,zipfile
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
jar=ROOT/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.7.jar';old=jar.with_name('firearms-neoforge-26.3.0-local.6.jar')
sha=lambda p:hashlib.sha256(p.read_bytes()).hexdigest()
with zipfile.ZipFile(old) as a,zipfile.ZipFile(jar) as b:
    preserved=[n for n in a.namelist() if not n.endswith('/') and (n.startswith('data/') or n.endswith('.class') and not n.startswith(('dev/firearms/WorkshopBlock','dev/firearms/client/WorkshopScreen','dev/firearms/Firearms.class')) or n.startswith('assets/firearms/') and not n.startswith(('assets/firearms/blockstates/','assets/firearms/models/block/','assets/firearms/textures/block/','assets/firearms/items/gunsmith_bench','assets/firearms/items/magazine_loader')))]
    for n in preserved:assert a.read(n)==b.read(n),n
    assert not any('probe' in n.lower() or '/test/' in n.lower() for n in b.namelist())
    changed_classes=[n for n in a.namelist() if n.endswith('.class') and a.read(n)!=b.read(n)]
    for n in changed_classes:assert n in ['dev/firearms/WorkshopBlock.class','dev/firearms/client/WorkshopScreen.class','dev/firearms/Firearms.class'],n
for p in [ROOT/'.local/carbine-local7/after/mods'/jar.name,ROOT/'.local/carbine-local7/packaged-tests/mods'/jar.name]:assert sha(p)==sha(jar),p
out={'file':jar.name,'sha256':sha(jar),'bytes':jar.stat().st_size,'unchanged_vs_local6':preserved,'changed_existing_production_classes':changed_classes,'test_and_client_copies_match':True,'no_test_code_in_production':True}
(HERE/'artifact.json').write_text(json.dumps(out,indent=2)+'\n');print(f'{len(preserved)} existing entries unchanged; final JAR {sha(jar)}')
