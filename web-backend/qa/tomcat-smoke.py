#!/usr/bin/env python3
"""Live Tomcat verification for the TEUM API. Requires only Python stdlib.

Run only against a disposable/test environment: creates two test accounts and trip.
Usage: python web-backend/qa/tomcat-smoke.py --base-url http://localhost:8080
"""
import argparse
import http.cookiejar
import json
import sys
import urllib.error
import urllib.request
import uuid

class Session:
    def __init__(self, base):
        self.base = base.rstrip('/')
        self.opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
        self.csrf = None

    def request(self, method, path, body=None, csrf=True):
        headers = {'Accept': 'application/json'}
        if csrf and method != 'GET' and self.csrf:
            headers['X-CSRF-Token'] = self.csrf
        data = None
        if body is not None:
            headers['Content-Type'] = 'application/json'
            data = json.dumps(body, ensure_ascii=False).encode('utf-8')
        req = urllib.request.Request(self.base + path, data=data, headers=headers, method=method)
        try:
            with self.opener.open(req, timeout=8) as resp:
                return resp.status, json.loads(resp.read().decode('utf-8'))
        except urllib.error.HTTPError as err:
            raw = err.read().decode('utf-8')
            try:
                return err.code, json.loads(raw)
            except ValueError:
                return err.code, {'raw':raw[:180]}

    def init(self):
        status, data = self.request('GET', '/api/auth/session')
        expect(status, 200, 'GET session')
        self.csrf = data['csrfToken']

assertions = 0
def expect(actual, expected, label):
    global assertions
    assertions += 1
    if actual != expected:
        raise AssertionError(f'{label}: expected HTTP {expected}, got {actual}')

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--base-url', default='http://localhost:8080', help='Tomcat ROOT or context URL (no trailing slash)')
    opts = parser.parse_args()
    a, b = Session(opts.base_url), Session(opts.base_url)
    a.init(); b.init()
    uniq=uuid.uuid4().hex[:14]
    email_a=f'teum-smoke-a-{uniq}@example.invalid'
    email_b=f'teum-smoke-b-{uniq}@example.invalid'
    passwd='SmokeTest-very-long-2026!'
    created=[]
    try:
        for client,email,who in [(a,email_a,'A'),(b,email_b,'B')]:
            status,dat=client.request('POST','/api/auth/register',{'email':email,'nickname':'테스트 '+who,'password':passwd})
            expect(status,201,'register '+who);created.append(client)
            status,_=client.request('POST','/api/auth/login',{'email':email,'password':passwd})
            expect(status,200,'login '+who)
        status,trip=a.request('POST','/api/trips',{
            'ownerUserId':'untrusted-client-id','plannerInput':{'tripSpan':'day','transport':'transit'},
            'plan':{'title':'API 검증용 일정','places':[{'day':1,'place':{'title':'서울숲','lat':37.5,'lng':127.0}}]}})
        expect(status,201,'create trip');trip_id=trip['id']
        assert trip['ownerUserId']!='untrusted-client-id', 'client owner must be ignored'
        status,_=a.request('GET','/api/trips/'+trip_id);expect(status,200,'owner read')
        status,_=b.request('GET','/api/trips/'+trip_id);expect(status,404,'cross-user read denied')
        status,_=b.request('DELETE','/api/trips/'+trip_id);expect(status,404,'cross-user deletion denied')
        status,_=a.request('PATCH','/api/trips/'+trip_id,{'plan':{'title':'일정 수정','places':[]}})
        expect(status,200,'owner update')
        status,_=a.request('DELETE','/api/trips/'+trip_id);expect(status,200,'owner delete')
        status,_=a.request('POST','/api/auth/logout',{});expect(status,200,'logout')
        status,_=a.request('GET','/api/trips');expect(status,401,'post logout restricted')
        a.init()
        status,_=a.request('POST','/api/auth/login',{'email':email_a,'password':passwd})
        expect(status,200,'relogin')
        print(f'TOMCAT LIVE HTTP SMOKE: PASS ({assertions} assertions)')
    finally:
        for client in created:
            try:
                client.request('DELETE','/api/users/me',{'currentPassword':passwd})
            except Exception:
                print('Cleanup could not complete; remove teum-smoke-* test users from the test DB.',file=sys.stderr)

if __name__=='__main__':
    try:main()
    except Exception as exc:
        print(f'TOMCAT LIVE HTTP SMOKE: FAIL: {exc}',file=sys.stderr)
        sys.exit(1)
