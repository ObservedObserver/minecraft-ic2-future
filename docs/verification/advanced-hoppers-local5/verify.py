"""Run from the repository after building assemble, gameTestJar and runtimeManifest."""
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
import zipfile

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
BUILD = ROOT / "mods/infrastructure/build"
WORK = ROOT / ".local/hopper-local5"
JAVA = Path(os.environ["JAVA_HOME"]) / "bin"
ADDON = BUILD / "libs/ic2-infrastructure-26.3.0-local.5.jar"
TESTS = BUILD / "test-libs/ic2-infrastructure-26.3.0-local.5-gametest.jar"
BASE_PACK = ROOT / ".local/releases/Minecraft26.3-Mods-Firearms-local30.zip"
CLASSPATH = [p for p in json.loads((BUILD / "runtime.json").read_text())["classpath"]
             if p.endswith(".jar") and not Path(p).name.startswith("ic2-neoforge-")]
VM = ["--enable-native-access=ALL-UNNAMED", "--add-opens", "java.base/java.lang.invoke=ALL-UNNAMED"]
ENV = os.environ.copy()
ENV.pop("MOD_CLASSES", None)


def populate(run, client):
    mods = run / "mods"
    mods.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(BASE_PACK) as bundle:
        for member in bundle.namelist():
            name = Path(member).name
            if "/mods/" not in member or not name.endswith(".jar") or name.startswith("ic2-infrastructure-"):
                continue
            if client or name.startswith("ic2-neoforge-"):
                (mods / name).write_bytes(bundle.read(member))
    shutil.copy2(ADDON, mods / ADDON.name)


def server():
    run = WORK / "server"
    populate(run, False)
    shutil.copy2(TESTS, run / "mods" / TESTS.name)
    for mode in ("all", "advanced", "vanilla"):
        target = "ic2_infrastructure:" + ("*" if mode == "all" else "hopperloadgametest.denseloadedhoppers")
        report = (HERE if mode == "all" else run) / (mode + ".xml")
        log = WORK / (mode + ".log")
        with log.open("w") as stream:
            subprocess.run([str(JAVA / "java"), *VM, "-Xmx2G",
                            "-Dinfrastructure.benchmarkVanilla=" + str(mode == "vanilla").lower(),
                            "-cp", os.pathsep.join(CLASSPATH), "net.neoforged.fml.startup.GameTestServer",
                            "--tests", target, "--report", str(report)], cwd=run, env=ENV,
                           stdout=stream, stderr=subprocess.STDOUT, check=True, timeout=200)
        cases = ET.parse(report).findall(".//testcase")
        assert len(cases) == (137 if mode == "all" else 1) and not any(list(c) for c in cases)
        if mode != "all":
            print(*[line for line in log.read_text().splitlines() if line.startswith("HOPPER_")], sep="\n", flush=True)


def client():
    run = WORK / "client"
    populate(run, True)
    cp = [p.replace("minecraft-patched-26.3.0.83.jar", "minecraft-patched-26.3.0.83-merged.jar")
          for p in CLASSPATH]
    classes = WORK / "probe-classes"
    classes.mkdir(exist_ok=True)
    subprocess.run([str(JAVA / "javac"), "-cp", os.pathsep.join([*cp, str(ADDON)]), "-d",
                    str(classes), str(HERE / "HopperClientProbe.java")], check=True)
    with zipfile.ZipFile(run / "mods/hopper-probe.jar", "w") as jar:
        for path in classes.rglob("*.class"):
            jar.write(path, path.relative_to(classes))
        jar.writestr("META-INF/neoforge.mods.toml",
                     'modLoader="javafml"\nloaderVersion="[4,)"\nlicense="AGPL-3.0-only"\n'
                     '[[mods]]\nmodId="hopper_probe"\nversion="1"\ndisplayName="Hopper verification"\n')
    (run / "config").mkdir(exist_ok=True)
    (run / "config/neoforge-client.toml").write_text("showLoadWarnings = false\n")
    (run / "options.txt").write_text("enableVsync:false\nmaxFps:30\nrenderDistance:4\nsimulationDistance:5\n"
                                    "lang:zh_cn\nonboardAccessibility:false\ntutorialStep:none\n")
    world = f"HopperVerification-{time.time_ns()}"
    args = ["-Dhopper.verificationWorld=" + world, "-Dneoforge.disableBlaze3DValidation=true", "--sun-misc-unsafe-memory-access=allow", *VM,
            "--add-exports", "jdk.naming.dns/com.sun.jndi.dns=java.naming", "-Xmx3G", "-XstartOnFirstThread",
            "-XX:StackShadowPages=32", "-cp", os.pathsep.join(cp), "net.neoforged.fml.startup.Client",
            "--username", "HopperVerifier", "--version", "26.3", "--gameDir", str(run), "--assetsDir",
            str(ROOT / ".cache/gradle/caches/neoformruntime/assets"), "--assetIndex", "34", "--uuid",
            "7c38c386b7a9407f926cc4ab54fe0018", "--accessToken", "0", "--userType", "legacy",
            "--versionType", "release", "--width", "1024", "--height", "700"]
    for phase in ("setup", "restart"):
        for name in ("request.txt", "done.json", "ready.json", "error.json"):
            (run / name).unlink(missing_ok=True)
        with (WORK / ("client-" + phase + ".log")).open("w") as log:
            proc = subprocess.Popen([str(JAVA / "java"), *args], cwd=run, env=ENV, stdout=log, stderr=subprocess.STDOUT)
            def wait(name, value):
                end = time.monotonic() + 150
                while time.monotonic() < end:
                    if (run / "error.json").exists():
                        raise RuntimeError((run / "error.json").read_text())
                    if (run / name).exists():
                        try:
                            if json.loads((run / name).read_text()) == value:
                                return
                        except json.JSONDecodeError:
                            pass
                    if proc.poll() is not None:
                        raise RuntimeError(f"Client exited, see {log.name}")
                    time.sleep(.15)
                raise TimeoutError(name)
            def command(name):
                request = name + " " + str(time.monotonic_ns())
                (run / "request.next").write_text(request)
                (run / "request.next").replace(run / "request.txt")
                wait("done.json", request)
            def snapshot(name):
                command("snapshot")
                s = json.loads((run / "snapshot.json").read_text())
                (HERE / (name + ".json")).write_text(json.dumps(s, indent=2) + "\n")
                return s
            try:
                wait("ready.json", True)
                if phase == "setup":
                    command("setup")
                    time.sleep(.8)
                    command("open")
                    time.sleep(.8)
                    command("sample")
                    time.sleep(.8)
                    command("capture")
                    command("close")
                    command("feed")
                    time.sleep(6)
                    before = snapshot("before-restart")
                    assert before == dict(sample="1 minecraft:iron_ingot", held="31 minecraft:iron_ingot",
                                          retained=64, inletEmpty=True, inSorter=0, ironSorted=0, ironAtTail=0, copperAtTail=64), before
                else:
                    assert snapshot("after-restart") == before
                    command("unlock")
                    time.sleep(5)
                    done = snapshot("unblocked")
                    assert done["inletEmpty"] and done["inSorter"] == done["retained"] == done["ironAtTail"] == 0 and done["ironSorted"] == done["copperAtTail"] == 64, done
                command("quit")
                assert proc.wait(timeout=70) == 0
            finally:
                if proc.poll() is None:
                    proc.terminate()
                    proc.wait(timeout=30)
    shutil.copy2(run / "screenshots/smart-hopper.png", HERE)


if __name__ == "__main__":
    {"server": server, "client": client}[sys.argv[1]]()
