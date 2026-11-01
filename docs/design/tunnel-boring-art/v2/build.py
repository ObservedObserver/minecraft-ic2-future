"""Build the offline HTML concept dossier; no third-party dependencies."""
from pathlib import Path
from collections import Counter
import base64
import html
import json
import re

ROOT = Path(__file__).resolve().parent
REPO = ROOT.parents[3]
data = json.loads((ROOT / 'recipes.json').read_text())
registry = (REPO / 'mods/ic2/src/main/java/ic2/core/ref/Ic2Items.java').read_text()
registered = set(re.findall(r'register\(\s*"([^"]+)"', registry))
for name, item in data['materials'].values():
    if item.startswith('ic2:'):
        assert item.split(':', 1)[1] in registered, (name, item)

cards = []
for i, recipe in enumerate(data['recipes'], 1):
    assert len(recipe['pattern']) == 3 and all(len(row) == 3 for row in recipe['pattern'])
    counts = Counter(''.join(recipe['pattern']).replace(' ', ''))
    assert set(counts) <= data['materials'].keys()
    cells = []
    for key in ''.join(recipe['pattern']):
        if key == ' ':
            cells.append('<div class="ingredient empty"></div>')
        else:
            name, item = data['materials'][key]
            cells.append(f'<div class="ingredient" title="{html.escape(item)}"><span>{html.escape(name)}</span></div>')
    tally = ' · '.join(f'{html.escape(data["materials"][key][0])} ×{n}' for key, n in counts.items())
    cards.append(f'''<article class="recipe-card" id="recipe-{recipe['id']}">
      <div class="recipe-heading"><span class="mono">R{i:02}</span><span class="tag">{recipe['stage']}</span></div>
      <h3>{recipe['name']}</h3><div class="craft"><div class="craft-grid" aria-label="{recipe['name']}三乘三配方">{''.join(cells)}</div><div class="craft-output"><span aria-hidden="true">→</span><strong>×1</strong></div></div>
      <p class="tally">{tally}</p><p>{recipe['desc']}</p></article>''')

template = (ROOT / 'source.html').read_text()
template = template.replace('@@RECIPES@@', '\n'.join(cards))
for token, filename in [('MACHINE', 'machine-concept.jpg'), ('MODULES', 'module-shells-v2-1.jpg')]:
    encoded = base64.b64encode((ROOT / 'assets' / filename).read_bytes()).decode()
    template = template.replace('@@' + token + '@@', 'data:image/jpeg;base64,' + encoded)
assert not re.search(r'@@[A-Z]+@@', template)
(ROOT / 'index.html').write_text(template)
print(f'Built index.html: {len(template.encode()):,} bytes; {len(cards)} recipe proposals; IC2 ingredient IDs verified.')
