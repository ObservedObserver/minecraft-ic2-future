"""GUI-only approved v2 art; preserve all held/world model selectors. Idempotent."""
from pathlib import Path
import json,sys
SOURCE=Path(__file__).resolve().parent/'inventory-icons'
ROOT=SOURCE.parents[1]/'src/main/resources'
def documents(root):
 for row in json.loads((SOURCE/'manifest.json').read_text()):
  name=row['id'];item='assets/firearms/items/'+name+'.json'
  previous=json.loads((root/item).read_text());fallback=previous['model']
  if fallback.get('property')=='minecraft:display_context':
   assert fallback['cases'][0]['when']==['gui'],name
   fallback=fallback['fallback']
  model={'type':'minecraft:select','property':'minecraft:display_context','cases':[{'when':['gui'],'model':{'type':'minecraft:model','model':'firearms:item/gui/'+name}}],'fallback':fallback}
  previous['model']=model
  yield item,previous
  yield 'assets/firearms/models/item/gui/'+name+'.json',{'parent':'minecraft:item/generated','gui_light':'front','textures':{'layer0':'firearms:item/gui/'+name}}
def generate(root,save):
 for name,data in documents(root):save(name,data)
 for row in json.loads((SOURCE/'manifest.json').read_text()):
  p=root/'assets/firearms/textures/item/gui'/Path(row['png']).name;p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes((SOURCE/row['png']).read_bytes())
def check():
 for name,data in documents(ROOT):assert json.loads((ROOT/name).read_text())==data,name
 for row in json.loads((SOURCE/'manifest.json').read_text()):assert (ROOT/'assets/firearms/textures/item/gui'/Path(row['png']).name).read_bytes()==(SOURCE/row['png']).read_bytes(),row['id']
 print('12 GUI icons and held-model fallbacks verified')
if __name__=='__main__':
 if len(sys.argv)>1 and sys.argv[1]=='check':check()
 else:
  def save(name,data):
   p=ROOT/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n')
  generate(ROOT,save);check()
