"""Initialize a fresh MySQL database without deleting or overwriting existing tables.

Credentials come from .env.local/process environment and never appear in command arguments.
Only INSERTs from the four supplied tourism tables are imported, with FK checks enabled.
"""
from pathlib import Path
import argparse
import os
import re
import shutil
import subprocess
import sys
from urllib.parse import urlsplit

ROOT = Path(__file__).resolve().parents[1]
TABLES = ('sidos', 'guguns', 'contenttypes', 'attractions')
EXPECTED = {'sidos': 17, 'guguns': 234, 'contenttypes': 8, 'attractions': 50915}


def configuration():
    values = {}
    path = ROOT / '.env.local'
    if path.exists():
        for line in path.read_text(encoding='utf-8-sig').splitlines():
            text = line.strip()
            if not text or text.startswith('#') or '=' not in text:
                continue
            key, value = text.split('=', 1)
            value = value.strip()
            if len(value) >= 2 and value[0] == value[-1] and value[0] in ('"', "'"):
                value = value[1:-1]
            values[key.strip()] = value
    values.update({k: v for k, v in os.environ.items() if k.startswith('TEUM_DB_')})
    return values


def seed_statements(path):
    text = path.read_text(encoding='utf-8-sig')
    statements = []
    counts = {table: 0 for table in TABLES}
    for match in re.finditer(r'^INSERT INTO `(sidos|guguns|contenttypes|attractions)` VALUES (.*);\s*$', text, re.M):
        table, data = match.groups()
        rows = list(re.finditer(r"\(((?:'(?:\\.|[^'\\])*'|[^'()])*)\)", data))
        counts[table] += len(rows)
        # Use explicit column ordering from the supplied dump; schema preserves it.
        statements.append(match.group(0).strip())
    if counts != EXPECTED:
        raise ValueError(f'Unexpected seed counts: {counts}; expected {EXPECTED}. Source file was not imported.')
    return statements, counts


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--dump', type=Path, default=Path(r'C:\ssafy\ssafy-live-dist-16th\99_관통프로젝트\06_DB\SSAFY_TRIP_Dump.sql'))
    parser.add_argument('--dry-run', action='store_true', help='Validate source data without connecting to MySQL')
    parser.add_argument('--check', action='store_true', help='Read-only row-count and FK validation of an initialized database')
    args = parser.parse_args()
    statements, counts = ([], {}) if args.check else seed_statements(args.dump)
    if args.dry_run:
        print('SEED VALIDATION PASS', counts)
        return
    values = configuration()
    if not values.get('TEUM_DB_USER'):
        raise ValueError('Set TEUM_DB_USER and TEUM_DB_PASSWORD in .env.local first.')
    url = urlsplit(values.get('TEUM_DB_URL', 'jdbc:mysql://127.0.0.1:3306/ssafy_trip').removeprefix('jdbc:'))
    database = url.path.strip('/')
    if url.scheme != 'mysql' or not re.fullmatch(r'[A-Za-z0-9_]+', database):
        raise ValueError('TEUM_DB_URL must be a jdbc:mysql URL with a simple database name.')
    mysql = shutil.which('mysql')
    if not mysql:
        raise ValueError('mysql CLI is required on PATH.')
    command = [mysql, '--no-defaults', '--protocol=TCP', '--default-character-set=utf8mb4', '--binary-mode', '--batch', '--skip-column-names', '--connect-timeout=5', '--host=' + (url.hostname or '127.0.0.1'), '--port=' + str(url.port or 3306), '--user=' + values['TEUM_DB_USER']]
    env = os.environ.copy()
    env['MYSQL_PWD'] = values.get('TEUM_DB_PASSWORD', '')

    def execute(sql):
        result = subprocess.run(command, input=sql, env=env, capture_output=True, encoding='utf-8')
        if result.returncode:
            # Password is never passed as an argument or printed; redact account names too.
            raise RuntimeError(re.sub(r"user '[^']+'", 'user [redacted]', result.stderr.strip()))
        return result.stdout.strip()

    if not args.check:
        existing = execute(f"SELECT table_name FROM information_schema.tables WHERE table_schema='{database}';")
        if existing:
            raise ValueError('Database already contains tables. Refusing to overwrite; use --check or a new empty database.')
        schema = (ROOT / 'web-backend/src/main/resources/db/schema.sql').read_text(encoding='utf-8')
        execute(f'CREATE DATABASE IF NOT EXISTS `{database}` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci; USE `{database}`;\n' + schema)
        # DDL is committed by MySQL. The seed itself is atomic and never disables FK checks.
        execute(f'USE `{database}`; SET NAMES utf8mb4; START TRANSACTION;\n' + '\n'.join(statements) + "\nUPDATE contenttypes SET content_type_name='음식점' WHERE content_type_id=39; COMMIT;")
        print('SCHEMA CREATED; SEED IMPORTED', counts)
    queries = [f"SELECT '{table}',COUNT(*) FROM `{table}`;" for table in TABLES]
    queries += ["SELECT 'invalid_region_links',COUNT(*) FROM attractions a LEFT JOIN guguns g ON g.sido_code=a.area_code AND g.gugun_code=a.si_gun_gu_code WHERE a.area_code IS NOT NULL AND a.si_gun_gu_code IS NOT NULL AND g.no IS NULL;", "SELECT 'food_type_name',content_type_name FROM contenttypes WHERE content_type_id=39;", "SELECT 'application_tables',COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE();"]
    result = execute(f'USE `{database}`;\n' + '\n'.join(queries))
    print(result)
    records = dict(line.split('\t', 1) for line in result.splitlines())
    if any(records.get(table) != str(count) for table, count in EXPECTED.items()) or records.get('invalid_region_links') != '0' or records.get('food_type_name') != '음식점' or records.get('application_tables') != '10':
        raise ValueError('Database validation failed. Review the reported counts.')
    print('DATABASE VALIDATION PASS')


if __name__ == '__main__':
    try:
        main()
    except (OSError, ValueError, RuntimeError) as error:
        print('DATABASE SETUP FAILED:', error, file=sys.stderr)
        sys.exit(1)
