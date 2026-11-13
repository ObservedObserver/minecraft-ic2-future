"""Copy only the normally closed old-JAR fixture into the isolated local12 instance."""
from pathlib import Path
import json,os,shutil
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent;BASE=ROOT/'.local/carbine-local12'
assert (HERE/'baseline-saved-state.json').exists()
try:os.kill(int((BASE/'pid-before.txt').read_text()),0)
except ProcessLookupError:pass
else:raise SystemExit('Old verification JVM is still running; wait for normal exit')
log=Path((BASE/'latest-log-before.txt').read_text());text=log.read_text();assert 'Saving worlds' in text and 'Stopping!' in text
shutil.copy2(log,HERE/'baseline-client-log.txt');run=BASE/'after';run.mkdir(exist_ok=True)
assert not (run/'saves').exists(),'Refuse to replace an already-used upgrade instance'
shutil.copytree(BASE/'before/saves',run/'saves');shutil.copy2(BASE/'before/freeze-caliber-fixture',run/'freeze-caliber-fixture')
print('Fresh local12 instance now contains the exact closed local11 fixture')
