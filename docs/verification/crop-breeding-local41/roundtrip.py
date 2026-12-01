"""Check a local40 world in three dedicated-server JVMs: create, upgrade, reopen.

--work-parent always gets a fresh server-* child. An existing instance is never reused.
Each server phase writes a JSON result after a clean shutdown. The combined report
is migration.json inside that same child directory.
"""

import argparse
import hashlib
import json
import os
import re
import secrets
import shutil
import socket
import subprocess
import sys
import tempfile
import time
from pathlib import Path
from zipfile import ZipFile

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
sys.path.insert(0, str(HERE.parent / "crop-expansion-local18"))
from server_roundtrip import Rcon

NO_BAG = "leaf_litter"
STORAGE = "ic2_crop_migration:check"


def sha256(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def write_json(path, value):
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n")


def free_port():
    with socket.socket() as listener:
        listener.bind(("127.0.0.1", 0))
        return listener.getsockname()[1]


def crop_stages(jar):
    crops = {}
    with ZipFile(jar) as archive:
        for name in archive.namelist():
            match = re.fullmatch(r"assets/ic2/blockstates/(\w+)_crop\.json", name)
            if match:
                stages = re.findall(r"age=(\d+)", archive.read(name).decode())
                if stages:
                    crops[match[1]] = max(map(int, stages))
    return crops


def check_reply(rcon, command, expected):
    result = rcon.send(command).strip()
    if not result.endswith(f'"{expected}"'):
        raise AssertionError(f"{command}\nServer replied: {result}")


def check_specimen(rcon, crop, max_age, index, install):
    """Use a fixed rack and barrel slot for each specimen across JVM restarts."""
    pos = f"{index % 16} 90 {index // 16}"
    barrel = f"{index // 24} 93 16"
    slot = f"container.{index % 24}"
    age = 1 + index % max_age
    state = f"ic2:{crop}_crop[age={age}]"
    attributes = (
        f'{{cropOwner:"ic2",cropId:"{crop}",currentAge:{age}b,'
        'statGrowth:7b,statGain:11b,statResistance:13b,scanLevel:4b}'
    )
    bag = (
        'ic2:crop_seed_bag[minecraft:custom_data='
        f'{{owner:"ic2",id:"{crop}",growth:7b,gain:11b,resistance:13b,scan:4b}}]'
    )
    if install:
        rcon.send(f"setblock {pos} {state}")
        rcon.send(f"data merge block {pos} {attributes}")
        if crop != NO_BAG:
            rcon.send(f"item replace block {barrel} {slot} with {bag}")
    read_id = f"run data get block {pos} cropId"
    check_reply(rcon, f"execute if block {pos} {state} if data block {pos} {attributes} {read_id}", crop)
    if crop == NO_BAG:
        check_reply(rcon, f"execute unless items block {barrel} {slot} * {read_id}", crop)
    else:
        check_reply(rcon, f"execute if items block {barrel} {slot} {bag} {read_id}", crop)
    return {"id": crop, "age": age, "seed_bag_present": crop != NO_BAG}


def wait_for_rcon(process):
    deadline = time.monotonic() + 200
    while time.monotonic() < deadline:
        if process.poll() is not None:
            raise RuntimeError(f"Server exited during startup with status {process.returncode}")
        try:
            return Rcon()
        except (OSError, EOFError):
            time.sleep(0.5)
    raise TimeoutError("RCON did not open within 200 seconds")


def run_phase(phase, run, mods, command, jar, old, added, token):
    installed = mods / "ic2-neoforge-migration.jar"
    shutil.copyfile(jar, installed)
    digest = sha256(installed)
    password = secrets.token_hex(24)
    game_port = free_port()
    rcon_port = free_port()
    while rcon_port == game_port:
        rcon_port = free_port()
    (run / "server.properties").write_text(
        f"server-ip=127.0.0.1\nserver-port={game_port}\n"
        f"enable-rcon=true\nrcon.port={rcon_port}\nrcon.password={password}\n"
        "online-mode=false\nlevel-type=minecraft:flat\nmax-tick-time=0\n"
        "pause-when-empty-seconds=0\nspawn-protection=0\nview-distance=3\n"
    )
    os.environ.update(CROP_RCON_PORT=str(rcon_port), CROP_RCON_PASSWORD=password)
    env = os.environ.copy()
    for key in ("MOD_CLASSES", "CROP_RCON_PASSWORD", "CROP_RCON_PORT"):
        env.pop(key, None)
    world_file = run / "world" / "level.dat"
    if world_file.exists() != (phase != "old"):
        raise RuntimeError(f"Unexpected world state before {phase}: {world_file}")
    with (run / f"{phase}.log").open("w") as log:
        process = subprocess.Popen(command, cwd=run, env=env, stdout=log, stderr=subprocess.STDOUT)
        rcon = None
        try:
            rcon = wait_for_rcon(process)
            rcon.send("tick freeze")
            rcon.send("forceload add 0 0 31 31")
            if phase == "old":
                rcon.send(f'data modify storage {STORAGE} run set value "{token}"')
                rcon.send("fill 0 88 0 15 88 10 minecraft:end_stone")
                rcon.send("fill 0 89 0 15 89 10 minecraft:farmland[moisture=7]")
                rcon.send("fill 0 93 16 6 93 16 minecraft:barrel")
            check_reply(rcon, f"data get storage {STORAGE} run", token)
            verified_old = [
                check_specimen(rcon, crop, age, i, phase == "old")
                for i, (crop, age) in enumerate(old)
            ]
            verified_new = []
            if phase != "old":
                verified_new = [
                    check_specimen(rcon, crop, age, i, phase == "upgrade")
                    for i, (crop, age) in enumerate(added, start=len(old))
                ]
            rcon.send("save-all flush")
            try:
                rcon.send("stop")
            except EOFError:
                pass
            status = process.wait(timeout=65)
            if status != 0 or not world_file.is_file():
                raise RuntimeError(f"{phase} did not save and exit normally (status {status})")
        finally:
            if rcon is not None:
                rcon.socket.close()
            if process.poll() is None:
                process.terminate()
                try:
                    process.wait(timeout=30)
                except subprocess.TimeoutExpired:
                    process.kill()
                    process.wait()
    specimens = verified_old + verified_new
    result = {
        "phase": phase, "server_pid": process.pid, "server_exit_code": status,
        "jar": jar.name, "jar_sha256": digest, "world_marker": token,
        "legacy_crops": len(verified_old), "new_crops": len(verified_new),
        "seed_bags": sum(row["seed_bag_present"] for row in specimens),
        "specimens": specimens,
    }
    write_json(run / f"{phase}.json", result)
    print(f"{phase}: {len(specimens)} crops, {result['seed_bags']} bags, exit {status}", flush=True)
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--baseline", type=Path, required=True, help="IC2 local40 JAR")
    parser.add_argument("--candidate", type=Path, required=True, help="IC2 local41 JAR")
    parser.add_argument("--runtime", type=Path, required=True, help="NeoForge runtime classpath JSON")
    parser.add_argument("--java", type=Path, required=True, help="Java 25 executable")
    parser.add_argument("--mod-dir", type=Path, help="copy additional production JARs, omitting IC2")
    parser.add_argument("--work-parent", type=Path, default=ROOT / ".local" / "crop-breeding-local41")
    args = parser.parse_args()
    old = crop_stages(args.baseline)
    candidate = crop_stages(args.candidate)
    if len(old) != 86 or not old.items() <= candidate.items():
        raise ValueError("Expected 86 old plants, all with unchanged stage bounds in the candidate")
    added = sorted((key, age) for key, age in candidate.items() if key not in old)
    if len(added) != 54 or NO_BAG not in dict(added):
        raise ValueError("Expected 54 added crops including the bagless leaf collector")
    classpath = [
        str(Path(entry).resolve(strict=True)) for entry in json.loads(args.runtime.read_text())["classpath"]
        if entry.endswith(".jar") and not Path(entry).name.startswith("ic2-neoforge-")
    ]
    command = [
        str(args.java.resolve(strict=True)), "--enable-native-access=ALL-UNNAMED",
        "--add-opens", "java.base/java.lang.invoke=ALL-UNNAMED", "-Xmx2G", "-cp",
        os.pathsep.join(classpath), "net.neoforged.fml.startup.Server", "--nogui",
    ]
    args.work_parent.mkdir(exist_ok=True, parents=True)
    run = Path(tempfile.mkdtemp(dir=args.work_parent, prefix="server-")).resolve()
    print(f"Fresh server directory: {run}", flush=True)
    mods = run / "mods"
    mods.mkdir()
    extra_mods = []
    if args.mod_dir:
        for jar in sorted(args.mod_dir.glob("*.jar")):
            if not jar.name.startswith("ic2-neoforge-"):
                shutil.copyfile(jar, mods / jar.name)
                extra_mods.append(jar.name)
    (run / "eula.txt").write_text("eula=true\n")
    token = secrets.token_hex(12)
    phases = []
    for phase, jar in (("old", args.baseline), ("upgrade", args.candidate), ("reopen", args.candidate)):
        phases.append(run_phase(phase, run, mods, command, jar, sorted(old.items()), added, token))
    report = {
        "baseline_sha256": sha256(args.baseline), "candidate_sha256": sha256(args.candidate),
        "extra_mods": extra_mods, "crop_attributes": {"growth": 7, "gain": 11, "resistance": 13, "scan": 4},
        "phases": phases,
    }
    write_json(run / "migration.json", report)
    print(f"Migration report: {run / 'migration.json'}", flush=True)


if __name__ == "__main__":
    main()
