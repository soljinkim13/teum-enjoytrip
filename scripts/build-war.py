#!/usr/bin/env python3
"""Build Spring MVC + MyBatis WAR with Maven (manual javac packaging is unsupported)."""
from pathlib import Path
import shutil
import subprocess

root = Path(__file__).resolve().parents[1]
maven = shutil.which('mvn')
if not maven:
    raise SystemExit('Maven 3.9+ is required. Install Maven, then run: mvn -f web-backend/pom.xml clean package')
subprocess.run([maven, '-f', str(root / 'web-backend/pom.xml'), 'clean', 'package'], check=True)
print('WAR build finished:', root / 'web-backend/target/ROOT.war')
