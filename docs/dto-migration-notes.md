# DTO 교체 기록: 자명하게 처리한 차이

손 작성 DTO·`SNUTTRestApi` 를 생성 코드(`network.dto.openapi`, `network.api.openapi`)로 교체하면서, 스펙과 손 작성 코드의 차이 중 논의 없이 처리한 항목과 그 처리 방식. 논의를 거쳐 결정한 항목은 `docs/dto-migration-issues.md`.

기준: `snutt` dev 스펙. 2026-11-28 기준 dev 와 prod 스펙은 동일하다.

## 범위

- 손 작성 DTO 를 쓰는 곳은 `data/mapper/*`, `data/**/*RepositoryImpl.kt`, `data/**/*PagingSource.kt` 뿐이다. 예외: `feature/debug/TestRepositoryImpl.kt`(`PostSignUpParams`, API 직접 호출), `config/RemoteConfig.kt`(issues 참조).
- 테스트에서 손 작성 DTO 를 쓰는 곳은 `test/.../fake/FakeRemoteConfig.kt` 뿐이다.
- 손 작성 함수 87개 중 86개가 생성 함수와 method + path 로 대응한다. `SNUTTRestApiForGoogle` 은 교체 대상이 아니다.
- 에러 응답은 스펙에 없으므로 `network/error/ErrorBodyDto` 는 그대로 둔다.

## 삭제

- `_deleteTimetableLectureReminder` (`DELETE /v1/tables/{timetableId}/lecture/{timetableLectureId}/reminder`): 서버에 DELETE 매핑이 없고 호출처도 없다.
- API 에서 참조하지 않는 DTO: `GetAppVersionResults`, `GetColorListResults`, `GetUserFacebookResults`, `ResetLectureParams`, `TagDto`. 삭제 전 참조 재확인.
- 호출처 없는 변환: `Table.toTableDto()`, `LectureDto.toDomain()`, `TimetableDto.compareTo`, 각 DTO 의 `companion object Default`, `ClassTimeDto`/`ClassPlaceAndTimeDto` 의 `startTimeHour` 등 계산 프로퍼티. 삭제 전 참조 재확인.
- `parseHexColor` (`network/dto/ColorDto.kt` 최상위 함수): mapper 에서 쓰므로 `data/mapper` 로 옮긴다.

## 손 DTO 하나 → 생성 타입 여러 개

호출처가 이미 맥락별 mapper 를 쓰므로 타입별 mapper 로 나누면 된다.

| 손 작성 | 생성 타입 | 호출처 |
|---|---|---|
| `LectureDto` | `LectureDto`(검색, 빈자리), `TimetableLectureLegacyDto`(시간표), `BookmarkLectureDto`(관심강좌) | 검색·관심강좌·빈자리 `toSearchedLecture()`, 시간표 `toLocalLecture()`/`toLocalEntity()` |
| `CourseBookDto` | `CoursebookDto`, `CoursebookResponse`, `YearAndSemester` | |
| `LectureReviewDto` | `SnuttEvLectureIdDto`(강의 안), `SnuttEvLectureSummaryDto`(`/v1/ev/...`) | |
| `PostCustomLectureParams` | `CustomTimetableLectureAddLegacyRequestDto`, `TimetableLectureModifyLegacyRequestDto` | |
| `ClassTimeDto` | `ClassPlaceAndTimeLegacyDto`(응답), `ClassPlaceAndTimeLegacyRequestDto`(요청) | |

- `CurrentTableLectureRepositoryImpl` 의 `lecture.toLectureDto().toParams()` 는 domain → 생성 요청 DTO 직접 변환으로 바꾼다.

## 이름 변경 (호출부 수정)

`ColorDto.fgRaw/bgRaw → fg/bg`, `GetPopupResults.popups → content`, `GetTagListResults.academicYear → academic_year`, `LectureDto.id → _id`, `freshmanQuota → freshman_quota`(시간표), `review → snuttEvLecture`, `LectureReviewDto.id/rating/reviewCount → evLectureId/avgRating/evaluationCount`, `NotificationDto.id/createdAt → _id/created_at`, `Popup.popupHideDays → hiddenDays`, `PostBookmarkParams.id → lecture_id`, `PostCheckEmailByIdParams.id → user_id`, `PostCustomLectureParams.isForced → is_forced`, `PostForceLogoutParams.registrationId → registration_id`, `PostLectureParams.id → is_forced`, `PostResetPasswordParams.id → user_id`, `PostSearchQueryParams.courseNumber → course_number`, `Post{SignIn,SignUp,SocialLogin}Results.userId → user_id`, `PostVerifyPwResetCodeParams.id → user_id`, `Put/TimetableLectureReminder*.offsetMinutes → option`, `TimetableLectureReminderDto.lectureId → timetableLectureId`, `PutUserPasswordParams.newPassword/oldPassword → new_password/old_password`, `SimpleTableDto.id/totalCredit/updatedAt → _id/total_credit/updated_at`, `TableDto.id/lectureList/updatedAt → _id/lecture_list/updated_at`.

함수명은 생성 규칙대로 바뀐다(`_getTableList` → `get_v1_tables`).

## 타입 변환 (mapper 에서)

- `Long` → `Int` (서버가 `Int` 라 범위 손실 없음): `year`, `semester`, `quota`, `colorIndex`, `registrationCount`, `freshman_quota`, `credit`(검색 요청 목록), query `year`/`semester`(`/v1/course_books/official`, 친구 시간표).
- `Int` → `Long`: query `offset`(`/v1/notification`), `evaluationCount`.
- `String` → `Int`: 친구 시간표 `TimetableDto.semester`/`theme`, `ClassPlaceAndTimeDto.day`, query `semester`(`/v1/friends/{friendId}/primary-table`). mapper 의 기존 `toInt()`/`toString()` 제거·이동.
- 검색 요청 `course_number`: `List<Long>` → `List<String>`.
- `LectureReviewDto.evLectureId`: `String` → `Long`. 도메인·`LectureReviewLocalEntity.id` 에는 `toString()` 으로 넣는다. Moshi `nextString()` 이 숫자 토큰을 원문 그대로 반환하므로 저장 값이 같다.
- `String` → nested enum: `TimetableLectureReminderDto.option`, `TimetableThemeDto.status`, `PushPreferenceItem.type`(issues 참조). 도메인 변환은 `.name` 또는 `when`.
- `/v1/configs` 응답은 issues 참조.

## nullability

- 손: 기본값 있는 non-null / 생성: `T?` → mapper 에서 같은 기본값 적용.
  - `instructor = ""`, `quota = 0`, `remark = ""` (검색·시간표·관심강좌), `credit = 0`, `color = ColorDto()` (시간표).
- 손: nullable / 생성: non-null → mapper 의 null 처리 제거.
  - `course_number`, `lecture_number`(검색·관심강좌), `evaluationCount`, `SimpleTableDto.total_credit`, `UserDto.regDate`/`notificationCheckedAt`/`nickname`, `OkResponse.message`, `ThemeDto.theme`/`name`/`isCustom`/`status`, `LectureBuildingDto.buildingNameKor`/`buildingNameEng`.
- 손: 기본값 없는 non-null / 생성: `T?`
  - id: `LectureDto._id`(3종), `TimetableLegacyDto._id` → mapper 에서 `requireNotNull`. 지금은 키가 없으면 Moshi 가 응답 파싱 단계에서 실패하고, mapper 는 API 호출과 같은 try 블록에서 돌므로 실패 경로가 같다. 교체 시 각 호출부가 같은 블록인지 확인.
  - `ClassPlaceAndTimeLegacyDto.place` → `?: ""`. `ClassPlaceAndTimeDto` mapper 와 같은 처리.
  - `LectureBuilding.locationInDMS`/`locationInDecimal` → issues 참조.
- 응답에 없는 필드(손 DTO 기본값만 쓰이던 필드)는 도메인·LocalEntity 에 같은 기본값을 넣는다.
  - 시간표 강의 `registrationCount = 0`, `wasFull = false`, 시간표 강의 리뷰 `avgRating`/`evaluationCount = null`, `ClassTimeDto._id = null`, `TableDto.total_credit = null`, 관심강좌 `categoryPre2025 = null`, 검색 강의 `colorIndex`/`color` 기본값.

## 동작이 바뀌는 수정

- 검색·관심강좌 `freshmanQuota`: 손 DTO 가 `freshman_quota` 키로 읽어 항상 null(→ 0)이었다. 생성 DTO 는 서버 키 `freshmanQuota` 를 읽으므로 실제 값이 들어간다.

## 요청

- 손 DTO 에만 있는 필드는 보내지 않는다. 서버가 읽지 않는 필드이며 지금도 무시되고 있다.
  - `PostCustomLectureParams` 의 `id`, `classification`, `department`, `academic_year`, `course_number`, `lecture_number`, `class_time`, `location`, `quota`, `enrollment`, `category`, `categoryPre2025`.
  - `PostForceLogoutParams.user_id`.
- `PostSendPwResetCodeParams.user_email` → `email`. 서버는 `@JsonAlias("user_email")` 로 둘 다 받는다.
- 검색 `SearchQueryLegacy.page`: 생성 DTO 에서 required → `0` 을 보낸다. 서버는 `page` 를 `offset` 기본값 계산에만 쓰고, 클라이언트는 `offset`·`limit` 을 항상 보낸다.
- `is_forced`: 지금처럼 body 로만 보낸다. 생성 함수의 query `isForced` 는 `null`. 서버는 `query ?: body` 다.
- `PUT .../reset`: 생성 함수는 body 가 non-null → `ForcedReq(is_forced = false)`. 서버는 body 가 없으면 `false` 다.
- `POST /v1/user/device/{id}`: 손 코드의 빈 body(`RegisterFirebaseTokenParams`)를 보내지 않는다. 서버 `DeviceController` 는 body 를 읽지 않는다.
- 요청에서 optional 이 된 필드(`title`, `place`, `startMinute`, `endMinute`, `email`, `nickname`, `name`, `colors` 등)는 지금 보내는 값을 그대로 넣는다.
- `/v1/notification` 의 `limit`/`offset`/`explicit` 은 optional 이 됐지만 지금 값을 그대로 보낸다.

## 응답 타입

- 손 코드가 `Unit` 으로 받던 응답(`OkResponse`, `EmailVerificationResultDto`)은 생성 함수가 DTO 를 반환한다. 반환값을 쓰지 않는다.

## 영속성

- `SNUTTStorage` 는 LocalEntity 만 저장하고 LocalEntity 는 바꾸지 않는다. 저장 형식은 그대로다.
- DTO → LocalEntity mapper 가 지금과 같은 값을 만들어야 한다: `UserDto`, `NicknameDto`, `LectureDto`(시간표), `ClassTimeDto`, `ColorDto`, `LectureReviewDto`, `SimpleTableDto`, `TableDto` 의 `toLocalEntity()`.
- 검증: `storage/model/*SerializationTest.kt` 실행, mapper 단위 테스트로 같은 JSON → 같은 LocalEntity 확인.

## 난독화

- 생성 패키지는 기존 ProGuard 규칙 범위 안이다: `-keep interface com.wafflestudio.snutt2.network.api.** { *; }`, `-keepclassmembers enum com.wafflestudio.snutt2.network.dto.**`(nested enum 포함), `-keep @JsonClass class *`.
- 교체 후 `:app:minifyStagingReleaseWithR8` 빌드와 `mapping.txt` 에서 생성 enum 값 이름이 보존되는지 확인.

## 교체 후 검증

- `./gradlew ktlintFormat compileDevDebugUnitTestKotlin compileDevDebugScreenshotTestKotlin`, `testDevDebugUnitTest`.
- 위 R8 확인.
- dev 앱 실행: 시간표 조회·강의 추가/수정/리셋, 검색, 관심강좌, 친구 시간표, 푸시 설정, 테마, 리마인더, 지도, 팝업, 로그인/회원가입/비밀번호 재설정.
