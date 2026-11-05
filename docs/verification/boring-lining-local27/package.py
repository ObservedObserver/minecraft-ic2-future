"""Package local27 while preserving the other ten delivered JARs and licenses."""
from pathlib import Path
import hashlib,json,subprocess,zipfile
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
RELEASE=ROOT/'.local/releases';BASE=ROOT/'.local/boring-lining'
OLD=json.loads((ROOT/'pack/history/mods-recipebook-local26.lock.json').read_text())
NEW=json.loads(json.dumps(OLD));NAME='Minecraft26.3-Mods-Boring-local27'
jar=ROOT/'mods/ic2/build/libs/ic2-neoforge-26.3.0-local.27.jar'
hashof=lambda data:hashlib.sha256(data).hexdigest()
NEW.update(package=NAME+'.zip',release_date='2026-11-05',
           source_commit=subprocess.check_output(['git','rev-parse','HEAD'],cwd=ROOT,text=True).strip(),
           scope='Complete eleven-mod copy-JAR bundle; IC2 local27 unrestricted suitable lining blocks, durable shields, carbon 7x7 shield, continuous travel and three speed gears; other ten JARs unchanged.')
NEW.pop('package_bytes',None);NEW.pop('package_sha256',None)
NEW['source_versions']['ic2']='26.3.0-local.27'
for row in NEW['mods']:
    if '/ic2-'in row['file']:row.update(file='mods/'+jar.name,bytes=jar.stat().st_size,sha256=hashof(jar.read_bytes()))
files={}
with zipfile.ZipFile(RELEASE/OLD['package'])as bundle:
    for name in bundle.namelist():
        rel=name.split('/',1)[1]
        if not rel or name.endswith('/')or rel.startswith('mods/ic2-')or rel in ['SHA256SUMS.txt','mods-manifest.json','安装说明.txt','盾构机使用说明.md']:continue
        files[rel]=bundle.read(name)
files['mods/'+jar.name]=jar.read_bytes()
files['盾构机使用说明.md']=(HERE/'使用说明.md').read_bytes()
if '配方书修复说明.md'in files:files['配方书修复说明.md']='local27 完整保留以下 local26 配方书修复，并新增 7×7 盾头的发现条件。\n\n'.encode()+files['配方书修复说明.md']
files['安装说明.txt']='''Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25

退出游戏，移出同模组旧版 JAR，将 mods 内全部 11 个 JAR 复制到游戏实例 mods 文件夹。
不需要 CMD、PowerShell、附加数据包或配置。保留原存档，光影单独管理。

本包升级 IC2 至 local27：管壁开放适用完整建材、四种盾头递增耐久、新7×7碳纤维盾头、平滑行走与三档速度。
7×7 配方为周围8碳板、中间1个5×5盾头。装配界面可换档，越快每步耗电与每块磨损越高。
右击驾驶，W前进、S倒车、F8停车装配、F5切第三人称。途中转向或换头须先完成当前一格或退回原位。
耐久耗尽像工具一样损坏消失，停机换新盾头；旧存档盾头按新默认满耐久加载。
其他十个JAR与local26包字节相同，保留配方书和此前累计修复。详情见盾构机使用说明.md。
'''.encode()
files['mods-manifest.json']=(json.dumps(NEW,ensure_ascii=False,indent=2)+'\n').encode()
files['SHA256SUMS.txt']=''.join(hashof(data)+'  '+name+'\n'for name,data in sorted(files.items())).encode()
path=RELEASE/(NAME+'.zip');assert not path.exists(),path
with zipfile.ZipFile(path,'w',zipfile.ZIP_DEFLATED,compresslevel=9)as bundle:
    for name,data in sorted(files.items()):bundle.writestr(NAME+'/'+name,data)
NEW.update(package_bytes=path.stat().st_size,package_sha256=hashof(path.read_bytes()))
clean=BASE/'干净复制验收/mods';clean.mkdir(parents=True,exist_ok=True)
with zipfile.ZipFile(path)as bundle:
    assert bundle.testzip()is None
    for row in NEW['mods']:
        data=bundle.read(NAME+'/'+row['file']);assert hashof(data)==row['sha256']
        (clean/Path(row['file']).name).write_bytes(data)
        assert data==(BASE/'client'/row['file']).read_bytes()
assert len(list(clean.glob('*.jar')))==11
unchanged=[r for r in NEW['mods']if '/ic2-'not in r['file']]
assert len(unchanged)==10 and all(any(r==old for old in OLD['mods'])for r in unchanged)
(ROOT/'pack/mods.lock.json').write_text(json.dumps(NEW,ensure_ascii=False,indent=2)+'\n')
(RELEASE/(NAME+'.zip.sha256')).write_text(NEW['package_sha256']+'  '+NAME+'.zip\n')
(HERE/'release.json').write_text(json.dumps({'package':NEW['package'],'bytes':NEW['package_bytes'],
    'sha256':NEW['package_sha256'],'source_commit':NEW['source_commit'],'mods':NEW['mods'],
    'other_ten_jars_byte_identical':True,'clean_install_mod_count':11,'client_jars_identical':True,
    'windows_native_tested':False},ensure_ascii=False,indent=2)+'\n')
print(path);print(NEW['package_sha256'])
