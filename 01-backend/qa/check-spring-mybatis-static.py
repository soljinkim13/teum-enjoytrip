#!/usr/bin/env python3
"""Offline structural checks; does NOT execute Spring or MySQL."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[1]
java = root / 'src/main/java/com/teum'
mapper_dir = root / 'src/main/resources/mapper'
mapper_names = ('Place', 'User', 'Trip', 'Preference', 'ResetToken')
checks = 0

def assert_true(condition, message):
    global checks
    if not condition:
        raise AssertionError(message)
    checks += 1

for name in mapper_names:
    xml = mapper_dir / f'{name}Mapper.xml'
    interface = java / f'mapper/{name}Mapper.java'
    adapter = java / f'repository/mybatis/MyBatis{name}Repository.java'
    assert_true(xml.is_file() and interface.is_file() and adapter.is_file(), f'{name}: missing file')
    tree = ET.parse(xml)
    ns = tree.getroot().attrib.get('namespace')
    assert_true(ns == f'com.teum.mapper.{name}Mapper', f'{name}: XML mapper namespace')
    src = interface.read_text()
    assert_true('@Mapper' in src, f'{name}: missing @Mapper')
    registered = set(re.findall(r'\bid="([a-zA-Z][a-zA-Z0-9]*)"', xml.read_text()))
    for id in registered:
        assert_true(id in src or id in {'columns','all','user'}, f'{name}: XML method not in interface: {id}')
    assert_true('$'+'{' not in xml.read_text(), f'{name}: risky MyBatis string interpolation')

for servlet in ('ApiServlet','PageServlet','RuntimeServlet'):
    txt = (java / f'controller/{servlet}.java').read_text()
    assert_true('@WebServlet(' not in txt, f'legacy servlet still mapped: {servlet}')

for controller in ('PageController','PlaceController','AuthController','UserController','TripController','RuntimeController'):
    assert_true((java / f'spring/controller/{controller}.java').is_file(), f'missing Spring Controller: {controller}')

cfg = (java / 'spring/config/SpringConfig.java').read_text()
for symbol in ('@EnableWebMvc','@EnableTransactionManagement','@MapperScan','SqlSessionFactoryBean','DataSourceTransactionManager'):
    assert_true(symbol in cfg, f'Missing config: {symbol}')

for cls in ('MyBatisTripRepository','MyBatisPreferenceRepository','MyBatisResetTokenRepository'):
    txt = (java / f'repository/mybatis/{cls}.java').read_text()
    assert_true('@Transactional' in txt, f'Missing transaction: {cls}')

assert_true((root/'src/main/resources/db/schema.sql').read_text().count('CREATE TABLE IF NOT EXISTS') == 10,
            'Unexpected DB table count')
print(f'SPRING/MYBATIS STATIC STRUCTURE PASS: {checks} assertions (no Maven, Tomcat, or MySQL executed)')
