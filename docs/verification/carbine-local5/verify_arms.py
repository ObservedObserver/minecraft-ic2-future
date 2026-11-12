"""Observe vanilla arm hooks/geometry/skin during actual native keyboard actions."""
import json,time
from pathlib import Path
import client
from PIL import Image
HERE=Path(__file__).resolve().parent
results=[]
def arms():return json.loads((client.RUN/'arms.json').read_text())
def capture(name,width=None,left_sleeve=True,right_sleeve=True):
    time.sleep(.55)
    state=arms()
    if width is not None:
        assert set(state)=={'LEFT','RIGHT'},state
        assert all(x['width']==width for x in state.values()),state
        assert state['LEFT']['sleeve']==left_sleeve and state['RIGHT']['sleeve']==right_sleeve,state
    results.append({'name':name,'arms':state,'client':client.state(),'server':client.state('server')})
    (HERE/'arms-client-results.json').write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n')
    started=time.time_ns();client.command('shot '+name)
    path=client.RUN/'screenshots'/(name+'.png')
    for _ in range(80):
        if path.exists() and path.stat().st_mtime_ns>=started:
            try:
                with Image.open(path) as ready_image:ready_image.verify()
                break
            except (OSError,ValueError):pass
        time.sleep(.05)
    if name.startswith('asymmetric') or name in ['canceled-native-hooks','invisible']:
        with Image.open(path) as im:
            colors=im.convert('RGB').crop((0,im.height//2,im.width,im.height-60)).getcolors(1000000)
        counts={key:0 for key in ['red','green','blue','yellow']}
        for n,(r,g,b) in colors:
            if r>90 and r>g*1.7 and r>b*1.7:counts['red']+=n
            if g>70 and g>r*1.5 and g>b*1.4:counts['green']+=n
            if b>90 and b>r*1.7 and b>g*1.25:counts['blue']+=n
            if r>90 and g>70 and min(r,g)>b*2:counts['yellow']+=n
        results[-1]['skin_color_pixels']=counts
        (HERE/'arms-client-results.json').write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n')
        expected={'blue','green'} if name in ['asymmetric-right','asymmetric-left'] else {'red','yellow'} if name.startswith('asymmetric') else set()
        for color,count in counts.items():assert (count>5000 if color in expected else count<5000),(name,color,count,expected)

for _ in range(120):
    if (client.RUN/'ready.json').exists():break
    time.sleep(.25)
client.command('hold fire 0');client.command('hold aim 0');client.command('setup');client.command('skin wide');client.command('sleeves 1 1');client.command('right')
client.command('record wide-reload 70');client.command('reload');time.sleep(3.9)
assert client.state('server')['rounds']==30
capture('wide-hip',4);client.command('hold aim 1');capture('wide-ads',4);client.command('hold aim 0')
client.command('hold fire 1');time.sleep(.45);client.command('hold fire 0');time.sleep(.4)
old=client.state('server')['rounds'];assert 25<=old<=28
client.command('record tactical-reload 55');client.command('reload');time.sleep(2.9)
assert client.state('server')['rounds']==30 and old in client.state('server')['magazines']
capture('wide-tactical-finished',4)
client.command('skin slim');capture('slim-hip',3);client.command('hold aim 1');capture('slim-ads',3);client.command('hold aim 0')
client.command('left');capture('slim-left',3);assert client.state()['hand']=='LEFT'
client.command('skin test_wide');client.command('right');client.command('sleeves 0 1');capture('asymmetric-right',4,False,True)
client.command('left');capture('asymmetric-left',4,False,True)
client.command('sleeves 1 0');capture('asymmetric-sleeves',4,True,False)
client.command('skin test_slim');capture('asymmetric-slim',3,True,False)
client.command('cancelarms 1');capture('canceled-native-hooks',3,True,False);assert all(v['canceled'] for v in arms().values());client.command('cancelarms 0')
client.command('invisible 1');time.sleep(.5);client.command('cleararms');time.sleep(.6);assert arms()=={},arms();capture('invisible')
client.command('invisible 0');client.command('skin wide');client.command('sleeves 1 1');client.command('right');capture('final-wide',4)
client.command('skin native');client.command('save');time.sleep(.4)
(HERE/'saved-state.json').write_text(json.dumps(client.state('server'),indent=2)+'\n')
(client.RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()));print('Native arm, skin, sleeve, handedness, invisibility, cancellation and reload checks passed')
