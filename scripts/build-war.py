"""Build the existing WAR with JDK 21 and cached Maven jars when mvn is unavailable."""
from pathlib import Path
import argparse
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
M2 = Path.home() / '.m2/repository'


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--servlet-jar', type=Path, default=M2 / 'jakarta/servlet/jakarta.servlet-api/6.0.0/jakarta.servlet-api-6.0.0.jar')
    parser.add_argument('--connector-jar', type=Path, default=M2 / 'com/mysql/mysql-connector-j/8.4.0/mysql-connector-j-8.4.0.jar')
    args = parser.parse_args()
    if not args.servlet_jar.is_file() or not args.connector_jar.is_file():
        parser.error('Dependency jars are missing. Run Maven first or provide both jar paths.')
    target = ROOT / 'web-backend/target'
    target.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix='war-build-', dir=target) as temp:
        stage = Path(temp)
        classes = stage / 'classes'
        classes.mkdir()
        sources = sorted((ROOT / 'web-backend/src/main/java').rglob('*.java'))
        argfile = stage / 'sources.txt'
        argfile.write_text('\n'.join('"'+p.as_posix()+'"' for p in sources), encoding='utf-8')
        subprocess.run(['javac', '-J-Dfile.encoding=UTF-8', '--release', '21', '-encoding', 'UTF-8', '-cp', str(args.servlet_jar), '-d', str(classes), '@'+str(argfile)], check=True)
        with zipfile.ZipFile(target / 'ROOT.war', 'w', zipfile.ZIP_DEFLATED) as war:
            groups = [(ROOT / 'web-backend/src/main/webapp', ''), (classes, 'WEB-INF/classes/'), (ROOT / 'web-backend/src/main/resources', 'WEB-INF/classes/')]
            groups += [(ROOT / folder, folder+'/') for folder in ('js', 'css', 'assets/images', 'assets/vendor')]
            for directory, prefix in groups:
                for path in sorted(directory.rglob('*')):
                    if path.is_file() and path.name != 'keys.local.js' and not path.name.endswith(('.test.mjs', '.fixture.js')):
                        war.write(path, prefix+path.relative_to(directory).as_posix())
            war.write(args.connector_jar, 'WEB-INF/lib/'+args.connector_jar.name)
    print('WAR BUILD PASS:', target / 'ROOT.war')


if __name__ == '__main__':
    main()
