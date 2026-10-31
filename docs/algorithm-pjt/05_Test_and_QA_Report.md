> **이전 단계 기록:** 전체 코스 확장 후 최신 검증 범위와 결과는 [`../all-courses/QA_AND_SCOPE.md`](../all-courses/QA_AND_SCOPE.md)를 우선 참고하세요.

# Algorithm PJT — QA/성능 검증 기록

## 테스트 근거

- JDK: OpenJDK 21.0.12.1 / Node: v22.16.0.
- 데이터: 원본 TEUM의 `js/mocks/tourApi.mock.js`, `EstimatedRouteProvider`.
- 실제 TourAPI/Kakao 유효 키 없음: **실 서비스 API 통신 검증하지 않음**.
- Java `/optimize` 실제 HTTP 호출을 포함한 Node 통합 테스트를 실행함.
- 벤치마크 raw results: [`benchmark_results.json`](benchmark_results.json).

## 검증 항목

| 테스트 | 검증 내용 | 상태 |
|---|---|---|
| `algorithm-java/test.sh` | Beam 방문 중복/식사/기한·불가능한 시간 예산·결정적 출력·2-opt 비용 비증가·간단 JSON 스키마 | 통과 |
| `npm test` | 기존 추천 3안·숙소·Mock Kakao·인증 및 선호도 관련 기존 테스트 | 통과 |
| `npm run check` | 정적 통합 검사 + 기존 Node 테스트 | 통과 |
| `tests/java-algorithm.integration.test.mjs` | 실제 Java 서버 응답 반영, 최종 채택, 귀가 기한, 서버 OFFLINE fallback, 1박2일 기존 로직 | 통과 |
| `scripts/algorithm-benchmark.mjs` | 서울·광주 × 2.5/5/8시간 총 6개 입력 / 18개 계획 비교 | 완료 |

## 결과 요약

- Java 알고리즘의 최종 채택은 18개 Mock 계획 중 **7개**(6개 여행 입력, 각 3안)였다.
- Java 후보라도 기존 실제 Provider 기반 재검증에서 개선되지 않으면 선택하지 않는다.
- 서울 5시간 Signature는 방문 3→4곳, 예상 이동시간 41→52분. 선호도 합에 더 높은 가중치를 준 평가함수에서는 개선된 것으로 채택한 사례다. 이동시간이 단축되었다고 주장하면 안 된다.
- 광주 2.5시간은 세 전략 모두 기존 계획을 유지했다. 항상 개선된다는 주장은 금지한다.
- Java 백엔드 OFFLINE 시 기존 일정 생성 방식을 유지했다.
- 교육용 Java 합성 비교: Greedy 93.8 vs Beam Search 136.2 vs 정확 열거 136.2; 별도 순서 사례 2-opt 10→8분. 실제 API 개선율로 일반화하지 않는다.

## 추가로 필요한 검증

1. 실제 TourAPI 후보/실제 Kakao 경로로 지역·시간대별 재측정.
2. 교통 경로의 비대칭·시간 의존성을 포함한 실시간 2-opt 개선 가능성 확인.
3. Beam Width 1/5/10/20/50에 따른 실행시간 및 목적 함수 실험(기본값 20).
4. 식사 시간창과 운영시간을 독립적인 Hard Gate로 모델링하는 확장.
5. 숙소 경유 및 1박2일 일정 최적화.
6. 공개 운영 환경의 Java 서버 배포, 실패율·응답시간 모니터링.
7. 평균/분위수 벤치마크를 반복 실행하여 JVM 워밍업 및 측정 잡음 제거.

**QA 범위 요약**: Java 단위 + Node 기존 테스트 + 로컬 HTTP 통합 + 6시나리오 Mock 비교는 통과. 실 API 연동과 운영 배포는 미완료.
