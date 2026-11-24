-- TEST-ONLY synthetic tourism dataset. NEVER apply to real user or production DB.
-- Run against a fresh disposable test database after db/schema.sql.
-- Fake region code 999 and content ids 9900001-9900008 intentionally distinguish fixtures
-- from actual Korean Tourism Organization records.
INSERT INTO sidos(sido_code,sido_name) VALUES (999,'자동검증 테스트시');
INSERT INTO guguns(sido_code,gugun_code,gugun_name) VALUES (999,999,'자동검증 테스트구');
INSERT INTO contenttypes(content_type_id,content_type_name) VALUES
 (12,'관광지'),(14,'문화시설'),(15,'축제공연행사'),(25,'여행코스'),
 (28,'레포츠'),(32,'숙박'),(38,'쇼핑'),(39,'음식점');
INSERT INTO attractions(content_id,title,content_type_id,area_code,si_gun_gu_code,
                       latitude,longitude,addr1,overview) VALUES
 (9900001,'테스트 관광지',12,999,999,37.5000,127.0000,'테스트 전용 주소','자동 검증용 가상 관광지'),
 (9900002,'테스트 문화시설',14,999,999,37.5001,127.0000,'테스트 전용 주소','자동 검증용 가상 문화시설'),
 (9900003,'테스트 축제',15,999,999,37.5002,127.0000,'테스트 전용 주소','자동 검증용 가상 행사'),
 (9900004,'테스트 여행코스',25,999,999,37.5003,127.0000,'테스트 전용 주소','자동 검증용 가상 코스'),
 (9900005,'테스트 레포츠',28,999,999,37.5004,127.0000,'테스트 전용 주소','자동 검증용 가상 레포츠'),
 (9900006,'테스트 숙박',32,999,999,37.5005,127.0000,'테스트 전용 주소','자동 검증용 가상 숙박'),
 (9900007,'테스트 쇼핑',38,999,999,37.5006,127.0000,'테스트 전용 주소','자동 검증용 가상 쇼핑'),
 (9900008,'테스트 음식점',39,999,999,37.5007,127.0000,'테스트 전용 주소','자동 검증용 가상 음식점');
