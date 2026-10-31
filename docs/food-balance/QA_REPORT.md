# TEUM 식사 편중·Java 최적화 개선 QA

**기준 소스:** `TEUM_Algorithm_PJT_Java_Implemented_2026-10-15.zip`의 `EnjoyTrip_FrontEnd-master`를 독립 복제한 작업본. 원본 프로젝트/기존 ZIP은 변경하지 않음.

## 1. 수정 요약

| 영역 | 실제 변경 | 안전 조건 |
|---|---|---|
| 후보 선정 | `candidateSelector.js`로 관광/음식/카페 균형 shortlist | 음식점이 가까워도 일반 관광지 후보 보존 |
| 장소 역할 | `mealPolicy.js`에서 `core`, `meal`, `cafe`를 구분 | 카페는 식사 횟수에 미포함. 일부 명칭·카테고리 기반 추정으로 한계 존재 |
| 시간 정책 | 한국 표준시 기준 점심·저녁 방문 가능 시간 계산 | 45분 이상 슬롯이 겹쳐야 식사 요청, 한 슬롯에 음식점 최대 1회 |
| 기본 JS 일정 | 관광지 최소 1곳, 식사 상한, 식사 배치 탐색·최대 100분 대기, 최종 검증 | 제약 위반 일정은 채택/대체/장애 복구 경로에서도 제외 |
| Java Beam Search | `minCoreVisits`, `maxMealVisits`, `mealSlots` 계약 추가, 시간·관광·식사 pruning, 구성별 beam 버킷 | 음식점만 있거나 시간대 맞지 않으면 잘못된 제안을 반환하지 않음 |
| Java 2-opt | 비대칭 이동 행렬 전체 재계산 유지 + 각 반전의 식사시간 검증 | 더 짧더라도 식사 슬롯 위반 시 교환 거부 |
| 가시성 | 추천 카드에 관광/식사/카페 수, Java 채택·미채택·연결 실패 구분 | Java 후보 미채택을 Java 적용으로 표시하지 않음 |
| 실패 처리 | `NO_CORE_PLACES`, `WINDOW_OR_MEAL_CONSTRAINT` | 음식점만 3곳을 정상 일정처럼 보여주지 않음 |
| 구버전 서버 방지 | Java `/health` / API 응답 `policyVersion=food-balance-v1` 검증, `npm run dev:java`의 포트 선점 검사 | 이전 ZIP의 Java 서버를 새 엔진으로 잘못 호출하지 않도록 차단 |

## 2. 재현 결과 (합성 데이터, 실 API 아님)

- 서울시청 10:30~14:00, 음식점 12개(가까움), 관광지 10개(조금 멂), `EstimatedRouteProvider`, Seed 42.
- 수정 전: Java OFF 상태의 3개 추천 **모두 음식점 3곳**.
- 수정 후: Java OFF, Java ON 모두 **3개 정상 관광 일정**, **음식점-only 0건**.
- 해당 식사 편중 반례에서 Java 최적안 **최종 채택 0건**: 기존(JS) 일정이 정책을 충족했고 Java 개선안이 더 좋다고 검증되지 않으면 기존안을 유지하도록 설계됨.
- 별도 서울 14:00~19:00 통합 테스트에서 **Java 채택 1/3** 확인 (실제 HTTP Java 서버 8788, Mock 관광지 + EstimatedRouteProvider).
- 전체 자동화 결과 저장: `docs/food-balance/before-after.json`.

## 3. 명령 및 테스트

```bash
npm run check                        # 기본+식사 편중+프런트엔드 통합 회귀
npm run test:algorithm               # Java 컴파일/단위/합성 비교
npm run dev:java                     # Java 8787 + 프런트엔드 4173 (포트 빈 상태)
npm run test:algorithm:integration   # 실행 중인 Java 서버의 실제 HTTP 응답 검증
npm run bench:algorithm              # 추가 Mock 비교 (서버 필요)
```

Java HTTP 통합 테스트는 서버가 없으면 실행될 수 없으므로 `npm test`에 섞지 않았음.

## 4. 한계와 남은 작업

1. **실제 TourAPI·Kakao 키가 없는 환경:** Mock + 거리 기반 예상 이동시간만 검증했으며 실 사용자 여행시간 개선율을 주장할 수 없음.
2. **카페 분류:** TourAPI `contentTypeId=39`만으로 음식점/카페를 결정할 수 없음. 현 버전은 명시적 `visitRole`과 제목·카테고리 키워드에 의한 보수적 분류; 별도 상세 메타데이터/사용자 선택이 장기 개선안.
3. **식사 정책은 당일 여행 기준:** 1박2일 Java 최적화는 여전히 비활성. 기존 1박2일 JS 일정에는 일반 관광지 1개 이상·음식점 최대 2개를 검사하지만 *날짜별 식사시간 슬롯 보장은 아직 없음*.
4. **긴 당일 일정:** 점심·저녁을 모두 포함하면 유효한 추천안이 3개 미만일 수 있음. 식사 슬롯을 위반하거나 동일한 음식점 일정으로 채워 넣지 않음. 긴 일정은 관광지 개수를 늘려 식사 간격을 채우도록 시도함.
5. **API 경로 호출:** 식사 위치를 여러 순서로 검증하면 경로 호출 수가 증가할 수 있음. 기존 `CachedRouteProvider`를 활용했지만 실 API 호출량/지연은 아직 미측정.
6. **식사 대기:** 당일 식사 시간까지 최대 100분 대기를 허용하고, 이에 따른 경고를 기입함. 향후 여유시간을 타임라인에 별도 항목으로 시각화할 수 있음.
7. **기획서:** `docs/algorithm-pjt/TEUM_Algorithm_PJT_통합_알고리즘_적용_기획서.*`는 **단일 기획서**이며 알고리즘 두 개의 개요와 수정된 설계를 같은 문서에 포함함.

## 5. 코드 경계

- Java `OptimizationEngine`만 Beam Search와 2-opt를 실행함.
- 프런트엔드 JS는 후보 구성·정책·실제 경로 재검증·Java 제안 채택을 담당함.
- Java 최적화 실패/미채택 시 JS 결과도 동일 품질 제약을 통과해야 하며, 그렇지 않으면 명시적 실패로 표시함.

## 6. 구버전 Java 서버 주의

기존 TEUM을 실행 중이면 `8787` 또는 `4173` 포트가 점유되었을 수 있음. 이전에는 새 Java 프로세스가 포트 바인딩 실패해도 프런트엔드에서 예전 Java 서버가 응답하여 변경이 보이지 않는 오류가 가능했음. 이번 수정본은 포트 사전 검사 후 사용 중이면 실행을 중단하며, 최적화 API의 정책 버전이 다르면 Java 결과를 채택하지 않고 fallback 사유를 표시함. 사용자는 구버전 서버를 종료하고 `npm run dev:java`를 다시 실행해야 함.
