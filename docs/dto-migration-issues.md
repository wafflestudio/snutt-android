# DTO 교체 시 논의가 필요한 항목

손 작성 DTO·`SNUTTRestApi` 를 생성 코드로 교체할 때, 스펙과 손 작성 코드의 차이 중 해결 방법이 하나로 정해지지 않는 항목. 논의 없이 처리하는 항목은 `docs/dto-migration-notes.md`.

기준: `snutt` dev 스펙. 2026-11-28 기준 dev 와 prod 스펙은 동일하다.

## 1. `/v1/configs` 응답에 스펙 타입이 없다

**차이**

- 스펙: `GET /v1/configs` 응답이 `Map<String, JsonNode>` 다. 서버 컨트롤러가 `Map<String, JsonNode>` 를 반환하므로 값의 구조가 스펙에 없다. 생성 함수의 반환 타입은 `Map<String, Any?>` 다.
- 손 작성: `RemoteConfigDto` 가 키별 구조(`vacancyNotificationBanner.visible`, `vacancySugangSnuUrl.url`, `settingsBadge.new`, `disableMapFeature`, `notice.{visible,title,content}`)와 기본값을 정의하고, Moshi 가 이 구조로 파싱한다.

**왜 자명하지 않은가**

- 스펙이 기준이라는 원칙으로는 해결되지 않는다. 기준이 되는 스펙에 구조가 없어서, 어딘가에 구조를 손으로 정의해야 한다. 그 위치와 형태가 선택의 문제다.
  - 클라이언트가 정의: `Map<String, Any?>` 를 받아 손 작성 모델로 변환한다(예: `moshi.adapter(...).fromJsonValue(map)`). 생성 범위 밖의 손 작성 직렬화 모델이 남는다.
  - 서버가 정의: config 값별 스키마를 스펙에 노출하도록 서버를 바꾼다. config 는 서버에서 키별로 자유롭게 추가되는 구조라 서버 작업 범위가 생긴다.
- 실패 처리 동작이 걸려 있다. 지금은 파싱이 실패하면 `RemoteConfigDto(disableMapFeature = true)` 로 지도를 숨긴다. 구조를 어디서 해석하느냐에 따라 "어느 단계의 실패를 이 fallback 으로 볼지"가 달라진다.
- 레이어: `RemoteConfig` 인터페이스가 `RemoteConfigDto.NoticeConfig` 를 그대로 노출하고, UI(`RootActivity`, `ImportantNoticeViewModel`)와 테스트(`FakeRemoteConfig`)가 이 DTO 타입을 쓴다. 손 작성 DTO 를 지우려면 이 타입을 대신할 모델이 필요하다.

## 2. 응답 enum 에 값이 추가되면 구버전 앱이 그 응답 전체를 파싱하지 못한다

**차이**

- 생성 DTO: 응답의 string enum 을 Kotlin enum 으로 받는다. Moshi 기본 enum adapter 는 모르는 값을 받으면 `JsonDataException` 을 던지고, 그 응답 전체가 실패한다.
- 손 작성: 대부분을 `String` 으로 받는다. 푸시 설정은 `PushPreferenceItemDto.type: String` 을 `map["DIARY"]` 처럼 찾으므로 모르는 값은 무시된다.

| 응답 필드 | 손 작성 | 사용 엔드포인트 |
|---|---|---|
| `PushPreferenceItem.type` | `String` | `GET /v1/push/preferences` |
| `TimetableThemeDto.status` | `String?` | 테마 목록·상세 |
| `TimetableLectureReminderDto.option` | `String` | 리마인더 조회·수정 |
| `LectureBuilding.campus` | enum (`CampusDto`) | `GET /v1/buildings` |

**왜 자명하지 않은가**

- 클라이언트와 합의하고 배포 순서를 지켜 enum 값을 추가하더라도, 이미 설치된 구버전 앱은 새 값을 받는다. 서버가 앱 버전별로 값을 거르지 않으면 구버전 앱의 해당 화면이 실패한다.
- 실제로 이런 추가가 있었다. 서버의 `PushPreferenceType` 은 2025-04(#341)에 `NORMAL`, `LECTURE_UPDATE`, `VACANCY_NOTIFICATION` 으로 만들어졌고, 2025-10(#401)에 `DIARY` 가 추가됐다. `PushPreferenceService.getPushPreferenceDto` 는 저장된 설정이 없으면 `PushPreferenceType.entries` 전체를 내려주며, 앱 버전으로 거르지 않는다. 손 작성 코드는 `String` 이라 영향이 없었지만, 생성 DTO 였다면 `DIARY` 를 모르는 버전의 푸시 설정 화면이 실패했다.
- 해결 위치가 여러 곳이고 각각 비용이 다르다.
  - 클라이언트: 생성기가 enum 에 모르는 값 fallback(`UNKNOWN`)을 두거나 enum 대신 `String` 을 생성한다. 생성 규칙과 `moshi-adapters` 의존성·Moshi 등록 코드가 바뀐다.
  - 서버: 응답 enum 에 값을 추가할 때 앱 버전별로 거른다. 서버 쪽 운영 규칙이 된다.
  - 수용: 새 값 추가 시 구버전의 해당 화면 실패를 감수한다.

## 3. 강의동 좌표가 optional 이다

**차이**

- 스펙: `LectureBuilding.locationInDMS`, `locationInDecimal` 은 optional 이다. 서버 모델이 `GeoCoordinate?` 다. 생성 DTO 는 nullable 이다.
- 손 작성: `LectureBuildingDto.locationInDMS: GeoCoordinateDTO` 로 기본값 없는 non-null 이고, 도메인 `Building.coordinate` 도 non-null 이다.

**왜 자명하지 않은가**

- 지금 동작은 "좌표 없는 강의동이 하나라도 있으면 그 강의의 강의동 목록 응답 전체가 실패"다(`LectureInfoRepositoryImpl.getBuildings` 가 `Result.Fail`). 생성 DTO 로 바꾸면 mapper 가 null 처리를 정해야 하고, 선택지마다 사용자에게 보이는 결과가 다르다.
  - 지금과 같게 실패: 좌표 하나 때문에 그 강의의 지도 전체가 안 나온다.
  - 좌표 없는 강의동만 제외: 지도는 나오지만 해당 강의동은 빠진다.
  - 도메인 `Building.coordinate` 를 nullable 로 바꾸고 UI 가 처리: UI 변경이 생긴다.
- 서버 데이터에 좌표 없는 강의동이 실제로 있는지는 확인하지 못했다.

## 4. 서버에 기본값이 있는 요청 필드가 스펙에서 required 로 나온다

**차이**

- springdoc 은 서버 Kotlin 프로퍼티가 non-null 이면 기본값이 있어도 `required` 로 표시하고, 기본값 자체는 스펙에 내보내지 않는다. 생성 요청 DTO 는 이런 필드를 non-null 로 만들어 호출부가 항상 값을 넣게 한다.
- 손 작성 요청 DTO 는 이런 필드를 생략해 서버 기본값을 쓰고 있었다.
  - `SearchQueryLegacy`: `page: Int = 0`, `offset: Long = page * 20`, `limit: Int = 20`
  - `CustomTimetableLectureAddLegacyRequestDto`: `class_time_json = listOf()`, `is_forced = false`

**왜 자명하지 않은가**

- 현재 호출부는 모두 값을 보낼 수 있어서 이번 교체에는 문제가 없다(`notes` 의 요청 절). 문제는 생성 규칙 차원이다. 클라이언트가 서버 기본값을 알 방법이 스펙에 없으므로, 앞으로 생기는 요청에서도 호출부가 서버 코드를 보고 기본값을 복사해 넣어야 한다. `offset = page * 20` 처럼 다른 필드에서 유도되는 기본값은 복사로 같은 동작을 낼 수도 없다.
- 해결 위치가 갈린다.
  - 생성기: 요청 방향에서는 `required` 여도 optional(`T? = null`)로 생성한다. 그러면 기본값이 없는 진짜 필수 필드도 컴파일러가 강제하지 않게 된다.
  - 서버: 기본값 있는 요청 필드에 `@Schema(requiredMode = NOT_REQUIRED)` 나 `defaultValue` 를 붙여 스펙에 드러낸다.
  - 수용: 지금 규칙을 유지하고 필요할 때 호출부가 서버 기본값을 넣는다.
