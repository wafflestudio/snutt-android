package com.wafflestudio.snutt2.storage

import com.wafflestudio.snutt2.storage.model.NetworkLog
import com.wafflestudio.snutt2.storage.model.Optional
import com.wafflestudio.snutt2.storage.model.SemesterStatusLocalEntity
import com.wafflestudio.snutt2.storage.model.SimpleTableLocalEntity
import com.wafflestudio.snutt2.storage.model.TableLectureCustomData
import com.wafflestudio.snutt2.storage.model.TableLocalEntity
import com.wafflestudio.snutt2.storage.model.TableTrimParamData
import com.wafflestudio.snutt2.storage.model.TagLocalEntity
import com.wafflestudio.snutt2.storage.model.ThemeModeLocalEntity
import com.wafflestudio.snutt2.storage.model.UserLocalEntity
import com.wafflestudio.snutt2.storage.model.V2TokensLocalEntity
import com.wafflestudio.snutt2.storage.pref.PrefContext
import com.wafflestudio.snutt2.storage.pref.PrefListValueMetaData
import com.wafflestudio.snutt2.storage.pref.PrefMapValueMetaData
import com.wafflestudio.snutt2.storage.pref.PrefOptionalValueMetaData
import com.wafflestudio.snutt2.storage.pref.PrefValue
import com.wafflestudio.snutt2.storage.pref.PrefValueMetaData
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SNUTTStorage @Inject constructor(
    private val prefContext: PrefContext,
) {

    init {
        // 폐기된 키 (v1 userId 캐시). 구 기기에 남은 값을 지운다. 이 키 이름은 재사용하지 말 것.
        prefContext.removeValue(DOMAIN_SCOPE_LOGIN, "pref_key_user_id")
    }

    val accessToken = PrefValue<String>(
        prefContext,
        PrefValueMetaData(
            domain = DOMAIN_SCOPE_LOGIN,
            key = "pref_key_x_access_token",
            type = String::class.java,
            defaultValue = "",
        ),
    )

    /** v2 API 토큰. v1 토큰([accessToken])을 교환해 얻는다. 읽고 쓰기는 [com.wafflestudio.snutt2.network.v2.V2TokenStorage] 로 한다. */
    val v2Tokens = PrefValue<Optional<V2TokensLocalEntity>>(
        prefContext,
        PrefOptionalValueMetaData(
            domain = DOMAIN_SCOPE_LOGIN,
            key = "pref_v2_tokens",
            type = V2TokensLocalEntity::class.java,
            defaultValue = Optional.empty(),
        ),
    )

    val user = PrefValue<Optional<UserLocalEntity>>(
        prefContext,
        PrefOptionalValueMetaData(
            domain = DOMAIN_SCOPE_LOGIN,
            key = "pref_user",
            type = UserLocalEntity::class.java,
            defaultValue = Optional.empty(),
        ),
    )

    val tableMap = PrefValue<Map<String, SimpleTableLocalEntity>>(
        prefContext,
        PrefMapValueMetaData(
            domain = DOMAIN_SCOPE_CURRENT_VERSION,
            key = "pref_tables",
            String::class.java,
            SimpleTableLocalEntity::class.java,
            mapOf(),
        ),
    )

    val shownPopupIdsAndTimestamp = PrefValue<Map<String, Long>>(
        prefContext,
        PrefMapValueMetaData(
            domain = DOMAIN_SCOPE_CURRENT_VERSION,
            key = "popup_keys",
            String::class.java,
            // Primitive Type 을 사용하지 못해 wrapping 된 타입을 넘겨준다.
            Long::class.javaObjectType,
            mapOf(),
        ),
    )

    val lastViewedTable = PrefValue<Optional<TableLocalEntity>>(
        prefContext,
        PrefOptionalValueMetaData(
            domain = DOMAIN_SCOPE_CURRENT_VERSION,
            key = "last_tables",
            type = TableLocalEntity::class.java,
            defaultValue = Optional.empty(),
        ),
    )

    val tableTrimParam = PrefValue<TableTrimParamData>(
        prefContext,
        PrefValueMetaData(
            domain = DOMAIN_SCOPE_CURRENT_VERSION,
            key = "table_trim_param",
            type = TableTrimParamData::class.java,
            defaultValue = TableTrimParamData.Default,
        ),
    )

    val tableLectureCustom = PrefValue<TableLectureCustomData>(
        prefContext,
        PrefValueMetaData(
            domain = DOMAIN_SCOPE_CURRENT_VERSION,
            key = "table_lecture_custom",
            type = TableLectureCustomData::class.java,
            defaultValue = TableLectureCustomData.Default,
        ),
    )

    val themeMode = PrefValue<ThemeModeLocalEntity>(
        prefContext,
        PrefValueMetaData(
            domain = DOMAIN_SCOPE_CURRENT_VERSION,
            key = "theme_mode",
            type = ThemeModeLocalEntity::class.java,
            defaultValue = ThemeModeLocalEntity.AUTO,
        ),
    )

    val compactMode = PrefValue<Boolean>(
        prefContext,
        PrefValueMetaData(
            domain = DOMAIN_SCOPE_CURRENT_VERSION,
            key = "compact_mode",
            type = Boolean::class.java,
            defaultValue = false,
        ),
    )

    val firstBookmarkAlert = PrefValue<Boolean>(
        prefContext,
        PrefValueMetaData(
            domain = DOMAIN_SCOPE_LOGIN,
            key = "first_bookmark_alert",
            type = Boolean::class.java,
            defaultValue = true,
        ),
    )

    val networkLog = PrefValue<List<NetworkLog>>(
        prefContext,
        PrefListValueMetaData(
            domain = DOMAIN_SCOPE_CURRENT_VERSION,
            key = "pref_network_log",
            type = NetworkLog::class.java,
            defaultValue = listOf(),
        ),
    )

    val firstVacancyVisit = PrefValue<Boolean>(
        prefContext,
        PrefValueMetaData(
            domain = DOMAIN_SCOPE_LOGIN,
            key = "first_vacancy_visit",
            type = Boolean::class.java,
            defaultValue = true,
        ),
    )

    val isVisitedSessionlessLectureList = PrefValue<Boolean>(
        prefContext,
        PrefValueMetaData(
            domain = DOMAIN_SCOPE_LOGIN,
            key = "is_visited_sessionless_lecture_list",
            type = Boolean::class.java,
            defaultValue = false,
        ),
    )

    val firstVacancyAdd = PrefValue(
        prefContext,
        PrefValueMetaData(
            domain = DOMAIN_SCOPE_LOGIN,
            key = "first_vacancy_add",
            type = Boolean::class.java,
            defaultValue = true,
        ),
    )

    val recentSearchedDepartments = PrefValue<List<TagLocalEntity>>(
        prefContext,
        PrefListValueMetaData(
            domain = DOMAIN_SCOPE_LOGIN,
            key = "recent_searched_departments",
            type = TagLocalEntity::class.java,
            defaultValue = listOf(),
        ),
    )

    val semesterStatus = PrefValue<Optional<SemesterStatusLocalEntity>>(
        prefContext,
        PrefOptionalValueMetaData(
            domain = DOMAIN_SCOPE_LOGIN,
            key = "semester_status",
            type = SemesterStatusLocalEntity::class.java,
            defaultValue = Optional.empty(),
        ),
    )

    /** 강의평 검색에서 선택한 필터. 형식은 data.mapper 의 ReviewFilter.encode 참고. */
    val reviewSelectedFilters = PrefValue<List<String>>(
        prefContext,
        PrefListValueMetaData(
            domain = DOMAIN_SCOPE_LOGIN,
            key = "review_selected_filters",
            type = String::class.java,
            defaultValue = listOf(),
        ),
    )

    fun clearLoginScope() {
        prefContext.clear(DOMAIN_SCOPE_LOGIN)
        prefContext.clear(DOMAIN_SCOPE_CURRENT_VERSION)
    }

    companion object {
        const val DOMAIN_SCOPE_PERMANENT = "domain_scope_permanent"

        // 레거시 대응을 위해 어쩔 수 없음..
        const val DOMAIN_SCOPE_LOGIN = "com.wafflestudio.snutt2.live_preferences"
        const val DOMAIN_SCOPE_CURRENT_VERSION = "domain_scope_current_version"
    }
}
