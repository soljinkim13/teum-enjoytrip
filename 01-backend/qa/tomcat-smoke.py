#!/usr/bin/env python3
"""Live Spring MVC/MyBatis smoke test (TEST DATABASE ONLY).

Uses Python standard library. Creates two accounts, preference and trip records,
then cleans up. Add --expect-fixtures after loading test-fixture.sql for populated
F101/F102/F103 checks. It does NOT use the public data or external API keys.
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
        self.opener = urllib.request.build_opener(
            urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
        self.csrf = None

    def request(self, method, path, body=None, csrf=True, headers=None):
        final_headers = {'Accept': 'application/json'}
        if csrf and method != 'GET' and self.csrf:
            final_headers['X-CSRF-Token'] = self.csrf
        if headers:
            final_headers.update(headers)
        data = None
        if body is not None:
            final_headers['Content-Type'] = 'application/json'
            data = json.dumps(body, ensure_ascii=False).encode('utf-8')
        req = urllib.request.Request(self.base + path, data=data,
                                     headers=final_headers, method=method)
        try:
            with self.opener.open(req, timeout=12) as response:
                raw = response.read().decode('utf-8')
                try:
                    return response.status, json.loads(raw)
                except ValueError:
                    return response.status, raw
        except urllib.error.HTTPError as err:
            raw = err.read().decode('utf-8')
            try:
                return err.code, json.loads(raw)
            except ValueError:
                return err.code, {'raw': raw[:250]}

    def init(self):
        status, data = self.request('GET', '/api/auth/session')
        expect(status, 200, 'session init')
        check(isinstance(data.get('csrfToken'), str) and len(data['csrfToken']) > 20,
              'session contains a strong CSRF token')
        self.csrf = data['csrfToken']


assertions = 0


def check(condition, label):
    global assertions
    assertions += 1
    if not condition:
        raise AssertionError(label)


def expect(actual, expected, label):
    check(actual == expected, f'{label}: expected {expected!r}, got {actual!r}')


def places(session, strict=False):
    # F101: region list, search, detail. F102 and F103: all eight tourism types.
    status, region_rows = session.request('GET', '/api/regions')
    expect(status, 200, 'F101 region list')
    check(isinstance(region_rows, list), 'F101 region JSON list')
    status, rows = session.request('GET', '/api/places?size=3')
    expect(status, 200, 'F101 attraction search')
    check(isinstance(rows, list), 'F101 attraction JSON list')
    status, _ = session.request('GET', '/api/places?contentTypeId=999')
    expect(status, 400, 'invalid attraction type')
    status, _ = session.request('GET', '/api/places?sigunguCode=999')
    expect(status, 400, 'subregion requires region')
    status, _ = session.request('GET', '/api/places?lat=37.5')
    expect(status, 400, 'proximity requires longitude')

    categories = {12: 'attraction', 14: 'cultural', 15: 'festival',
                  25: 'travel-course', 28: 'leisure', 32: 'lodging',
                  38: 'shopping', 39: 'food'}
    for code, label in categories.items():
        status, items = session.request('GET', f'/api/places?contentTypeId={code}&size=10')
        expect(status, 200, f'F102/F103 {label} filter')
        check(isinstance(items, list), f'{label} response is list')
    if strict:
        status, regions = session.request('GET', '/api/regions/999/subregions')
        expect(status, 200, 'test subregion')
        check(any(str(it.get('code')) == '999' for it in regions),
              'test subregion fixture exists')
        for code, label in categories.items():
            status, items = session.request(
                'GET', f'/api/places?areaCode=999&sigunguCode=999&contentTypeId={code}')
            expect(status, 200, f'{label} fixture filtered request')
            check(any(int(it.get('contenttypeid', 0)) == code for it in items),
                  f'{label} fixture category returned')
        status, detail = session.request('GET', '/api/places/9900001')
        expect(status, 200, 'F101 attraction detail')
        expect(int(detail['contentid']), 9900001, 'F101 attraction detail contentid')
        status, nearby = session.request('GET', '/api/places?lat=37.5&lng=127.0&radius=1500')
        expect(status, 200, 'F101 nearby search')
        check(any(int(it.get('contentid', 0)) == 9900001 for it in nearby),
              'nearby attraction fixture returned')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--base-url', default='http://localhost:8080',
                        help='URL of Tomcat ROOT or deployed context, without trailing slash')
    parser.add_argument('--expect-fixtures', action='store_true',
                        help='require synthetic 8-category data from test-fixture.sql')
    opts = parser.parse_args()
    a, b = Session(opts.base_url), Session(opts.base_url)
    a.init()
    b.init()
    status, page = a.request('GET', '/index.html')
    expect(status, 200, 'JSP homepage rendering')
    check(isinstance(page, str) and '<html' in page.lower(), 'JSP contains HTML')
    places(a, opts.expect_fixtures)

    unique = uuid.uuid4().hex[:14]
    emails = [f'teum-smoke-a-{unique}@example.invalid',
              f'teum-smoke-b-{unique}@example.invalid']
    password = 'SmokeTest-very-long-2026!'
    current_passwords = [password, password]
    registered = []
    try:
        status, response = a.request('POST', '/api/auth/register',
                                     {'email': emails[0], 'nickname': 'CSRF', 'password': password},
                                     csrf=False)
        expect(status, 403, 'missing CSRF denied')
        expect(response.get('error'), 'CSRF_REQUIRED', 'missing CSRF error')

        for index, (client, email) in enumerate(zip([a, b], emails)):
            status, user = client.request('POST', '/api/auth/register',
                {'email': email, 'nickname': '테스트 ' + str(index), 'password': password})
            expect(status, 201, f'register {index}')
            registered.append(client)
            expect(user['email'], email, 'registered email')
            status, _ = client.request('POST', '/api/auth/login',
                                       {'email': email, 'password': 'not-the-password'})
            expect(status, 401, 'wrong login credentials')
            status, _ = client.request('POST', '/api/auth/login',
                                       {'email': email, 'password': password})
            expect(status, 200, f'login {index}')
            status, profile = client.request('GET', '/api/users/me')
            expect(status, 200, 'authenticated profile')
            expect(profile['email'], email, 'profile email')

        status, _ = a.request('POST', '/api/auth/register',
                               {'email': emails[0], 'nickname': 'dup', 'password': password})
        expect(status, 409, 'duplicate registration')
        status, changed = a.request('PATCH', '/api/users/me',
                                     {'email': emails[0], 'nickname': '변경된 닉네임'})
        expect(status, 200, 'F107 profile update')
        expect(changed['nickname'], '변경된 닉네임', 'updated nickname persists in response')

        status, saved = a.request('POST', '/api/users/me/preferences',
                                   {'pace': .8, 'categoryWeights': {'food': .9}})
        expect(status, 200, 'preference create')
        check(saved.get('categoryWeights', {}).get('food') == .9,
              'preference category weight stored')
        status, fetched = a.request('GET', '/api/users/me/preferences')
        expect(status, 200, 'preference fetch')
        check(fetched['preference']['categoryWeights']['food'] == .9,
              'preference reloaded from DB')
        status, wrong_owner = b.request('GET', '/api/users/me/preferences')
        expect(status, 200, 'other user preference retrieval')
        check(wrong_owner['preference'] is None,
              'preference scoped to owner')

        status, trip = a.request('POST', '/api/trips', {
            'ownerUserId': 'untrusted-client-id',
            'plannerInput': {'tripSpan': 'day', 'transport': 'transit'},
            'plan': {'title': 'API 검증용 일정', 'places': [
                {'day': 1, 'place': {'title': '서울숲', 'lat': 37.5, 'lng': 127.0}}]}})
        expect(status, 201, 'F104 trip create')
        trip_id = trip['id']
        check(trip['ownerUserId'] != 'untrusted-client-id',
              'client-supplied owner ID must be ignored')
        status, trips = a.request('GET', '/api/trips')
        expect(status, 200, 'F104 trip list')
        check(any(t['id'] == trip_id for t in trips), 'created trip listed')
        status, _ = a.request('GET', '/api/trips/' + trip_id)
        expect(status, 200, 'F104 owner read')
        status, _ = b.request('GET', '/api/trips/' + trip_id)
        expect(status, 404, 'cross-user read denied')
        status, _ = b.request('DELETE', '/api/trips/' + trip_id)
        expect(status, 404, 'cross-user deletion denied')
        status, _ = a.request('PATCH', '/api/trips/' + trip_id,
                               {'plan': {'title': '일정 수정', 'places': []}})
        expect(status, 200, 'F104 trip update')
        status, updated = a.request('GET', '/api/trips/' + trip_id)
        expect(status, 200, 'F104 trip reload')
        expect(updated['plan']['title'], '일정 수정', 'updated trip persisted')
        status, _ = a.request('DELETE', '/api/trips/' + trip_id)
        expect(status, 200, 'F104 trip delete')
        status, _ = a.request('GET', '/api/trips/' + trip_id)
        expect(status, 404, 'deleted trip not found')

        new_password = 'SmokeTest-new-password-2026!'
        status, _ = a.request('PATCH', '/api/users/me/password',
                               {'currentPassword': password, 'newPassword': new_password})
        expect(status, 200, 'F107 password update')
        current_passwords[0] = new_password
        status, _ = a.request('POST', '/api/auth/logout', {})
        expect(status, 200, 'F108 logout')
        status, _ = a.request('GET', '/api/trips')
        expect(status, 401, 'restricted after logout')
        a.init()
        status, _ = a.request('POST', '/api/auth/login',
                               {'email': emails[0], 'password': password})
        expect(status, 401, 'old password denied')
        status, _ = a.request('POST', '/api/auth/login',
                               {'email': emails[0], 'password': new_password})
        expect(status, 200, 'new password login')
        status, fetched = a.request('GET', '/api/users/me/preferences')
        expect(status, 200, 'preference after relogin')
        check(fetched['preference']['categoryWeights']['food'] == .9,
              'preference persisted across login session')
        for index, client in reversed(list(enumerate(registered))):
            status, _ = client.request('DELETE', '/api/users/me',
                                       {'currentPassword': current_passwords[index]})
            expect(status, 200, f'F107 account deletion {index}')
            registered.pop()
            client.init()
            status, _ = client.request('POST', '/api/auth/login',
                                       {'email': emails[index], 'password': current_passwords[index]})
            expect(status, 401, f'deleted account login denied {index}')
    finally:
        for index, client in enumerate(registered):
            try:
                status, _ = client.request('DELETE', '/api/users/me',
                    {'currentPassword': current_passwords[index]})
                if status != 200:
                    print(f'WARNING: cleanup for account {index} returned {status}',
                          file=sys.stderr)
            except Exception as exc:
                print(f'WARNING: account {index} cleanup failed: {exc}', file=sys.stderr)
    print(f'SPRING/MYBATIS LIVE HTTP: PASS ({assertions} assertions)')


if __name__ == '__main__':
    try:
        main()
    except Exception as exc:
        print(f'SPRING/MYBATIS LIVE HTTP: FAIL: {exc}', file=sys.stderr)
        sys.exit(1)
