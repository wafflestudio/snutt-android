# DTO 교체 기록: 논의를 거쳐 결정한 항목

손 작성 DTO·`SNUTTRestApi` 를 생성 코드로 교체하면서, 스펙과 손 작성 코드의 차이 중 해결 방법이 하나로 정해지지 않아 논의로 결정한 항목. 논의 없이 처리한 항목은 `docs/dto-migration-notes.md`.

기준: `snutt` dev 스펙. 2026-11-28 기준 dev 와 prod 스펙은 동일하다.

## 1. `/v1/configs` 응답에 스펙 타입이 없다 — 결정됨

**차이**

- 스펙: `GET /v1/configs` 응답이 `Map<String, JsonNode>` 다. 생성 함수의 반환 타입은 `Map<String, Any?>` 다.
- 손 작성: `RemoteConfigDto` 가 키별 구조(`vacancyNotificationBanner.visible`, `vacancySugangSnuUrl.url`, `settingsBadge.new`, `disableMapFeature`, `notice.{visible,title,content}`)와 기본값을 정의하고, Moshi 가 이 구조로 파싱한다. `RemoteConfig` 인터페이스가 `RemoteConfigDto.NoticeConfig` 를 노출하고 UI(`RootActivity`, `ImportantNoticeViewModel`)와 테스트(`FakeRemoteConfig`)가 이 타입을 쓴다.

**서버 구조**

config 는 서버 DB 에 `name` 과 `value`(JSON 원문 문자열)로 저장되는 key-value 이며, admin API 로 등록하고 앱 버전 범위(`minAndroidVersion` 등)별로 다른 값을 줄 수 있다. 서버는 값의 구조를 모르고 그대로 전달한다. 서버가 키별 스키마를 노출하면 config 추가·변경마다 서버 배포가 필요해지고, 앱 버전별로 다른 형태의 값을 줄 수 있는 구조와도 맞지 않는다.

**결정**

- 생성 함수는 스펙 그대로 `Map<String, Any?>` 를 반환한다.
- `RemoteConfig`(data 레이어)가 이 Map 을 클라이언트가 정한 구조로 파싱한다. 파싱 모델은 data 레이어의 `@JsonClass` 직렬화 모델이며, 생성 범위 밖의 손 작성 모델로 남는다.
- `RemoteConfig` 인터페이스는 도메인 값만 노출한다. `RemoteConfigDto.NoticeConfig` 를 대신할 도메인 모델을 둔다.
- 파싱 실패 시 지도를 숨기는 기존 fallback 은 유지한다.

## 2. 응답 enum 에 값이 추가되면 구버전 앱이 그 응답 전체를 파싱하지 못한다 — 결정됨

**차이**

- 생성 DTO: 응답의 string enum 을 Kotlin enum 으로 받는다. Moshi 기본 enum adapter 는 모르는 값을 받으면 `JsonDataException` 을 던지고, 그 응답 전체가 실패한다.
- 손 작성: `PushPreferenceItem.type`, `TimetableThemeDto.status`, `TimetableLectureReminderDto.option` 은 `String` 으로 받아 모르는 값을 무시하거나 기본값으로 처리한다. `LectureBuilding.campus` 는 enum(`CampusDto`)이라 같은 위험이 있다.

**문제**

클라이언트와 합의하고 배포 순서를 지켜 enum 값을 추가해도, 이미 설치된 구버전 앱은 새 값을 받는다. 서버의 `PushPreferenceType` 은 2025-10(#401)에 `DIARY` 가 추가됐고, `PushPreferenceService.getPushPreferenceDto` 는 앱 버전으로 거르지 않고 내려준다.

**결정**

- 생성기는 생성 enum 마다 `UNKNOWN` 상수를 추가하고, 모르는 값을 `UNKNOWN` 으로 읽는 adapter(`moshi-adapters` 의 `EnumJsonAdapter.withUnknownFallback`) 등록 코드를 생성한다. 스펙에 `UNKNOWN` 이라는 값이 있으면 생성을 실패시킨다.
- `UNKNOWN` 은 생성 DTO(network 레이어)에만 존재한다. DTO → 도메인 mapper 가 걸러내며, 도메인 enum·도메인 모델에는 `UNKNOWN` 이나 그에 대응하는 값·nullable 이 생기지 않는다.
- mapper 의 처리는 현재 손 작성 코드의 동작을 따른다.

| 필드 | `UNKNOWN` 일 때 |
|---|---|
| `PushPreferenceItem.type` | 그 항목을 무시한다 |
| `TimetableThemeDto.status` | `isFromMarket = false` |
| `TimetableLectureReminderDto.option` | `LectureReminderOffset.NONE` |
| `LectureBuilding.campus` | 그 강의동을 제외한다 |

## 3. 강의동 좌표가 optional 이다 — 결정됨

**차이**

- 스펙: `LectureBuilding.locationInDMS`, `locationInDecimal` 은 optional 이다. 서버 모델이 `GeoCoordinate?` 다. 생성 DTO 는 nullable 이다.
- 손 작성: 두 필드 모두 기본값 없는 non-null 이다. 그래서 둘 중 하나라도 없는 강의동이 있으면 그 강의의 강의동 목록 응답 전체가 실패하고, 호출하는 ViewModel 들이 실패를 빈 목록으로 처리해 지도가 숨겨진다. `locationInDecimal` 은 앱에서 쓰지 않는다.

**결정**

- 도메인 `Building` 은 "지도에 표시할 수 있는 강의동"이며 `coordinate` 는 non-null 로 유지한다. `Building` 은 지도(`EmbedMap`, `EmbedMapUtils`)에서만 쓰인다.
- mapper 는 `locationInDMS` 가 없는 강의동을 제외한다. `locationInDecimal` 은 매핑하지 않는다.
- `LectureInfoRepositoryImpl.getBuildings` 는 이 경우 실패하지 않는다. 일부가 제외되면 남은 강의동으로 지도를 그리고, 모두 제외되면 빈 목록이 되어 `FoldableEmbedMap` 이 지도를 그리지 않는다.
- 지도 없이 강의동 정보를 보여주는 기능이 생기면 `coordinate` 를 nullable 로 바꾸는 것을 다시 검토한다.

## 4. 서버에 기본값이 있는 요청 필드가 스펙에서 required 로 나온다 — 결정됨(조치 없음)

**차이**

springdoc 은 서버 Kotlin 프로퍼티가 non-null 이면 기본값이 있어도 `required` 로 표시한다. 생성 요청 DTO 는 이런 필드를 non-null 로 만들고, 손 작성 요청 DTO 는 일부를 생략해 서버 기본값을 쓰고 있었다(예: 검색 `SearchQueryLegacy.page`).

**결정**

생성 규칙을 바꾸지 않고 서버에도 요청하지 않는다. 기본값은 서버 구현이며 스펙의 계약은 `required` 다. 클라이언트는 필수값을 명시적으로 보낸다. 검색 `page` 는 `0` 을 보낸다(서버는 `page` 를 `offset` 기본값 계산에만 쓰고, 클라이언트는 `offset` 을 항상 보낸다).
