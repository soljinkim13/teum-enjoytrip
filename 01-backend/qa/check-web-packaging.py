#!/usr/bin/env python3
"""Check JSP local assets and, if built, contents of the actual WAR."""
from pathlib import Path
import re
import sys
import zipfile

web = Path(__file__).resolve().parents[1]
frontend = web.parent / '02-frontend'
views = web / 'src/main/webapp/WEB-INF/views'
checks = 0

def check(condition, message):
    global checks
    checks += 1
    if not condition:
        raise AssertionError(message)

jsp_files = sorted(views.glob('*.jsp'))
check(len(jsp_files) == 11, 'Unexpected JSP count')
for jsp in jsp_files:
    text = jsp.read_text(encoding='utf8')
    check('request.getContextPath()' in text, f'{jsp.name}: context path missing')
    check('window.__TEUM_BACKEND__' in text, f'{jsp.name}: backend mode missing')
    for relative in re.findall(r'(?:src|href)="([^"<>]+)"', text):
        relative = relative.split('?', 1)[0]
        if relative.startswith(('js/', 'css/', 'assets/')):
            check((frontend / relative).is_file(), f'{jsp.name}: missing static resource {relative}')

pom = (web/'pom.xml').read_text(encoding='utf8')
for path in ('js/**', 'css/**', 'assets/images/**', 'assets/vendor/**'):
    check(f'<include>{path}</include>' in pom, f'WAR missing resource inclusion {path}')
for dependency in ('spring-webmvc', 'mybatis-spring', 'mysql-connector-j'):
    check(f'<artifactId>{dependency}</artifactId>' in pom, f'POM missing {dependency}')

war = web / 'target/ROOT.war'
if war.is_file():
    with zipfile.ZipFile(war) as file:
        members = set(file.namelist())
        for jsp in jsp_files:
            check('WEB-INF/views/' + jsp.name in members, f'WAR missing JSP: {jsp.name}')
        for rel in ('js/pages/explorePage.js', 'css/style.css',
                    'assets/images/photos/seoul-river.webp',
                    'assets/vendor/bootstrap/bootstrap.min.css',
                    'assets/vendor/fonts/PretendardVariable.woff2',
                    'WEB-INF/classes/mapper/PlaceMapper.xml',
                    'WEB-INF/classes/com/teum/spring/config/SpringConfig.class'):
            check(rel in members, f'WAR missing {rel}')
        for artifact in ('spring-webmvc-', 'mybatis-spring-', 'mysql-connector-j-'):
            check(any(name.startswith('WEB-INF/lib/'+artifact) and name.endswith('.jar') for name in members),
                  f'WAR missing dependency: {artifact}')
    print(f'WAR PACKAGING PASS: {checks} checks (actual WAR inspected)')
else:
    print(f'WEB STATIC/POM CHECK PASS: {checks} checks (WAR not available; actual WAR NOT inspected)')
