"""Exact production-JAR tests for the eight imported tracks. Isolated world."""
from pathlib import Path
import argparse
import hashlib
import json
import os
import shutil
import subprocess
import sys
import zipfile
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[3]
HERE = Path(__file__).resolve().parent
BASE = ROOT / '.local/music-pack-local5'
sys.path.insert(0, str(ROOT / 'tools'))
import music_catalog as music

JAVA = Path(os.environ['JAVA_HOME']) / 'bin'
CP = [p for p in json.loads((ROOT / 'mods/music/build/runtime.json').read_text())['classpath'] if p.endswith('.jar')]
PRODUCTION = ROOT / 'mods/music/build/libs/music-neoforge-26.3.0-local.5.jar'
TESTS = ROOT / 'mods/music/build/test-libs/music-neoforge-26.3.0-local.5-gametest.jar'


