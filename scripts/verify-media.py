#!/usr/bin/env python3
"""Run from the TEUM project directory after Work replaces GIFs: python ../03_매체_검증.py --check-replaced"""
import hashlib, pathlib, re, sys
root = pathlib.Path.cwd()
if not (root / 'README.md').is_file() and (root/'TEUM'/'README.md').is_file(): root = root/'TEUM'
readme = root/'README.md'
if not readme.is_file(): sys.exit('README.md not found; run in TEUM folder')
md=readme.read_text(encoding='utf-8')
old = {'demo.gif': '0129c7bed8d4a9b5ed498043f579c2e4b8681451a71230fa358f22b32fb7352f', 'merged_mobile.gif': '571fe9c8135ff627ca1016d85413cbc98d4d685b2a15030ed78900d2eec3ed2f'}
fail=[]
for name in ('demo.gif','merged_mobile.gif'):
    rel=f'./assets/demo/{name}'
    path=root/'assets'/'demo'/name
    war=root/'web-backend'/'src'/'main'/'webapp'/'assets'/'demo'/name
    if rel not in md: fail.append('README missing ref: '+rel)
    if not path.is_file(): fail.append('missing '+str(path));continue
    data=path.read_bytes()
    if data[:6] not in (b'GIF87a',b'GIF89a'):fail.append('not gif: '+name)
    # Frame count via Pillow when available (optional)
    try:
        from PIL import Image
        with Image.open(path) as img:
            frames=getattr(img,'n_frames',1)
            if frames<2:fail.append('not animated: '+name)
            print(name,'dimension',img.size,'frames',frames)
    except ImportError: print(name,'Pillow unavailable: unable to check frames')
    newhash=hashlib.sha256(data).hexdigest()
    if '--check-replaced' in sys.argv and old[name]==newhash:fail.append('still original GIF: '+name)
    if war.is_file() and hashlib.sha256(war.read_bytes()).hexdigest()!=newhash:fail.append('web-backend GIF differs: '+name)
    print(name,'size',len(data),'sha256',newhash[:16])
for match in re.finditer(r'!\[[^]]*\]\((\.?/?assets/[^)]+)\)',md):
    dest=match.group(1).removeprefix('./')
    if not (root/dest).exists():fail.append('missing README media path: '+dest)
if (root/'.env.local').exists(): fail.append('SECURITY: .env.local present; never include it in deliverable')
if fail:
    print('FAIL:')
    for x in fail:print('-',x)
    sys.exit(1)
print('PASS: README media paths valid, GIFs checked')
