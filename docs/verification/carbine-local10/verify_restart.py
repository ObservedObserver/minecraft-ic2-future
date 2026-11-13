from pathlib import Path
import json,time
import client
HERE=Path(__file__).resolve().parent
for _ in range(260):
 if (client.RUN/'ready.json').exists():break
 time.sleep(.25)
else:raise TimeoutError('fresh client ready')
saved=json.loads((HERE/'client-results.json').read_text())['saved_player'];actual=client.state('server')
for field in ['rounds','ammo','magazines','wear','inserted']:assert saved[field]==actual[field],(saved,actual)
assert actual['rounds']>0 and actual['ammo']+actual['rounds']==64
(HERE/'restart-results.json').write_text(json.dumps({'player':actual,'verified':'fresh JVM, normally saved loaded magazine retained'},indent=2)+'\n')
print('Fresh JVM retained loaded magazine and remaining ammunition')
