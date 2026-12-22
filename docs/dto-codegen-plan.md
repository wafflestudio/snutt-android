# 서버 OpenAPI 스펙 기반 DTO·API 생성기

## 목표

서버의 OpenAPI 스펙(springdoc `/v3/api-docs`)에서 Moshi DTO 와 Retrofit 인터페이스 `SNUTTRestApi` 를 자동 생성하고, 손으로 작성한 DTO 와 인터페이스를 생성 결과로 대체한다.

서버 API 호출은 모두 생성 `SNUTTRestApi` 를 쓴다. 생성 범위 밖의 손 작성 코드는 다음뿐이다.

| 코드 | 이유 |
|---|---|
| `network/api/google/SNUTTRestApiForGoogle` | Google OAuth API 라 서버 스펙이 없다. |
| `network/error/ErrorBodyDto` | 에러 응답은 스펙에 없다. |
| `config/RemoteConfigJson` | `/v1/configs` 응답은 스펙에서 `Map<String, Any?>` 다. `RemoteConfigImpl` 이 이 Map 을 클라이언트가 정한 구조로 읽는 파싱 모델이다. |

## 원칙

- **스펙이 기준이다.** 손 작성 DTO 와 스펙 사이의 차이(타입·nullability, 프로퍼티명, legacy 응답 보정용 기본값 등)는 모두 교정 대상인 오류로 본다. 생성기는 기존 DTO 의 형태를 재현하지 않는다.
- **DTO 는 순수한 직렬화 모델이다.** DTO 안의 계산 프로퍼티, `companion object Default`, 함수는 레이어 위반이다. 도메인 모델 또는 Repository 의 mapper 로 옮긴다.
- **생성 파일은 손으로 고치지 않는다.** 재생성하면 덮어써진다.
- **생성 규칙은 기계적이다.** 이름과 타입은 스펙만으로 결정되며, 특정 스키마·프로퍼티·경로의 이름을 따로 지정하는 설정은 두지 않는다. 규칙으로 표현할 수 없는 스펙을 만나면 추측하지 않고 생성을 실패시킨다.

## 단계

1. **생성** (완료) — 생성 결과를 별도 패키지에 만든다.
2. **교체** (완료) — 사용처(Repository 등)를 생성 코드로 바꾸고 손 작성 DTO 와 `SNUTTRestApi` 를 삭제한다. 스펙과 손 작성 코드의 차이와 처리는 `docs/dto-migration-notes.md`, `docs/dto-migration-issues.md` 에 있다.
3. **재생성 자동화** — 스펙이 바뀌었을 때 재생성이 편하게 돌아가도록 자동화한다.

## 설계

### 실행

- 작업자가 `./gradlew :app:generateOpenApi` 를 직접 실행한다. 태스크는 dev 서버(`snutt`)의 스펙을 받아 생성하고, 이어서 `ktlintFormat` 을 실행한다. 자동 수정할 수 없는 lint 위반이 있으면 실패한다.
- 태스크와 설정(스펙 URL, 출력 패키지, 제외 경로, opaque 스키마)은 buildSrc 의 convention plugin `snutt.openapi-codegen` (`buildSrc/src/main/kotlin/snutt.openapi-codegen.gradle.kts`) 에 있고, app 모듈이 이 plugin 을 적용한다.
- 생성기 코드는 `buildSrc/src/main/kotlin/openapi/` 에 있다.

### 입력과 출력

- 스펙 JSON 은 저장소에 저장하지 않는다. 생성 결과만 커밋하며, 스펙 변경은 생성 결과의 diff 로 리뷰한다.
- 스펙은 항상 dev 서버에서 받는다. dev 가 prod 보다 앞서 있으면 prod 에 없는 필드가 생성 결과에 들어갈 수 있으므로, 커밋 전에 diff 를 리뷰한다.
- 생성 범위는 스펙 전체다. 단, Retrofit 으로 표현할 수 없는 강의평 서버 프록시 `/v1/ev-service/**` 는 제외한다.
- `snutt-v2` 의 v2 API(`/v2/**`)는 별도 태스크 `./gradlew :app:generateV2OpenApi` 로 생성한다. 앱은 아직 대부분 v1 을 쓰므로, v2 로 옮긴 기능의 경로만 골라(`includedPathPrefixes`) DTO `com.wafflestudio.snutt2.network.dto.v2openapi`, 인터페이스 `com.wafflestudio.snutt2.network.api.v2openapi.SNUTTV2Api` 로 생성한다. 지금은 강의평과 v2 토큰 교환·갱신 경로다. v2 로 옮기는 기능이 늘면 prefix 를 추가한다. 기존 태스크가 생성 전에 `openapi` 패키지를 하위까지 비우므로 그 아래가 아닌 형제 패키지에 둔다. enum adapter 함수는 `ApplicationModule.provideMoshi()` 에서 alias(`addGeneratedV2EnumAdapters`)로 함께 등록한다.
- 출력 패키지는 DTO `com.wafflestudio.snutt2.network.dto.openapi`, 인터페이스 `com.wafflestudio.snutt2.network.api.openapi` 다. 생성 전에 두 패키지 디렉터리를 비운다.
- DTO 패키지에는 스키마별 DTO 파일 외에 enum adapter 등록 함수 `Moshi.Builder.addGeneratedEnumAdapters()` 를 담은 `GeneratedEnumAdapters.kt` 가 생성된다. 이 파일명과 같은 이름의 스키마가 있으면 생성을 실패시킨다.
- 생성 결과는 다른 소스와 같이 ktlint 대상이다. 출력은 결정적이므로 같은 스펙이면 같은 코드가 나온다.

### 이름

- **DTO 클래스명**: 스펙의 스키마 이름 그대로다. 여러 operation 이 공유하는 스키마는 클래스 하나로 생성된다.
- **프로퍼티명**: 서버가 정의한 필드명 그대로다. Kotlin 예약어는 backtick 으로 감싼다.
- **nested enum 명**: 프로퍼티의 string enum 은 그 DTO 의 nested enum 이며, 이름은 필드명을 PascalCase 로 바꾼 것이다(`TimetableThemeDto.Status`).
- **Retrofit 함수명**: method 뒤에 path 를 붙인다. 영숫자는 그대로 두고, 구분자는 path 에 많이 나오는 순서대로 `_` 를 적게 써서 치환한다.

| path | 함수명 |
|---|---|
| `/` | `_` |
| `/{x}` | `__x` |
| `-` | `___` |
| `_` | `____` |

예: `GET /v1/tables/{timetableId}/lecture` → `get_v1_tables__timetableId_lecture`, `POST /v1/auth/login/apple` → `post_v1_auth_login_apple`, `POST /v1/auth/login_apple` → `post_v1_auth_login____apple`.

서로 다른 path 는 항상 서로 다른 함수명이 된다. 이를 위해 segment 가 영숫자로 시작·끝나지 않거나 `-`·`_` 가 연속되는 path 는 생성을 실패시킨다.

### 타입

- 스펙의 `required` 필드는 non-null, 그 외는 `T? = null` 이다.
- OpenAPI 3.1 의 nullable 표기 `type: ["string", "null"]` 은 `String?` 이다. null 이 아닌 타입이 둘 이상이면 생성을 실패시킨다.
- parameter(path, query)의 string enum 은 인터페이스의 nested enum 이다. 이름은 parameter 이름의 PascalCase, 상수명은 값을 대문자로 바꾼 것이고(`latest` → `LATEST`), 실제 값은 `toString()` 으로 돌려준다(Retrofit 은 parameter 를 `toString()` 으로 보낸다). 요청 방향이라 `UNKNOWN` 은 두지 않는다. 같은 이름의 parameter 가 같은 값이면 enum 하나를 함께 쓰고, 다른 값이면 생성을 실패시킨다. integer enum parameter 는 지금처럼 `Int` 다.
- 생성 enum 에는 마지막 상수로 `UNKNOWN` 을 추가한다. 스펙의 enum 에 `UNKNOWN` 값이 있으면 생성을 실패시킨다.
- `addGeneratedEnumAdapters()` 는 생성 enum 마다 `moshi-adapters` 의 `EnumJsonAdapter.create(X::class.java).withUnknownFallback(X.UNKNOWN).nullSafe()` 를 등록해, 스펙에 없는 값을 `UNKNOWN` 으로 읽는다. 운영 Moshi(`ApplicationModule.provideMoshi()`)가 이 함수를 호출하며, Moshi 를 쓰는 테스트도 `provideMoshi()` 를 쓴다.
- `UNKNOWN` 은 생성 DTO 에만 있고 DTO → 도메인 mapper 가 걸러낸다. 도메인 enum·도메인 모델에는 `UNKNOWN` 이나 그에 대응하는 값·nullable 이 없다. 필드별 처리는 `docs/dto-migration-issues.md` 2번.
- `EnumJsonAdapter` 는 상수 이름으로 enum field 를 reflection 조회하므로, ProGuard 의 `-keepclassmembers enum com.wafflestudio.snutt2.network.dto.**` 가 field 이름을 보존한다.

## 주요 의사결정

- **스펙 JSON 대신 생성 결과를 커밋한다.** 저장소에 남는 것은 스펙 URL 과 생성 결과뿐이다. iOS(`snutt-ios`)는 반대로 스펙 JSON 을 커밋하고 생성 결과를 CI 에서 만든다.
- **`SNUTTRestApi` 도 생성한다.** Google OAuth 용 `SNUTTRestApiForGoogle` 은 스펙이 없어 손 작성으로 남는다.
- **함수명에 `operationId` 를 쓰지 않는다.** springdoc 의 `operationId` 는 서버 컨트롤러 메서드명이라 서버 리팩토링에 따라 바뀌고, 이름이 겹치면 등록 순서에 따른 `_1` 접미사가 붙는다. method + path 는 API 의 실제 고유값이다. 그 결과 함수명이 iOS(`operationId` 사용)와 다르다.
- **함수명 구분자를 `_` 개수로 표현한다.** camelCase 로 이으면 `/v1/auth/login/apple` 과 `/v1/auth/login_apple` 처럼 구분자만 다른 path 가 같은 이름이 된다. 함수명의 `_` 는 ktlint `function-naming` 이 꺼져 있어 허용된다. 배정 순서는 고정이며 스펙의 구분자 빈도가 바뀌어도 다시 배정하지 않는다.
- **`@Json(name)` 을 붙이지 않는다.** 프로퍼티명이 서버 필드명과 같고, Moshi codegen 은 프로퍼티명을 컴파일 시점에 adapter 에 문자열로 넣으므로 R8 난독화의 영향을 받지 않는다. 모든 필드에 `@Json` 을 붙이던 기존 관례는 Moshi reflection 사용 시절의 것이다.
- **생성기는 외부 라이브러리 없이 buildSrc 에 둔다.** swagger-parser·KotlinPoet 을 buildSrc 에 넣으면 build script classpath 에 올라가 AGP 등 다른 플러그인의 의존성과 충돌할 수 있다. Gradle 에 포함된 `JsonSlurper` 로 스펙을 읽고, 포맷은 `ktlintFormat` 에 맡긴다.
- **출력 패키지명에 `generated` 를 쓰지 않는다.** app 의 ktlint 설정이 `**/generated/**` 를 제외하기 때문이다.
- **enum 에 `UNKNOWN` fallback 을 둔다.** 클라이언트와 합의하고 배포 순서를 지켜 서버가 enum 값을 추가해도, 이미 설치된 구버전 앱은 새 값을 받는다(예: 2025-10 푸시 설정 `DIARY`). fallback 은 Moshi 에 의존하는 처리이므로 network 레이어에 가두고, 도메인에는 `UNKNOWN` 이 존재하지 않는다.

## 남은 작업

- **실제 응답 파싱 테스트**: dev 서버의 실제 응답을 fixture 로 저장해 생성 DTO 로 파싱한다.
- **3단계 재생성 자동화**
- **`snutt-v2` (v1compat)**: `snutt` 와 같은 `/v1/**` 를 제공하므로 두 스펙은 일치해야 한다. 경로별 스키마 구조를 대조해 불일치를 서버 호환성 버그로 보고한다.
