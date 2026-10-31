# TEUM Java Algorithm PJT

## 주요 내용

선정 알고리즘: **Java Beam Search**(관광지 조합) + **Java 2-opt**(방문 순서). 근거·비교·개별 제출 기획서는 [`docs/algorithm-pjt/`](docs/algorithm-pjt/) 참고.

## 로컬 실행

필수 JDK 21+, Node.js 22+.

```bash
npm run dev:java
```

브라우저: `http://127.0.0.1:4173/index.html` / Java 서버: `127.0.0.1:8787`.

## 테스트

```bash
npm run test:algorithm
npm test
npm run check
npm run test:algorithm:integration  # Java + Node 개발 서버 실행 중
npm run bench:algorithm            # Java + Node 개발 서버 실행 중
```

## 적용 범위 (2026-10-15 전체 코스 확장)

- **당일 · 숙소 없음**: 출발지 → 관광지 → 출발지, Java Beam Search + 2-opt.
- **당일 · 숙소 포함**: 출발지 → 관광지 → 선택 숙소, Java의 종료 지점을 숙소로 지정해 최적화.
- **1박 2일**: 1일 차 출발지 → 관광지 → 숙소, 2일 차 숙소 → 관광지 → 출발지로 나누어 **두 번의 Java 탐색**을 수행. 최종 합쳐진 일정은 기존 경로·시간·숙소 검증기로 재검증.
- 세 추천 전략 모두 후보를 평가하지만, 원래 일정보다 낫지 않은 Java 결과는 **미채택**한다. `adopted`/`not_selected`/`replaced`/`fallback` 상태는 결과 카드에서 확인 가능하다.
- 두 날짜를 한 번에 전역 최적화하거나 모든 숙소 후보를 Java에서 동시에 탐색하지는 않는다. 우선 실제 가능한 숙소를 검증한 다음 **해당 숙소를 기준으로 날짜별 최적화**하고 검증된 숙소 5개를 다시 계산한다.
- 1박 2일 일정의 09:30 시작과 22:30 1일 차 숙소 도착 기준은 한국 시간대(Asia/Seoul) 기준으로 계산한다. 점심/저녁 식사 슬롯(11:30~14:30, 17:30~20:30)과 최대 100분의 대기 시간을 재검증한다.
- Java 탐색에서는 최대 14개 후보에 대한 **거리 기반 예상 행렬**을 이용하며, 결과는 기존 경로 Provider를 거쳐 검증된다. TourAPI/Kakao 실데이터 E2E 검증은 아직 진행하지 않았다.
- Java 서버가 연결되지 않거나 기존 ZIP의 서버가 실행 중이면 자동으로 기본 일정 생성으로 복귀한다. 응답 버전은 `all-courses-v2`로 확인한다.

## 새 테스트

```bash
npm run check
npm run test:algorithm
npm run dev:java                  # 별도 터미널: Java+프런트 서버
npm run test:algorithm:integration
npm run test:all-courses:integration
```

자세한 변경·검증 조건은 `docs/all-courses/QA_AND_SCOPE.md` 참조.

## 제출 파일

`docs/algorithm-pjt/Proposal_1_Beam_Search.docx/pdf`, `Proposal_2_2opt.docx/pdf`, `Algorithm_Selection_Comparison.docx/pdf`. 상세 설계는 같은 폴더의 Markdown 파일을 참고한다.

## 2026-10-15 음식점 편중 개선

- `js/features/recommendation/candidateSelector.js`: 일반 관광지 후보를 먼저 보존하는 균형 shortlist.
- `js/features/recommendation/mealPolicy.js`: 식사/카페/관광 분류, 서울 현지 시간 슬롯, 공통 일정 검증.
- Java Beam Search·2-opt: 관광지 최소 방문/식사 상한/식사 시간 검증 적용.
- `npm run test:food-balance`: 음식점-only 재현 및 Java 장애 회귀 검사.
- `docs/food-balance/QA_REPORT.md`: 변경 근거·검증 수치·미검증 한계.
- 공식 제출용 기획서는 **한 문서**로 유지: `docs/algorithm-pjt/TEUM_Algorithm_PJT_통합_알고리즘_적용_기획서.pdf`.
