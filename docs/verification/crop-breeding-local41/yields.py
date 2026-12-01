"""Compile an independent test mod and exercise the candidate JAR in a native GameTest server."""
import argparse
import csv
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
from xml.etree import ElementTree
from zipfile import ZipFile

parser = argparse.ArgumentParser()
for arg in ("jar", "runtime", "jdk", "out"):
    parser.add_argument(arg, type=Path)
parser.add_argument("--plots")
parser.add_argument("--rounds", type=int, default=3600)
a = parser.parse_args()
out = a.out.resolve()
out.mkdir(parents=True, exist_ok=True)
run = Path(tempfile.mkdtemp(dir=out, prefix="server-"))
mods = run / "mods"
mods.mkdir()
shutil.copy(a.jar, mods)
classes = run / "classes"
classes.mkdir()
cp = [p for p in json.loads(a.runtime.read_text())["classpath"]
      if p.endswith(".jar") and not Path(p).name.startswith("ic2-neoforge-")]
jdk = a.jdk.resolve() / "bin"
subprocess.run([jdk / "javac", "-proc:none", "-cp", os.pathsep.join(cp + [str(mods / a.jar.name)]),
                "-d", classes, Path(__file__).with_name("GardenYieldAudit.java")], check=True)
with ZipFile(mods / "garden_audit.jar", "w") as jar:
    for p in classes.rglob("*.class"):
        jar.write(p, p.relative_to(classes))
    jar.writestr("META-INF/neoforge.mods.toml", 'modLoader="javafml"\nloaderVersion="[1,)"\nlicense="MIT"\n'
                 '[[mods]]\nmodId="garden_audit"\nversion="1"\ndisplayName="Field yield audit"\n')
args = ["-Daudit.plots=" + a.plots] if a.plots else []
with (out / "server.log").open("w") as log:
    result = subprocess.run([jdk / "java", "--enable-native-access=ALL-UNNAMED", "--add-opens",
        "java.base/java.lang.invoke=ALL-UNNAMED", "-Xmx2300M", *args, f"-Daudit.rounds={a.rounds}",
        "-cp", os.pathsep.join(cp), "net.neoforged.fml.startup.GameTestServer",
        "--tests", "garden_audit:*", "--report", out / "result.xml"], cwd=run, stdout=log, stderr=subprocess.STDOUT)
rows = [json.loads(s.split("GARDEN_YIELD ",1)[1]) for s in (out/"server.log").read_text().splitlines()
        if "GARDEN_YIELD {" in s]
if result.returncode:
    raise SystemExit(result.returncode)
cases = ElementTree.parse(out / "result.xml").findall(".//testcase")
assert len(cases) == 1 and cases[0].get("name") == "garden_audit:fields"
assert not cases[0].findall("failure") and rows
if not a.plots and a.rounds == 3600:
    assert len({row["plot"] for row in rows}) == 20
    assert len(rows) == 488
    latest = [row for row in rows if row["ticks"] == a.rounds * 256]
    assert min(row["minCycles"] for row in latest) >= 10
    for row in latest:
        if row["plot"].startswith("coral_"):
            assert set(row["items"]) == {"minecraft:" + row["crop"]}
    for machine in (False, True):
        for gain in (1, 31):
            fruit = {r["plot"]:r["items"]["minecraft:chorus_fruit"] for r in latest
                     if r["gain"] == gain and r["machine"] == machine and r["plot"] in ("bell_chorus", "chorus_flower")}
            assert .85 <= fruit["bell_chorus"] / fruit["chorus_flower"] <= 1.15
    assert all("ic2:crop_seed_bag" not in row["items"] for row in latest)
with (out / "yields.csv").open("w", newline="") as f:
    writer = csv.writer(f, lineterminator="\n")
    writer.writerow(["plot", "crop", "harvest", "gain_setting", "ticks", "plants", "min_cycles", "total_cycles", "item", "count"])
    for row in rows:
        for item, count in sorted(row["items"].items()):
            writer.writerow([row["plot"], row["crop"], "machine" if row["machine"] else "manual",
                             row["gain"], row["ticks"], row["plants"], row["minCycles"], row["cycles"], item, count])
print(len(rows), "field observations", hashlib.sha256((mods / a.jar.name).read_bytes()).hexdigest(), flush=True)
