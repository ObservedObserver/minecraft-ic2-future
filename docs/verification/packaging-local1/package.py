from pathlib import Path
import hashlib,json,shutil,zipfile,subprocess
root=Path(__file__).resolve().parents[3]
base=root/'.local/packaging-local1'
name='Minecraft26.3-Full-Packaging-local1'
stage=base/name
source=root/'.local/releases/Minecraft26.3-Full-local24.zip'
with zipfile.ZipFile(source) as z:
    for n in z.namelist():
        if n.endswith('/'):continue
        rel=Path(*Path(n).parts[1:]);target=stage/rel;target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(z.read(n))
jar=root/'mods/packaging/build/libs/packaging-neoforge-26.3.0-local.1.jar'
shutil.copy2(jar,stage/'mods'/jar.name)
shutil.copy2(root/'tools/Install-Modpack.ps1',stage/'Install-Modpack.ps1')
manifest=json.loads((stage/'mods-manifest.json').read_text())
manifest['package']=name+'.zip';manifest['mod_count']=11
manifest['source_versions']['packaging']='26.3.0-local.1'
manifest['source_commit']=subprocess.check_output(['git','rev-parse','HEAD'],cwd=root,text=True).strip()
manifest['release_date']='2026-11-04'
manifest['scope']='Complete eleven-mod client pack: local24 base plus single-use wooden/iron cargo crates; unified Windows installer and ore glow.'
manifest['packaging']={'version':'26.3.0-local.1','source':'mods/packaging','build':'original independent NeoForge module; optional IC2 portable-storage nesting guard'}
manifest.pop('package_sha256',None);manifest.pop('package_bytes',None)
manifest['mods'].append({'file':'mods/'+jar.name,'bytes':jar.stat().st_size,'sha256':hashlib.sha256(jar.read_bytes()).hexdigest()})
(stage/'mods-manifest.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n')
(stage/'打包模组说明.md').write_text('# 打包模组 local1\n\n在完整 local24 十模组基础上加入打包模组，共十一个模组。木箱 8 组，铁箱 16 组。\n\n普通箱子周围放 4 铁粒制作空木箱；空木箱周围放 8 铁锭升级空铁箱。手持空箱右击空气，点击背包物品，选择数量后封箱。已封箱右击空气查看并全部拆出，外壳消耗；背包放不下则原箱保持。右击方块可放置，正常挖掉保留整箱。只能打包同种且组件相同的可堆叠物品，不接受可携带容器或箱套箱。\n\n正面为大标签，物品显示比例与原版物品展示框一致。\n\nWindows 解压后双击“安装整合包.cmd”，选择游戏实例，统一安装 11 个模组与矿石光影适配。请先退出游戏。\n')
intro=stage/'安装说明.md'
s=intro.read_text();s=s.replace('十模组','十一模组').replace('十个模组','十一个模组');intro.write_text(s+'\n本包在 local24 基础上增加打包模组 local1，使用方法见《打包模组说明.md》。\n')
(stage/'licenses/Packaging-NOTICE.txt').write_text('Cargo Packaging local1\nOriginal work for minecraft26-modpack. All rights reserved.\nConcept illustrations, verification probes and game worlds are not included.\n')
files=sorted(p for p in stage.rglob('*') if p.is_file() and p.name!='SHA256SUMS.txt')
(stage/'SHA256SUMS.txt').write_text(''.join(f'{hashlib.sha256(p.read_bytes()).hexdigest()}  {p.relative_to(stage).as_posix()}\n' for p in files))
out=root/'.local/releases'/f'{name}.zip'
with zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
    for p in sorted(stage.rglob('*')):
        if p.is_file():z.write(p,Path(name)/p.relative_to(stage))
lock={**manifest,'package_sha256':hashlib.sha256(out.read_bytes()).hexdigest(),'package_bytes':out.stat().st_size}
(base/'candidate-lock.json').write_text(json.dumps(lock,ensure_ascii=False,indent=2)+'\n')
print(out,lock['package_bytes'],lock['package_sha256'])
