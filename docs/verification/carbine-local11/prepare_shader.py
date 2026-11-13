"""Copy only an already-local shader pack into this disposable test instance."""
from pathlib import Path
import hashlib,json,shutil
import client
HERE=Path(__file__).resolve().parent
candidates=list((client.ROOT/'.local').glob('*/client/shaderpacks/ComplementaryReimagined_r5.9.3.zip'))
if not candidates:raise SystemExit('No existing local Complementary pack; no network download attempted')
source=candidates[0];target=client.RUN/'shaderpacks'/source.name;target.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(source,target)
(HERE/'shader-source.json').write_text(json.dumps({'local_source':str(source.relative_to(client.ROOT)),'file':target.name,'sha256':hashlib.sha256(target.read_bytes()).hexdigest(),'network_download':False},indent=2)+'\n')
print(target)
