"""Assemble the ten-mod delivery from the prior pack and verified local artifacts."""
from pathlib import Path
import hashlib
import json
import shutil
import zipfile

ROOT = Path(__file__).resolve().parents[3]
REPORT = Path(__file__).resolve().parent
BASE = ROOT / ".local/pack-local23"
NAME = "Minecraft26.3-Full-local23"


def sha(data):
    return hashlib.sha256(data).hexdigest()


def main():
    old = json.loads((ROOT / "pack/mods.lock.json").read_text())
    assert old["package"] == "Minecraft26.3-IC2local21-TFlocal6-Iris.zip"
    archive = ROOT / ".local/releases" / old["package"]
    assert sha(archive.read_bytes()) == old["package_sha256"]
    stage = BASE / NAME
    stage.mkdir(parents=True, exist_ok=False)
    changed = {
        "ic2-neoforge-26.3.0-local.21.jar": (
            ROOT / ".local/releases/ic2-neoforge-26.3.0-local.23.jar",
            "b0bf96a3a3fff659b9bd717e8937c772832127bc01f6107caa4a1258cf9d9601",
        ),
        "tea-craft-neoforge-26.3-1.4.19.jar": (
            ROOT / ".local/releases/teacraft-harvest-local1/tea-craft-neoforge-26.3-1.4.19-local.1.jar",
            "087d2c30608cc9f0622808ea006fe3de44a6f4b569ed9300ac0341c3ce8ed510",
        ),
    }
    manifest = json.loads(json.dumps(old))
    manifest.pop("package_sha256", None)
    manifest.update(
        package=NAME + ".zip",
        source_versions={"ic2": "26.3.0-local.23", "twilightforest": "4.9-local.6", "teacraft": "1.4.19-local.1"},
        source_commit="38af3e24",
        release_date="2026-11-03",
        scope="Complete ten-mod client pack including all accepted IC2 and TeaCraft updates; LAN delivery.",
    )
    manifest["teacraft"].update(version="1.4.19-local.1", build="locally maintained mature-bush native interaction fix; original non-commercial license retained")
    manifest["shader"]["local_ore_glow_installer"] = "Install-IC2OreGlow.ps1"
    with zipfile.ZipFile(archive) as source:
        for name in source.namelist():
            rel = Path(*Path(name).parts[1:])
            if name.endswith("/") or not (rel.parts[0] in {"licenses", "TeaCraft整合"} or rel.name.startswith("Xaero-")):
                continue
            target = stage / rel
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(source.read(name))
        for mod in manifest["mods"]:
            previous = mod["file"]
            filename = Path(previous).name
            if filename in changed:
                path, expected = changed[filename]
                data = path.read_bytes()
                assert sha(data) == expected
                mod.update(file="mods/" + path.name, bytes=len(data), sha256=expected)
            else:
                entries = [name for name in source.namelist() if name.endswith("/" + previous)]
                assert len(entries) == 1
                data = source.read(entries[0])
                assert sha(data) == mod["sha256"] and len(data) == mod["bytes"]
            target = stage / mod["file"]
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(data)
            with zipfile.ZipFile(target) as jar:
                assert jar.testzip() is None
                assert not any(n.startswith(("rainverification/", "packverification/", "teaverification/", "com/heishandashu/teacraft/test/")) for n in jar.namelist())
    shutil.copyfile(REPORT / "安装说明.md", stage / "安装说明.md")
    shutil.copyfile(ROOT / "tools/Install-IC2OreGlow.ps1", stage / "Install-IC2OreGlow.ps1")
    shutil.copyfile(ROOT / "docs/verification/ic2-ore-glow-release/安装说明.md", stage / "光影与矿石发光说明.md")
    shutil.copyfile(ROOT / "docs/verification/ic2-ore-glow-release/ore-ids.txt", stage / "ore-ids.txt")
    shutil.copyfile(ROOT / "mods/teacraft/LICENSE", stage / "TeaCraft整合/TeaCraft-LICENSE")
    (stage / "TeaCraft整合/本地维护说明.md").write_text(
        "# 茶工艺 1.4.19-local.1\n\n修改自 heiheids/tea-craft，原作者 bilibili 黑山大叔，"
        "原仓库 https://github.com/heiheids/tea-craft ，不代表原作者背书。原非商业许可见 TeaCraft-LICENSE。\n\n"
        "本地维护版修复成熟茶树空手右键无法采叶，剪刀分枝、成熟时间、采叶数量、配方和存档 ID 保持原规则。"
        "本完整包已包含修复，不需要另装补丁。\n\n"
        "随包原文档有两处历史说明偏差：茶苗实际可用任意鲜茶叶 1 片加泥土 1 个合成；"
        "保温篝火加成实际检查篝火方块，不要求点燃。以上是当前版本源码与产物核查结果。\n"
    )
    (stage / "mods-manifest.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n")
    files = sorted(p for p in stage.rglob("*") if p.is_file())
    (stage / "SHA256SUMS.txt").write_text("".join(sha(p.read_bytes()) + "  " + p.relative_to(stage).as_posix() + "\n" for p in files))
    output = ROOT / ".local/releases" / (NAME + ".zip")
    assert not output.exists()
    with zipfile.ZipFile(output, "w", zipfile.ZIP_DEFLATED, compresslevel=6) as bundle:
        for path in sorted(stage.rglob("*")):
            if path.is_file():
                bundle.write(path, NAME + "/" + path.relative_to(stage).as_posix())
    with zipfile.ZipFile(output) as bundle:
        assert bundle.testzip() is None
        jars = [name for name in bundle.namelist() if "/mods/" in name and name.endswith(".jar")]
        assert len(jars) == len(manifest["mods"]) == 10
        assert not any("/shaderpacks/" in name or "/saves/" in name for name in bundle.namelist())
        for line in (stage / "SHA256SUMS.txt").read_text().splitlines():
            digest, rel = line.split("  ", 1)
            assert sha(bundle.read(NAME + "/" + rel)) == digest
    digest = sha(output.read_bytes())
    output.with_suffix(".zip.sha256").write_text(digest + "  " + output.name + "\n")
    manifest["package_sha256"] = digest
    (BASE / "candidate-lock.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n")
    (REPORT / "artifact.json").write_text(json.dumps({"package": output.name, "bytes": output.stat().st_size, "sha256": digest, "mods": manifest["mods"], "shader": manifest["shader"]}, ensure_ascii=False, indent=2) + "\n")
    print(output.name, output.stat().st_size, digest)


if __name__ == "__main__":
    main()
