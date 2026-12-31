# 한걸음 (oneStep)

> 은둔·고립 청년을 위한, 단계적 사회 복귀 퀘스트 Android 앱

> 2026 서울시 빅데이터 활용 창업 대회 출품작

- '쉬었음 청년' 44.6만 명(2024, 역대 최대), 고립 청년 추산 54만 명. 

- 기존 복지 서비스는 결국 기관 방문, 대면 상담으로 귀결 
---
- '한걸음'은 자체 학습시킨 AI 모델로 사용자의 고립도를 측정하고, 기분과 최근 활동을 반영해 그날 수행 가능한 난이도의 퀘스트를 사람과의 접촉 없이 앱 안에서 제시

- 퀘스트를 완료하며 경험치를 쌓고 티어를 올려 픽셀 동물을 모으는 게임형 구조

---

## 주요 기능

- **초기 고립도 측정** — 서울시 고립은둔청년 실태조사 기반 AI 모델(`Model_A`)이 설문 8문항으로 고립도(0~100)를 산출, 퀘스트 10개 완료마다 자동 재측정(설정에서 수동 재측정 가능)
- **맞춤 퀘스트 추천** — 기분·이전 성공/포기 이력·티어를 반영한 AI 모델(`Model_B`)이 난이도(1.0~5.0)를 산정하고, Gemini가 오늘의 퀘스트 8개를 선별
- **단계적 보상** — 경험치 → 티어 상승 → 픽셀 동물(병아리~돌고래) 획득, 도감/메인화면 반영 및 동물과의 상호작용
- **회고 / 통계** — 퀘스트 완료 시 검증질문 답변으로 회고 기록, 고립도 변화 추이 시각화
- **알림** — 미접속 2·5·10·20·30일차에만 보내는 안부 알림 (독촉 없음, 설정에서 끄기 가능)

---

## 설계 원칙

- **공개 비교 없음** — 랭킹·이용자 간 비교 기능을 두지 않고, 진척도는 본인 화면에서만 보여줍니다. 사용자 문서는 본인 것만 읽고 씁니다.
- **독촉하지 않는 알림** — 알림은 미접속 2·5·10·20·30일차에만 보내는 안부 형태이며, 퀘스트·보상·기간을 언급하지 않고 설정에서 끌 수 있습니다.
- **미접속·장기 이용은 실패가 아님** — 실패 기록은 사용자가 직접 포기한 경우에만 남고, 미접속은 기록하지 않습니다. 체류 기간·상호작용 지표는 추가할 예정입니다.

| 축 | 현재 기능 | 예정 |
|---|---|---|
| 자율성 | 제안된 퀘스트 넘기기·수락, 알림 끄기 | 난이도 직접 선택 |
| 관계성 | 픽셀 동물과의 상호작용 (사람과의 접촉 없음) | 익명 응원 |
| 유능감 | 경험치·티어·도감, 회고 기록, 회복도 그래프 | 체류 기간·상호작용 지표 |
| 선의 | 아직 없음 | 남을 돕는 유형의 퀘스트 |

---

## 레포 구조

| 폴더 | 역할 | 스택 |
|---|---|---|
| [`app/`](./app) | Android 클라이언트 — 화면, 퀘스트/AI 모델 로직 | Kotlin, Jetpack Compose |
| [`scripts/`](./scripts) | Firestore 데이터 업로드, AI 모델(Model_A) 재학습 | Python |

### 앱 코드 구조

| 패키지 | 역할 |
|---|---|
| `di/` | `AppContainer` — 저장소와 서비스를 한 곳에서 만들어 ViewModel에 넘김(수동 DI) |
| `domain/model` | `User`·`Quest` 등 모델과 `Gender`·`Mood`·`GiveUpReason`. Firestore 필드 이름은 `FirestoreSchema.kt`에 있고 바꾸면 기존 사용자 데이터가 읽히지 않음 |
| `domain/rules` | 티어, 재설문 시점, 일일 한도, 활동 통계, 가입 입력 검증 같은 순수 규칙 |
| `domain/service` | 고립도 산출, 난이도, 퀘스트 선별·순위, 자리표시자 치환 |
| `domain/ml` | XGBoost를 Java로 변환한 `Model_A`(고립도)·`Model_B`(난이도) |
| `data/repository` | 저장소 인터페이스와 구현(Firestore, Firebase Auth, Gemini) |
| `data/remote` | 네트워크 클라이언트, API 응답 모델, Firestore 컬렉션 소스 |
| `data/local` | 이 기기에 저장하는 값(SharedPreferences) |
| `platform/` | 알림(WorkManager), 권한 요청 — Android 프레임워크와 맞닿는 부분 |
| `ui/screens/<기능>` | 화면과 그 ViewModel (`start`·`auth`·`signup`·`survey`·`main`·`collection`·`footprints`·`settings`) |
| `ui/animal`, `ui/park` | 동물 목록·스프라이트, 공원 장면 (새 동물은 `app/src/main/resources/animals/`에 PNG를 넣고 `animal_texts.txt`에 항목을 적어 추가, 성격의 이름·확률·대사는 `personality_texts.txt`, 좋아하는 자리의 이름은 `FavoriteSpot.kt`·위치는 `ParkMap.kt`, 악세서리의 이름·값은 `accessory_texts.txt`·그림은 `accessories/`·동물마다 쓰는 자리는 `accessory_positions.txt`, 안부 알림 문구는 같은 폴더의 `check_in_texts.txt`에서 수정) |
| `ui/components`, `ui/theme` | 공용 컴포넌트, 테마 |

---

## 기술 스택

**Client** : Kotlin, Jetpack Compose  
**Infra** : Firebase Auth, Firebase Firestore  
**AI/ML** : XGBoost(Model_A·B 학습) → m2cgen으로 Java 코드 변환, Gemini API(퀘스트 선별·문장 생성)  
**외부 데이터** : 서울 열린데이터광장  
**Data 준비** : Python(firebase-admin, pandas, xgboost, m2cgen)

---

## AI 파이프라인

1. 초기 설문 8문항 → `Model_A`(XGBoost) → 고립도 0~100 산출 → Firestore 저장
2. 퀘스트 요청 시 현재 기분 + 최근 성공률·난이도·티어 → `Model_B`(XGBoost)가 적정 난이도(1.0~5.0) 산정
   - 이전 성공 ≤3회면 고립도를 반영해 난이도 하향, ≥9회+기분≥4면 상향, 그 외엔 소폭 조정
   - 티어별 최대 난이도 상한 적용(Tier0 1.5 ~ Tier6·7 5.0), 기분 ≤2면 난이도 추가 상승 차단
3. 산정된 난이도 기준으로 Firestore 퀘스트 중 후보 20개 무작위 추출
4. 후보 퀘스트 20개를 Gemini에 전달 → 오늘 할 만한 8개를 퀘스트 ID 배열로 응답 (실패 시 20개 중 랜덤 8개로 대체)
5. 응답받은 퀘스트에 `{공원}` 같은 자리표시자가 있으면 "근처 공원" 같은 일반 이름으로 치환
6. 완료 시 경험치 적립 → 티어 상승 → 픽셀 동물 획득, 검증질문 답변은 회고 기록으로 저장

---

## 활용 데이터

- **서울시 고립은둔 청년 실태조사 결과** — 통계 기반 가상 케이스 3,000건을 생성해 `Model_A` 학습 데이터로 사용 ([data.seoul.go.kr/OA-22347](https://data.seoul.go.kr/dataList/OA-22347/F/1/datasetView.do))

---


## 역할

- 팀명 : **지박령**
- **박현신** : 자료조사, 데이터셋 분석, 디자인, UI 개발
- **지환희** : 앱 개발, ai 모델 개발
