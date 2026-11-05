from pathlib import Path
import sys,time
run=Path(__file__).resolve().parents[3]/'.local/tbm-dev/client'
command=' '.join(sys.argv[1:]);(run/'request.txt').write_text(command)
for i in range(100):
 if (run/'done.txt').exists() and (run/'done.txt').read_text()==command:print('done',command);break
 if (run/'error.txt').exists():print('probe error:',(run/'error.txt').read_text())
 time.sleep(.1)
else:raise SystemExit('probe timeout')
