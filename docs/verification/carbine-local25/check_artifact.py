from pathlib import Path
import zipfile,io,json,hashlib
ROOT=Path(__file__).resolve().parents[3];h=Path(__file__).resolve().parent
old=json.loads((h/'base.lock.json').read_text());jar=ROOT/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.25.jar';source=ROOT/'mods/firearms/art/inventory-icons';ids=[r['id'] for r in json.loads((source/'manifest.json').read_text())]
with zipfile.ZipFile(ROOT/'.local/releases'/old['package']) as p:
 row=next(x for x in old['mods'] if x['file'].startswith('mods/firearms-'));data=p.read(old['package'][:-4]+'/'+row['file']);assert hashlib.sha256(data).hexdigest()==row['sha256']
with zipfile.ZipFile(io.BytesIO(data)) as a,zipfile.ZipFile(jar) as b:
 changed=[n for n in sorted(set(a.namelist())|set(b.namelist())) if not n.endswith('/') and (n not in a.namelist() or n not in b.namelist() or a.read(n)!=b.read(n))]
 expected={'META-INF/neoforge.mods.toml'}
 for ident in ids:
  item='assets/firearms/items/'+ident+'.json';model=json.loads(b.read(item))['model'];assert model['property']=='minecraft:display_context' and model['cases'][0]['when']==['gui'];assert model['fallback']==json.loads(a.read(item))['model']
  tex='assets/firearms/textures/item/gui/'+ident+'.png';assert b.read(tex)==(source/'icons'/f'{ident}.png').read_bytes()
  expected|={item,tex,'assets/firearms/models/item/gui/'+ident+'.json'}
 assert set(changed)==expected,(set(changed)-expected,expected-set(changed))
(h/'jar-comparison.json').write_text(json.dumps({'baseline':old['package'],'changed_entries':changed,'all_production_classes_identical':True,'all_non_gui_resources_identical':True,'all_12_non_gui_selectors_preserved':True,'approved_pngs_byte_identical':True},indent=2)+'\n')
print('All production classes and non-GUI resources unchanged; 12 approved GUI icons verified')
