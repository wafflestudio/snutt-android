package com.wafflestudio.snutt2.domain.model.review

/** 강의평 상세 목록의 정렬. 추천순은 좋아요 순이다. */
enum class ReviewOrderBy {
    RECOMMENDED,
    LATEST,
}

/** 강의평 홈 미리보기·전체보기의 피드. 정렬이 아니라 서로 다른 피드다. */
enum class ReviewFeed {
    /** 최근 등록된 강의평 */
    RECENT,

    /** 평점이 높은 강좌의 강의평 */
    RECOMMENDED,
}
