package com.wafflestudio.snutt2.domain.model.review

/** 강의평 검색 필터의 태그 그룹. [tags] 는 표시 순서대로 담는다. */
data class ReviewTagGroup(
    val id: Int,
    val name: String,
    val tags: List<ReviewTag>,
)

data class ReviewTag(
    val id: Long,
    val name: String,
)
