"""Static crop-weight audit, not a Minecraft runtime test.

Run from any directory. Model: empty crossing base, light 15, all admitted
parents of one species. Excludes red wheat via its light gate. Stage-zero
canGrow gates were manually reviewed for this source revision.
"""
from pathlib import Path
import json
import re
import subprocess

ROOT = Path(__file__).resolve().parents[3]
BASE = ROOT / 'mods/ic2/src/main/java/ic2/core/crop'
source = (BASE / 'Ic2Crops.java').read_text()
old = subprocess.check_output(
    ['git', 'show', 'd6610cd853050c5ab79e1bd523ffe38779f56673^:mods/ic2/src/main/java/ic2/core/crop/Ic2Crops.java'],
    cwd=ROOT, text=True)

def registered(s):
    body = s.split('public static void registerCrops() {', 1)[1].split('public static void registerBaseSeeds()', 1)[0]
    return set(re.findall(r'registerCrop\((\w+)\)', body))

def numbers(s):
    return list(map(int, re.search(r'new CropProperties\(([^)]+)\)', s).group(1).split(',')))

def attributes(s):
    m = re.search(r'(?:return|setAttributes\()\s*new String\[\]\s*\{([^}]+)\}', s)
    if not m:
        m = re.search(r'new String\[\]\s*\{([^}]+)\}', s)
    assert m, s
    return re.findall(r'"([^"]+)"', m.group(1))

cards = {}
for name, init in re.findall(r'public static CropCard (\w+)\s*=\s*(.*?);', source, re.S):
    if 'GenericCropCard.create' in init:
        props, tags = numbers(init), attributes(init)
    else:
        cls = re.search(r'new (\w+)\(', init).group(1)
        code = (BASE / 'cropcard' / (cls + '.java')).read_text()
        prop_code = (BASE / 'cropcard/CropBaseSapling.java').read_text() if cls == 'CropNetherFungus' else code
        props = numbers(prop_code)
        if cls == 'CropPlant':
            tags = re.findall(r'"([^"]+)"', init)
        elif 'new String[]' in init:
            tags = attributes(init)
        else:
            tags = attributes(code)
    cards[name] = {'properties': props, 'attributes': tags}
weed = (BASE / 'cropcard/CropWeed.java').read_text()
cards['weed'] = {'properties': numbers(weed), 'attributes': attributes(weed)}
current, previous = registered(source), registered(old)
assert set(cards) == current
assert previous <= current
added = current - previous
assert len(added) == 19

def weight(target, parent):
    if target == parent:
        return 500
    t, p = cards[target], cards[parent]
    value = sum(2-abs(a-b) for a,b in zip(t['properties'][1:],p['properties'][1:]))
    value += sum(5 for a in t['attributes'] for b in p['attributes'] if a.lower() == b.lower())
    diff = t['properties'][0]-p['properties'][0]
    if diff > 1:
        value -= 2*diff
    if diff < -3:
        value -= -diff
    return max(value, 0)

cases = []
for parent, target in [('cropReed','cropStickyReed'), ('cropYellowFlower','cropBlackFlower'), ('cropOakSapling','cropBirchSapling')]:
    before = sum(weight(c,parent) for c in previous if c != 'cropRedWheat')
    after = sum(weight(c,parent) for c in current if c != 'cropRedWheat')
    w = weight(target,parent)
    cases.append({'parent':parent, 'target':target, 'target_weight':w,
                  'before_total_weight':before, 'after_total_weight':after,
                  'before_conditional_percent':100*w/before,
                  'after_conditional_percent':100*w/after,
                  'relative_probability_decrease_percent':100*(1-before/after),
                  'added_weights': {c:weight(c,parent) for c in sorted(added)}})
pairs = [('cropYellowFlower','cropGoldenDandelion'),('cropReed','cropBamboo'),
         ('cropOakSapling','cropCrimsonFungus'),('cropBamboo','cropSweetBerries'),
         ('cropSweetBerries','cropGoldenDandelion')]
result = {'model':'Static source weights; light 15; empty center; conditional on admitted same-species parents. Not runtime frequencies.',
          'baseline_commit':subprocess.check_output(['git','rev-parse','HEAD'],cwd=ROOT,text=True).strip(),
          'previous_count_including_weed':len(previous), 'current_count_including_weed':len(current),
          'added_cards':{c:cards[c] for c in sorted(added)}, 'cases':cases,
          'example_weights':[{'parent':p,'target':t,'weight':weight(t,p)} for p,t in pairs]}
print(json.dumps(result,ensure_ascii=False,indent=2))
