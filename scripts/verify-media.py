#!/usr/bin/env python3
"""Check local links and screenshots in the current project documentation."""
from pathlib import Path
import re
import subprocess
import sys
from urllib.parse import unquote, urlsplit

root = Path(__file__).resolve().parents[1]
documents = [root / name for name in (
    'README.md', 'docs/DESIGN.md', 'docs/DATABASE.md',
    'docs/PROJECT_STRUCTURE.md', 'docs/web-backend/04_QA.md',
)]
failures = []
checked = 0
for document in documents:
    markdown = document.read_text(encoding='utf-8')
    markdown = re.sub(r'```.*?```', '', markdown, flags=re.S)
    for match in re.finditer(r'!?\[[^\]]*\]\((<[^>]+>|[^\s)]+)(?:\s+"[^"]*")?\)', markdown):
        target = match.group(1).strip('<>')
        url = urlsplit(target)
        if url.scheme or url.netloc or not url.path:
            continue
        destination = (document.parent / unquote(url.path)).resolve()
        if not destination.is_relative_to(root):
            failures.append(f'{document.relative_to(root)}: outside project: {target}')
        elif not destination.exists():
            failures.append(f'{document.relative_to(root)}: missing: {target}')
        elif destination.suffix.lower() in ('.jpg', '.jpeg', '.png'):
            data = destination.read_bytes()
            signature = bytes.fromhex('89504e470d0a1a0a') if destination.suffix.lower() == '.png' else bytes.fromhex('ffd8ff')
            if not data.startswith(signature):
                failures.append(f'{destination.relative_to(root)}: invalid image signature')
        checked += 1

tracked = subprocess.run(['git', 'ls-files', '-z'], cwd=root, check=True, capture_output=True).stdout.decode('utf-8').split(chr(0))
if '.env.local' in tracked:
    failures.append('.env.local must be excluded from Git')
if failures:
    print(chr(10).join(f'FAIL: {failure}' for failure in failures))
    sys.exit(1)
print(f'PASS: {checked} local documentation links and media; .env.local excluded from Git')
