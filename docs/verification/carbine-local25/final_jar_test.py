"""Run native GameTests using only packaged production and test JARs."""
from pathlib import Path
import json,os,shutil,subprocess,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent;RUN=ROOT/'.local/carbine-local25/packaged-tests'
(RUN/'mods').mkdir(parents=True,exist_ok=True)
for stale in (RUN/'mods').glob('firearms-*.jar'):stale.unlink()
for p in [ROOT/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.25.jar',ROOT/'mods/firearms/build/test-libs/firearms-neoforge-26.3.0-local.25-gametest.jar']:shutil.copy2(p,RUN/'mods')
cp=[p for p in json.loads((ROOT/'mods/firearms/build/runtime.json').read_text())['classpath'] if p.endswith('.jar')]
env=dict(os.environ);env.pop('MOD_CLASSES',None)
java=ROOT/'.local/logistics-art/runtime/jre.bundle/Contents/Home/bin/java'
args=[str(java),'--sun-misc-unsafe-memory-access=allow','--enable-native-access=ALL-UNNAMED','--add-opens','java.base/java.lang.invoke=ALL-UNNAMED','--add-exports','jdk.naming.dns/com.sun.jndi.dns=java.naming','-Dneoforge.enableGameTest=true','-Xmx2G','-cp',os.pathsep.join(cp),'net.neoforged.fml.startup.GameTestServer','--tests','firearms:*','--report',str(HERE/'packaged-gametest.xml')]
with (HERE/'packaged-gametest-output.txt').open('w') as out:subprocess.run(args,cwd=RUN,env=env,stdout=out,stderr=subprocess.STDOUT,check=True)
tree=ET.parse(HERE/'packaged-gametest.xml');cases=tree.findall('.//testcase')
assert len(cases)>=108 and not tree.findall('.//failure') and not tree.findall('.//error') and not tree.findall('.//skipped')
names={case.attrib['name'].removeprefix('firearms:') for case in cases}
assert {'shoulder_packet_roundtrip','shoulder_invalid_input_preserves_shot','shoulder_near_mid_far_convergence','shoulder_cover_blocks_eye_shot','shoulder_camera_wall_clearance','shoulder_range_stays_eye_centred','shoulder_and_first_person_share_cadence','aim_pose_heartbeat_expires','aim_pose_switch_reload_and_clear','caliber_legacy_components_keep_ids_and_stacking','caliber_old_rounds_merge_with_native_craft','caliber_legacy_loaded_state_and_names','caliber_parts_and_foreign_items_fail_closed','caliber_manual_loading_legacy_rounds_conserves_parts','caliber_legacy_reload_remains_atomic','caliber_loader_legacy_inventory_restart'}<=names,names
assert {'rifle_range_damage_curve','rifle_long_range_first_person','rifle_long_range_shoulder','rifle_long_range_zombie_body_head','rifle_long_range_wall_blocks','rifle_long_range_does_not_load_chunks'}<=names
print(str(len(cases))+' packaged JAR GameTests passed')
