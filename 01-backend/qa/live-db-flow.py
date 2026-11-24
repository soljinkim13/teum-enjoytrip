"""Run isolated Tomcat + real MySQL HTTP checks, including a server restart.

No writes to the installed Tomcat directory. Test accounts are removed in finally.
Optional --hold keeps the isolated server running for browser inspection until Enter.
"""
from pathlib import Path
import argparse
import importlib.util
import os
import shutil
import subprocess
import time
import urllib.request
import uuid
import sys

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / '04-scripts'))
from importlib.machinery import SourceFileLoader
setup = SourceFileLoader('db_setup', str(ROOT / '04-scripts/setup-db.py')).load_module()
smoke = SourceFileLoader('tomcat_smoke', str(ROOT / '01-backend/qa/tomcat-smoke.py')).load_module()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--tomcat-home', type=Path, default=Path(r'C:\ssafy\apache-tomcat-11.0.27'))
    parser.add_argument('--port', type=int, default=18080)
    parser.add_argument('--hold', action='store_true')
    args = parser.parse_args()
    base = ROOT / '01-backend/target/tomcat-db-qa'
    base.mkdir(parents=True, exist_ok=True)
    for folder in ('logs', 'temp', 'work', 'webapps'):
        (base / folder).mkdir(exist_ok=True)
    shutil.copytree(args.tomcat_home / 'conf', base / 'conf', dirs_exist_ok=True)
    config = (base / 'conf/server.xml').read_text(encoding='utf-8')
    config = config.replace('port="8005"', 'port="-1"').replace('port="8080"', f'address="127.0.0.1" port="{args.port}"')
    (base / 'conf/server.xml').write_text(config, encoding='utf-8')
    shutil.copyfile(ROOT / '01-backend/target/ROOT.war', base / 'webapps/teum.war')
    env = os.environ.copy()
    env.update(setup.configuration())
    env['TEUM_STORAGE'] = 'jdbc'
    url = f'http://127.0.0.1:{args.port}/teum'
    process = None
    log = None
    boot = 0
    accounts = []
    password = 'DbHttpTest-password-2026!'

    def stop():
        nonlocal process, log
        if process is not None:
            process.terminate()
            try:
                process.wait(timeout=10)
            except subprocess.TimeoutExpired:
                process.kill(); process.wait(timeout=5)
            process = None
        if log:
            log.close(); log = None

    def start():
        nonlocal process, log, boot
        boot += 1
        log = (base / f'boot-{boot}.log').open('w', encoding='utf-8')
        cp = os.pathsep.join(str(args.tomcat_home / 'bin' / name) for name in ('bootstrap.jar', 'tomcat-juli.jar'))
        process = subprocess.Popen(['java', '-Dfile.encoding=UTF-8', f'-Dcatalina.home={args.tomcat_home}', f'-Dcatalina.base={base}', f'-Djava.io.tmpdir={base / "temp"}', '-cp', cp, 'org.apache.catalina.startup.Bootstrap', 'start'], env=env, stdout=log, stderr=subprocess.STDOUT, creationflags=getattr(subprocess, 'CREATE_NO_WINDOW', 0))
        for _ in range(150):
            if process.poll() is not None:
                raise RuntimeError(f'Tomcat stopped. See {base / f"boot-{boot}.log"}')
            try:
                with urllib.request.urlopen(url + '/api/runtime-config', timeout=1) as r:
                    if r.status == 200:
                        return
            except OSError:
                time.sleep(.2)
        raise RuntimeError('Tomcat startup timed out; inspect target/tomcat-db-qa logs.')

    def check(ok, name):
        if not ok:
            raise AssertionError(name)
        print('PASS', name, flush=True)

    try:
        start()
        a, b = smoke.Session(url), smoke.Session(url)
        a.init(); b.init()
        for client in (a, b):
            email = 'db-http-' + uuid.uuid4().hex + '@example.invalid'
            status, _ = client.request('POST', '/api/auth/register', {'email':email, 'password':password, 'nickname':'DB HTTP 검증'})
            check(status == 201, 'HTTP registration')
            accounts.append((email, client))
            check(client.request('POST', '/api/auth/login', {'email':email, 'password':password})[0] == 200, 'HTTP login')
        status, regions = a.request('GET', '/api/regions')
        check(status == 200 and len(regions) == 17, 'DB regions over HTTP')
        status, places = a.request('GET', '/api/places?areaCode=1&sigunguCode=1&contentTypeId=39&size=5')
        check(status == 200 and len(places) == 5 and all(p['source'] == 'database' for p in places), 'DB filtered places over HTTP')
        check(a.request('GET', '/api/places?lat=NaN&lng=127')[0] == 400, 'invalid coordinates rejected')
        check(a.request('POST', '/api/users/me/preferences', {'pace':.25, 'categoryWeights':{'cafe':.9}})[0] == 200, 'preference save')
        check(b.request('GET', '/api/users/me/preferences')[1]['preference'] is None, 'preference ownership')
        check(a.request('POST', '/api/users/me/preferences', {'pace':2})[0] == 400, 'invalid preference rejected')
        check(a.request('POST', '/api/users/me/preferences', {'pace':.5}, csrf=False)[0] == 403, 'CSRF required')
        raw = places[0]
        status, trip = a.request('POST', '/api/trips', {'ownerUserId':'forged', 'plannerInput':{'tripSpan':'day'}, 'plan':{'title':'재시작 검증 일정', 'places':[{'day':1,'place':{'id':str(raw['contentid']),'title':raw['title'],'lat':raw['mapy'],'lng':raw['mapx']}}]}})
        check(status == 201 and trip['ownerUserId'] != 'forged', 'trip save ignores client owner')
        trip_id = trip['id']
        check(b.request('GET', '/api/trips/'+trip_id)[0] == 404, 'cross-user trip read denied')
        check(b.request('PATCH', '/api/trips/'+trip_id, {'plan':{'places':[]}})[0] == 404, 'cross-user trip update denied')
        check(b.request('DELETE', '/api/trips/'+trip_id)[0] == 404, 'cross-user trip delete denied')
        for page in ('index', 'explore', 'login', 'signup', 'mypage', 'onboarding', 'result', 'saved', 'detail', 'place'):
            with urllib.request.urlopen(url+'/'+page+'.html', timeout=10) as response:
                html = response.read().decode('utf-8')
                check(response.status == 200 and '__TEUM_BACKEND__=true' in html, 'JSP '+page)
        stop(); start()
        a = smoke.Session(url); a.init()
        check(a.request('POST', '/api/auth/login', {'email':accounts[0][0], 'password':password})[0] == 200, 'account survives Tomcat restart')
        check(a.request('GET', '/api/users/me/preferences')[1]['preference']['pace'] == .25, 'preference survives Tomcat restart')
        check(a.request('GET', '/api/trips/'+trip_id)[1]['plan']['title'] == '재시작 검증 일정', 'trip survives Tomcat restart')
        subprocess.run([sys.executable, '-X', 'utf8', str(ROOT / '01-backend/qa/tomcat-smoke.py'), '--base-url', url], check=True, env=env)
        print('TOMCAT + MYSQL FULL FLOW PASS', flush=True)
        if args.hold:
            print('BROWSER QA READY: '+url+'/explore.html', flush=True)
            input('Press Enter after browser QA to stop the isolated server and remove test accounts.\n')
    finally:
        if process is not None and process.poll() is None:
            for email, _ in accounts:
                try:
                    client = smoke.Session(url); client.init()
                    client.request('POST', '/api/auth/login', {'email':email,'password':password})
                    check(client.request('DELETE', '/api/users/me', {'currentPassword':password})[0] == 200, 'test account cleanup')
                except Exception:
                    print('Cleanup failed for a db-http test account; inspect DB.', file=sys.stderr)
        stop()


if __name__ == '__main__':
    main()
